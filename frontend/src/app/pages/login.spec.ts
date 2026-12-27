import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { provideI18n } from '../i18n/i18n.providers';
import { Login } from './login';

describe('Login', () => {
  let fixture: ComponentFixture<Login>;
  let page: HTMLElement;
  let fetchMock: ReturnType<typeof vi.fn>;

  const query = <T extends Element = HTMLElement>(selector: string) => page.querySelector<T>(selector)!;

  function fill(email: string, password: string): void {
    query<HTMLInputElement>('#login-email').value = email;
    query<HTMLInputElement>('#login-password').value = password;
  }

  function submitForm(): void {
    query<HTMLFormElement>('form').dispatchEvent(new Event('submit', { cancelable: true }));
  }

  beforeEach(async () => {
    localStorage.clear();
    fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
    TestBed.configureTestingModule({ providers: [provideI18n(), provideRouter([])] });
    fixture = TestBed.createComponent(Login);
    await fixture.whenStable();
    page = fixture.nativeElement;
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('mostra o erro do backend com o texto do idioma atual', async () => {
    document.cookie = 'hearthy_csrf=t; path=/';
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ code: 'INVALID_CREDENTIALS' }), { status: 401 }));
    fill('ana@example.com', 'senha-errada-123');

    submitForm();
    await fixture.whenStable();

    const alert = query('[role="alert"]');
    expect(alert.textContent).toContain("Email or password doesn't match");
  });

  it('desabilita o botão enquanto envia e não reenvia', async () => {
    document.cookie = 'hearthy_csrf=t; path=/';
    let finish!: (value: Response) => void;
    fetchMock.mockReturnValue(new Promise<Response>((resolve) => (finish = resolve)));
    fill('ana@example.com', 'senha-forte-123');

    submitForm();
    submitForm();
    fixture.detectChanges();
    // deixa o envio começar (ele espera um ciclo antes de chamar fetch)
    await new Promise((resolve) => setTimeout(resolve, 0));

    const button = query<HTMLButtonElement>('button[type="submit"]');
    expect(button.disabled).toBe(true);
    // a segunda submissão não chega a fazer requisição
    expect(fetchMock).toHaveBeenCalledTimes(1);

    finish(new Response(null, { status: 401 }));
    await fixture.whenStable();
  });
});
