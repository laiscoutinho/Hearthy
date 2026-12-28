import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { provideI18n } from '../../../core/i18n/i18n.providers/i18n.providers';
import { AcceptTerms } from './accept-terms';

describe('AcceptTerms', () => {
  let fixture: ComponentFixture<AcceptTerms>;
  let page: HTMLElement;
  let fetchMock: ReturnType<typeof vi.fn>;

  beforeEach(async () => {
    fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
    document.cookie = 'hearthy_csrf=t; path=/';
    TestBed.configureTestingModule({ providers: [provideI18n(), provideRouter([])] });
    fixture = TestBed.createComponent(AcceptTerms);
    await fixture.whenStable();
    page = fixture.nativeElement;
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('pergunta antes de liberar a plataforma e links para termos e privacidade', () => {
    expect(page.querySelector('h1')?.textContent).toContain('Accept the terms to continue');
    expect(page.querySelector('a[href="/terms"]')).not.toBeNull();
    expect(page.querySelector('a[href="/privacy"]')).not.toBeNull();
  });

  it('tem os dois caminhos: aceitar e continuar, ou não aceitar e sair', () => {
    const buttons = [...page.querySelectorAll('button')].map((button) => button.textContent?.trim());
    expect(buttons).toEqual(["Accept and continue", "I don't accept, sign out"]);
  });

  it('aceitar envia o aceite ao backend uma vez', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }));
    const accept = page.querySelector<HTMLButtonElement>('button.submit')!;

    accept.click();
    accept.click();
    await fixture.whenStable();

    expect(fetchMock).toHaveBeenCalledTimes(1);
    expect(String(fetchMock.mock.calls[0][0])).toContain('/auth/terms');
    expect(fetchMock.mock.calls[0][1]?.method).toBe('POST');
  });
});
