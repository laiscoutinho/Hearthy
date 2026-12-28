import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { provideI18n } from '../../../core/i18n/i18n.providers/i18n.providers';
import { Profile } from './profile';

const info = {
  id: 'user-1',
  displayName: 'Ana Souza',
  email: 'ana@example.com',
  emailVerified: true,
  createdAt: '2026-01-10T12:00:00Z',
  termsAccepted: true,
  backgroundKey: 'PRAIA',
  avatarUpdatedAt: null,
};

describe('Profile', () => {
  let fixture: ComponentFixture<Profile>;
  let page: HTMLElement;
  let fetchMock: ReturnType<typeof vi.fn>;

  const query = <T extends Element = HTMLElement>(selector: string) => page.querySelector<T>(selector)!;

  function json(body: unknown, status = 200): Response {
    return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });
  }

  async function render(): Promise<void> {
    fixture = TestBed.createComponent(Profile);
    await fixture.whenStable();
    fixture.detectChanges();
    page = fixture.nativeElement;
  }

  beforeEach(async () => {
    localStorage.clear();
    document.cookie = 'hearthy_csrf=token-123; path=/';
    fetchMock = vi.fn().mockImplementation((_url: string, init?: RequestInit) =>
      Promise.resolve(init?.method === 'PATCH' ? new Response(null, { status: 204 }) : json(info)),
    );
    vi.stubGlobal('fetch', fetchMock);
    TestBed.configureTestingModule({ providers: [provideI18n(), provideRouter([])] });
    await render();
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    document.cookie = 'hearthy_csrf=; Max-Age=0; path=/';
  });

  it('mostra o nome no campo e e-mail só para leitura', () => {
    expect(query<HTMLInputElement>('#profile-name').value).toBe('Ana Souza');
    expect(page.textContent).toContain('ana@example.com');
    expect(page.querySelector('#profile-name')?.hasAttribute('readonly')).toBe(false);
    expect(page.querySelector('h1')?.textContent).toContain('My profile');
  });

  it('salva o nome sem espaços nas pontas', async () => {
    const input = query<HTMLInputElement>('#profile-name');
    input.value = '  Ana Lima  ';
    input.dispatchEvent(new Event('input'));
    query<HTMLFormElement>('form').dispatchEvent(new Event('submit', { cancelable: true }));
    await new Promise((resolve) => setTimeout(resolve, 10));

    const [url, init] = fetchMock.mock.calls[fetchMock.mock.calls.length - 1];
    expect(String(url)).toContain('/me');
    expect(init.method).toBe('PATCH');
    expect(init.headers['X-CSRF-Token']).toBe('token-123');
    expect(JSON.parse(init.body)).toEqual({ displayName: 'Ana Lima' });
  });

  it('não envia nome com um caractere e mostra o motivo', () => {
    const calls = fetchMock.mock.calls.length;
    const input = query<HTMLInputElement>('#profile-name');
    input.value = 'A';
    input.dispatchEvent(new Event('input'));
    query<HTMLFormElement>('form').dispatchEvent(new Event('submit', { cancelable: true }));
    fixture.detectChanges();

    expect(fetchMock.mock.calls.length).toBe(calls);
    expect(query('[role="alert"]').textContent).toContain('2 to 60 characters');
  });
});
