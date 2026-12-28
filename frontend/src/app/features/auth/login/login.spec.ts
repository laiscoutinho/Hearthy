import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { Toasts } from '../../../core/toast/toast';
import { provideI18n } from '../../../core/i18n/i18n.providers/i18n.providers';
import { Login } from './login';

describe('Login', () => {
  let fixture: ComponentFixture<Login>;
  let page: HTMLElement;
  let fetchMock: ReturnType<typeof vi.fn>;

  const query = <T extends Element = HTMLElement>(selector: string) => page.querySelector<T>(selector)!;

  function fill(email: string, password: string, accept = true): void {
    query<HTMLInputElement>('#login-email').value = email;
    query<HTMLInputElement>('#login-password').value = password;
    const terms = query<HTMLInputElement>('input[name="terms"]');
    terms.checked = accept;
    terms.dispatchEvent(new Event('change'));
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

  it('não envia enquanto os termos não forem aceitos', async () => {
    document.cookie = 'hearthy_csrf=t; path=/';
    fill('ana@example.com', 'senha-forte-123', false);

    submitForm();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fetchMock).not.toHaveBeenCalled();
    expect(TestBed.inject(Toasts).items().at(-1)?.message).toContain('Tick the box');
  });

  it('mostra o erro do backend com o texto do idioma atual', async () => {
    document.cookie = 'hearthy_csrf=t; path=/';
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ code: 'INVALID_CREDENTIALS' }), { status: 401 }));
    fill('ana@example.com', 'senha-errada-123');

    submitForm();
    await fixture.whenStable();

    expect(TestBed.inject(Toasts).items().at(-1)?.message).toContain("Email or password doesn't match");
    expect(page.querySelector('.form-error')).toBeNull();
  });

  it('avisa quando o e-mail não tem conta', async () => {
    document.cookie = 'hearthy_csrf=t; path=/';
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ code: 'ACCOUNT_NOT_FOUND' }), { status: 404 }));
    fill('ninguem@example.com', 'senha-forte-123');

    submitForm();
    await fixture.whenStable();

    expect(TestBed.inject(Toasts).items().at(-1)?.message).toContain("couldn't find an account");
  });

  it('avisa com toast quando e-mail ou senha estão vazios, sem enviar', async () => {
    document.cookie = 'hearthy_csrf=t; path=/';
    fill('', 'senha-forte-123');

    submitForm();
    await fixture.whenStable();

    expect(fetchMock).not.toHaveBeenCalled();
    expect(TestBed.inject(Toasts).items().at(-1)?.message).toContain('Fill in your email and password');
  });

  it('avisa com toast quando o e-mail não tem formato válido, sem enviar', async () => {
    document.cookie = 'hearthy_csrf=t; path=/';
    fill('ana arroba example.com', 'senha-forte-123');

    submitForm();
    await fixture.whenStable();

    expect(fetchMock).not.toHaveBeenCalled();
    expect(TestBed.inject(Toasts).items().at(-1)?.message).toContain('name@example.com');
  });

  it('o formulário não usa a validação nativa do navegador', () => {
    expect(query<HTMLFormElement>('form').noValidate).toBe(true);
  });

  it('tem o link para recuperar a senha', () => {
    const link = query<HTMLAnchorElement>('a[href="/recuperar-senha"]');
    expect(link.textContent?.trim()).toBe('Forgot my password');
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
