import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { Toasts } from '../../core/toast/toast';
import { provideI18n } from '../../core/i18n/i18n.providers/i18n.providers';
import { Settings } from './settings';

const preferences = {
  JOIN_REQUEST: { IN_APP: true, EMAIL: false },
  JOIN_APPROVED: { IN_APP: true, EMAIL: false },
  DELETION_WARNING: { IN_APP: true, EMAIL: true },
  ACCOUNT_LOCKED: { IN_APP: true, EMAIL: true },
};

describe('Settings', () => {
  let fixture: ComponentFixture<Settings>;
  let page: HTMLElement;
  let fetchMock: ReturnType<typeof vi.fn>;

  const query = <T extends Element = HTMLElement>(selector: string) => page.querySelector<T>(selector)!;
  const checkbox = (label: string) => page.querySelector<HTMLInputElement>(`input[aria-label="${label}"]`)!;

  function json(body: unknown, status = 200): Response {
    return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });
  }

  beforeEach(async () => {
    localStorage.clear();
    document.cookie = 'hearthy_csrf=token-123; path=/';
    // Uma Response só pode ser lida uma vez, então cada chamada recebe a sua.
    fetchMock = vi.fn().mockImplementation(() => Promise.resolve(json(preferences)));
    vi.stubGlobal('fetch', fetchMock);
    TestBed.configureTestingModule({ providers: [provideI18n(), provideRouter([])] });
    fixture = TestBed.createComponent(Settings);
    await fixture.whenStable();
    page = fixture.nativeElement;
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    document.cookie = 'hearthy_csrf=; Max-Age=0; path=/';
  });

  it('mostra cada tipo de aviso por canal, com o valor salvo', () => {
    expect(checkbox('Requests to join a group · In app').checked).toBe(true);
    expect(checkbox('Requests to join a group · Email').checked).toBe(false);
    expect(checkbox('Group scheduled for deletion · Email').checked).toBe(true);
  });

  it('avisos obrigatórios não podem ser desligados', () => {
    const required = checkbox('Group scheduled for deletion · Email');

    expect(required.disabled).toBe(true);
    expect(page.textContent).toContain('Required');
  });

  it('salva o mapa completo com a mudança feita', async () => {
    checkbox('Requests to join a group · Email').click();
    fixture.detectChanges();

    query<HTMLFormElement>('form').dispatchEvent(new Event('submit', { cancelable: true }));
    await new Promise((resolve) => setTimeout(resolve, 10));

    const [, init] = fetchMock.mock.calls[fetchMock.mock.calls.length - 1];
    expect(init.method).toBe('PUT');
    expect(init.headers['X-CSRF-Token']).toBe('token-123');
    const sent = JSON.parse(init.body);
    expect(sent.JOIN_REQUEST).toEqual({ IN_APP: true, EMAIL: true });
    expect(sent.ACCOUNT_LOCKED).toEqual({ IN_APP: true, EMAIL: true });
    fixture.detectChanges();
    expect(query('.form-ok').textContent).toContain('Preferences saved.');
  });

  it('desabilita o botão enquanto salva e não reenvia', async () => {
    let finish!: (value: Response) => void;
    fetchMock.mockReturnValueOnce(Promise.resolve(json(preferences)));
    fetchMock.mockReturnValueOnce(new Promise<Response>((resolve) => (finish = resolve)));
    fixture = TestBed.createComponent(Settings);
    await fixture.whenStable();
    page = fixture.nativeElement;

    const form = query<HTMLFormElement>('form');
    form.dispatchEvent(new Event('submit', { cancelable: true }));
    form.dispatchEvent(new Event('submit', { cancelable: true }));
    fixture.detectChanges();
    await new Promise((resolve) => setTimeout(resolve, 0));

    expect(query<HTMLButtonElement>('button[type="submit"]').disabled).toBe(true);
    // Um GET ao criar cada tela (a da fixture de base e a deste teste) e um único PUT.
    expect(fetchMock).toHaveBeenCalledTimes(3);

    finish(json(preferences));
    await fixture.whenStable();
  });

  it('mostra erro do backend quando a gravação falha', async () => {
    fetchMock.mockResolvedValueOnce(json({ code: 'RATE_LIMITED' }, 429));

    query<HTMLFormElement>('form').dispatchEvent(new Event('submit', { cancelable: true }));
    await fixture.whenStable();

    const toasts = TestBed.inject(Toasts);
    expect(toasts.items().map((toast) => toast.message)).toEqual(['Too many attempts. Wait a moment and try again.']);
    expect(page.querySelector('.form-error')).toBeNull();
  });
});
