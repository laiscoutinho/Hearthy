import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { provideI18n } from '../../../core/i18n/i18n.providers/i18n.providers';
import { Analytics } from '../analytics/analytics';
import { CONSENT_COOKIE, CookieConsent, readChoice } from './cookie-consent';

describe('readChoice', () => {
  it('lê só a escolha válida do cookie próprio', () => {
    expect(readChoice('hearthy_cookies=all')).toBe('all');
    expect(readChoice('x=1; hearthy_cookies=necessary; y=2')).toBe('necessary');
    expect(readChoice('hearthy_cookies=other')).toBeNull();
    expect(readChoice('hearthy_cookies_ok=1')).toBeNull();
    expect(readChoice('')).toBeNull();
  });
});

describe('CookieConsent', () => {
  let analytics: { start: ReturnType<typeof vi.fn>; stop: ReturnType<typeof vi.fn> };

  beforeEach(() => {
    document.cookie = `${CONSENT_COOKIE}=; Max-Age=0; path=/`;
    analytics = { start: vi.fn(), stop: vi.fn() };
  });

  afterEach(() => {
    document.cookie = `${CONSENT_COOKIE}=; Max-Age=0; path=/`;
    TestBed.resetTestingModule();
  });

  function create(): CookieConsent {
    TestBed.configureTestingModule({
      providers: [provideI18n(), provideRouter([]), { provide: Analytics, useValue: analytics }],
    });
    return TestBed.inject(CookieConsent);
  }

  it('começa sem escolha quando não há cookie', () => {
    expect(create().choice()).toBeNull();
    expect(analytics.start).not.toHaveBeenCalled();
  });

  it('"all" grava o cookie e liga as métricas', () => {
    const consent = create();
    consent.choose('all');

    expect(consent.choice()).toBe('all');
    expect(document.cookie).toContain(`${CONSENT_COOKIE}=all`);
    expect(analytics.start).toHaveBeenCalledTimes(1);
  });

  it('"necessary" grava o cookie e desliga as métricas', () => {
    const consent = create();
    consent.choose('necessary');

    expect(consent.choice()).toBe('necessary');
    expect(analytics.stop).toHaveBeenCalledTimes(1);
    expect(analytics.start).not.toHaveBeenCalled();
  });

  it('reset apaga a escolha, desliga as métricas e faz o aviso voltar', () => {
    document.cookie = `${CONSENT_COOKIE}=all; path=/`;
    const consent = create();
    expect(analytics.start).toHaveBeenCalledTimes(1);

    consent.reset();

    expect(consent.choice()).toBeNull();
    expect(analytics.stop).toHaveBeenCalledTimes(1);
    expect(readChoice(document.cookie)).toBeNull();
  });
});
