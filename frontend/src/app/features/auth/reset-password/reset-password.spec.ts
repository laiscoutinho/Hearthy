import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { Toasts } from '../../../core/toast/toast';
import { provideI18n } from '../../../core/i18n/i18n.providers/i18n.providers';
import { ResetPassword } from './reset-password';

describe('ResetPassword', () => {
  let fixture: ComponentFixture<ResetPassword>;
  let page: HTMLElement;
  let fetchMock: ReturnType<typeof vi.fn>;

  const query = <T extends Element = HTMLElement>(selector: string) => page.querySelector<T>(selector)!;
  const lastToast = () => TestBed.inject(Toasts).items().at(-1)?.message;

  function submit(): void {
    query<HTMLFormElement>('form').dispatchEvent(new Event('submit', { cancelable: true }));
  }

  async function askForCode(email: string): Promise<void> {
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 202 }));
    query<HTMLInputElement>('#reset-email').value = email;
    submit();
    await fixture.whenStable();
    fixture.detectChanges();
  }

  beforeEach(async () => {
    document.cookie = 'hearthy_csrf=t; path=/';
    fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
    TestBed.configureTestingModule({
      providers: [provideI18n(), provideRouter([{ path: 'entrar', children: [] }])],
    });
    fixture = TestBed.createComponent(ResetPassword);
    await fixture.whenStable();
    page = fixture.nativeElement;
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('pede o e-mail primeiro e não avança com e-mail inválido', async () => {
    query<HTMLInputElement>('#reset-email').value = 'sem-arroba';
    submit();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fetchMock).not.toHaveBeenCalled();
    expect(query('#reset-code')).toBeNull();
    expect(lastToast()).toContain('valid email');
  });

  it('avança para o código e mostra o mesmo aviso, exista ou não a conta', async () => {
    await askForCode('ana@example.com');

    expect(fetchMock).toHaveBeenCalledTimes(1);
    expect(query('#reset-code')).not.toBeNull();
    expect(query('#reset-password')).not.toBeNull();
    expect(lastToast()).toContain('If this email has an account');
  });

  it('não chama a API com código fora de 6 dígitos', async () => {
    await askForCode('ana@example.com');
    query<HTMLInputElement>('#reset-code').value = '12345';
    query<HTMLInputElement>('#reset-password').value = 'senha-nova-x7!';
    submit();
    await fixture.whenStable();

    expect(fetchMock).toHaveBeenCalledTimes(1);
    expect(lastToast()).toContain('6 digits');
  });

  it('limpa letras e espaços colados no código', async () => {
    await askForCode('ana@example.com');
    const code = query<HTMLInputElement>('#reset-code');
    code.value = ' 12 34-56 a';
    code.dispatchEvent(new Event('input'));

    expect(code.value).toBe('123456');
  });

  it('troca a senha, avisa e volta para a entrada', async () => {
    await askForCode('ana@example.com');
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 204 }));
    query<HTMLInputElement>('#reset-code').value = '123456';
    query<HTMLInputElement>('#reset-password').value = 'senha-nova-x7!';
    submit();
    await fixture.whenStable();

    const body = JSON.parse(fetchMock.mock.calls[1][1].body);
    expect(body).toEqual({ email: 'ana@example.com', code: '123456', newPassword: 'senha-nova-x7!' });
    expect(TestBed.inject(Router).url).toBe('/entrar');
    expect(lastToast()).toContain('Glad to have you back!');
  });

  it('mostra o erro do código inválido e fica na mesma tela', async () => {
    await askForCode('ana@example.com');
    fetchMock.mockResolvedValueOnce(new Response(JSON.stringify({ code: 'CODE_INVALID' }), { status: 400 }));
    query<HTMLInputElement>('#reset-code').value = '000000';
    query<HTMLInputElement>('#reset-password').value = 'senha-nova-x7!';
    submit();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(lastToast()).toBeDefined();
    expect(query('#reset-code')).not.toBeNull();
    expect(TestBed.inject(Router).url).not.toBe('/entrar');
  });
});
