import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { Toasts } from '../../../core/toast/toast';
import { provideI18n } from '../../../core/i18n/i18n.providers/i18n.providers';
import { VerifyEmail } from './verify-email';

describe('VerifyEmail', () => {
  let fixture: ComponentFixture<VerifyEmail>;
  let page: HTMLElement;

  const query = <T extends Element = HTMLElement>(selector: string) => page.querySelector<T>(selector);

  function submitEmail(value: string): void {
    const field = query<HTMLInputElement>('#verify-email-input')!;
    field.value = value;
    query<HTMLFormElement>('form')!.dispatchEvent(new Event('submit', { cancelable: true }));
    fixture.detectChanges();
  }

  beforeEach(async () => {
    vi.stubGlobal('fetch', vi.fn());
    TestBed.configureTestingModule({ providers: [provideI18n(), provideRouter([{ path: 'entrar', children: [] }])] });
    fixture = TestBed.createComponent(VerifyEmail);
    await fixture.whenStable();
    fixture.detectChanges();
    page = fixture.nativeElement;
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('pede o e-mail antes de qualquer código', () => {
    expect(query('#verify-email-input')).not.toBeNull();
    expect(query('#confirm-code')).toBeNull();
  });

  it('e-mail inválido não avança e avisa', () => {
    submitEmail('nao-e-email');

    expect(query('#confirm-code')).toBeNull();
    expect(TestBed.inject(Toasts).items()).toHaveLength(1);
  });

  it('e-mail válido mostra o campo de código, sem colocar o e-mail na URL', () => {
    submitEmail('ana@example.com');

    expect(query('#confirm-code')).not.toBeNull();
    expect(location.href).not.toContain('ana@example.com');
  });

  it('ao confirmar, vai para a entrada com o aviso no topo', async () => {
    (fixture.componentInstance as unknown as { onConfirmed(): void }).onConfirmed();
    await fixture.whenStable();

    expect(TestBed.inject(Router).url).toBe('/entrar');
    const toast = TestBed.inject(Toasts).items()[0];
    expect(toast.tone).toBe('info');
    expect(toast.message).toBe('All set, your account is confirmed. Glad to have you here!');
  });
});
