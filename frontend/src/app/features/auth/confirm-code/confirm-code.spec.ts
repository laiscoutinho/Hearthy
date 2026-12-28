import { ComponentFixture, TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { Toasts } from '../../../core/toast/toast';
import { provideI18n } from '../../../core/i18n/i18n.providers/i18n.providers';
import { ConfirmCode } from './confirm-code';

describe('ConfirmCode', () => {
  let fixture: ComponentFixture<ConfirmCode>;
  let page: HTMLElement;
  let fetchMock: ReturnType<typeof vi.fn>;

  const query = <T extends Element = HTMLElement>(selector: string) => page.querySelector<T>(selector)!;

  function typeCode(value: string): void {
    const field = query<HTMLInputElement>('#confirm-code');
    field.value = value;
    field.dispatchEvent(new Event('input'));
  }

  function submitForm(): void {
    query<HTMLFormElement>('form').dispatchEvent(new Event('submit', { cancelable: true }));
  }

  beforeEach(async () => {
    fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
    document.cookie = 'hearthy_csrf=t; path=/';
    TestBed.configureTestingModule({ providers: [provideI18n()] });
    fixture = TestBed.createComponent(ConfirmCode);
    fixture.componentRef.setInput('email', 'ana@example.com');
    await fixture.whenStable();
    page = fixture.nativeElement;
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('ao colar, tira espaços e traços e fica só com os seis dígitos', () => {
    const field = query<HTMLInputElement>('#confirm-code');
    const paste = new Event('paste', { cancelable: true });
    Object.defineProperty(paste, 'clipboardData', { value: { getData: () => ' 123-456 ' } });
    field.dispatchEvent(paste);

    expect(field.value).toBe('123456');
    expect(paste.defaultPrevented).toBe(true);
  });

  it('aceita só dígitos e no máximo seis', () => {
    typeCode('12 34-56789');

    expect(query<HTMLInputElement>('#confirm-code').value).toBe('123456');
  });

  it('não envia código incompleto e avisa', async () => {
    typeCode('123');
    submitForm();
    await fixture.whenStable();

    expect(fetchMock).not.toHaveBeenCalled();
    expect(TestBed.inject(Toasts).items().at(-1)?.message).toContain('6');
  });

  it('confirma com e-mail e código no corpo, e avisa quem usa o componente', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }));
    const confirmed = vi.fn();
    fixture.componentInstance.confirmed.subscribe(confirmed);
    typeCode('482913');

    submitForm();
    await fixture.whenStable();

    expect(fetchMock.mock.calls[0][0]).toContain('/v1/auth/verify-email');
    expect(JSON.parse(fetchMock.mock.calls[0][1].body)).toEqual({ email: 'ana@example.com', code: '482913' });
    expect(confirmed).toHaveBeenCalledTimes(1);
  });

  it('mostra o erro do servidor quando o código não confere', async () => {
    fetchMock.mockResolvedValue(
      new Response(JSON.stringify({ status: 400, code: 'CODE_INVALID' }), {
        status: 400,
        headers: { 'Content-Type': 'application/problem+json' },
      }),
    );
    typeCode('000000');

    submitForm();
    await fixture.whenStable();

    expect(TestBed.inject(Toasts).items().at(-1)?.message).toContain('Invalid or expired');
  });

  it('reenviar pede um código novo e avisa com tom informativo', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 202 }));

    query<HTMLButtonElement>('button.secondary').click();
    await fixture.whenStable();

    expect(fetchMock.mock.calls[0][0]).toContain('/v1/auth/resend-verification');
    const toast = TestBed.inject(Toasts).items().at(-1);
    expect(toast?.tone).toBe('info');
    expect(toast?.message).toContain('New code');
  });
});
