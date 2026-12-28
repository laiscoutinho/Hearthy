import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { Toasts } from '../../../core/toast/toast';
import { provideI18n } from '../../../core/i18n/i18n.providers/i18n.providers';
import { Signup } from './signup';

describe('Signup', () => {
  let fixture: ComponentFixture<Signup>;
  let page: HTMLElement;
  let fetchMock: ReturnType<typeof vi.fn>;

  const query = <T extends Element = HTMLElement>(selector: string) => page.querySelector<T>(selector)!;

  function fill(name: string, email: string, password: string, accept = true): void {
    query<HTMLInputElement>('#signup-name').value = name;
    query<HTMLInputElement>('#signup-email').value = email;
    query<HTMLInputElement>('#signup-password').value = password;
    const terms = query<HTMLInputElement>('input[name="terms"]');
    terms.checked = accept;
    terms.dispatchEvent(new Event('change'));
  }

  function submitForm(): void {
    query<HTMLFormElement>('form').dispatchEvent(new Event('submit', { cancelable: true }));
  }

  beforeEach(async () => {
    fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
    TestBed.configureTestingModule({ providers: [provideI18n(), provideRouter([])] });
    fixture = TestBed.createComponent(Signup);
    await fixture.whenStable();
    page = fixture.nativeElement;
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('usa validação do Hearthy, não a nativa do navegador', () => {
    expect(query<HTMLFormElement>('form').noValidate).toBe(true);
  });

  it('mostra erro por campo e não envia quando os dados são inválidos', async () => {
    document.cookie = 'hearthy_csrf=t; path=/';
    fill('A', 'ana-sem-arroba', '123', true);

    submitForm();
    fixture.detectChanges();

    expect(fetchMock).not.toHaveBeenCalled();
    // Um aviso só, com o primeiro erro; cada campo marca aria-invalid, sem texto embaixo.
    expect(TestBed.inject(Toasts).items().at(-1)?.message).toContain('2 to 60');
    expect(query('#signup-name').getAttribute('aria-invalid')).toBe('true');
    expect(query('#signup-email').getAttribute('aria-invalid')).toBe('true');
    expect(query('#signup-password').getAttribute('aria-invalid')).toBe('true');
    expect(page.querySelector('.form-error')).toBeNull();
  });

  it('mostra a dica da senha enquanto não há erro nela', () => {
    expect(query('#signup-password-hint').textContent).toContain('at least 6');
  });

  it('envia para a API quando todos os campos são válidos', async () => {
    document.cookie = 'hearthy_csrf=t; path=/';
    fetchMock.mockResolvedValue(new Response(null, { status: 202 }));
    fill('Ana Teste', 'ana@example.com', 'senha-forte-x7!', true);

    submitForm();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fetchMock).toHaveBeenCalledTimes(1);
    expect(fetchMock.mock.calls[0][0]).toContain('/v1/auth/signup');
    expect(TestBed.inject(Toasts).items()).toHaveLength(0);
  });

  it('avisa quando o e-mail já tem conta', async () => {
    document.cookie = 'hearthy_csrf=t; path=/';
    fetchMock.mockResolvedValue(new Response(JSON.stringify({ code: 'EMAIL_TAKEN' }), { status: 409 }));
    fill('Ana Teste', 'ana@example.com', 'senha-forte-x7!', true);

    submitForm();
    await fixture.whenStable();

    expect(TestBed.inject(Toasts).items().at(-1)?.message).toContain('already has an account');
  });

  it('o botão do Google fica habilitado, sem o aviso "em breve"', () => {
    const google = query<HTMLButtonElement>('button.google');
    expect(google.disabled).toBe(false);
    expect(google.textContent).not.toContain('Coming soon');
  });
});
