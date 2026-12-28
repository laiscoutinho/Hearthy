import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

import { Analytics } from '../analytics/analytics';
import { CONSENT_COOKIE } from '../cookie-consent/cookie-consent';
import { provideI18n } from '../../../core/i18n/i18n.providers/i18n.providers';
import { CookieNotice } from './cookie-notice';

function clearConsent(): void {
  document.cookie = `${CONSENT_COOKIE}=; Max-Age=0; path=/`;
}

describe('CookieNotice', () => {
  let fixture: ComponentFixture<CookieNotice>;
  let page: HTMLElement;

  beforeEach(clearConsent);
  afterEach(() => {
    clearConsent();
    TestBed.inject(Analytics).stop();
    TestBed.resetTestingModule();
  });

  function create(): void {
    TestBed.configureTestingModule({ providers: [provideI18n(), provideRouter([])] });
    fixture = TestBed.createComponent(CookieNotice);
    fixture.detectChanges();
    page = fixture.nativeElement;
  }

  function buttons(): HTMLButtonElement[] {
    return Array.from(page.querySelectorAll<HTMLButtonElement>('.cookie-notice button'));
  }

  it('aparece na primeira visita, com os dois botões e o link para a privacidade', () => {
    create();
    expect(page.querySelector('.cookie-notice')).not.toBeNull();
    expect(buttons().length).toBe(2);
    expect(page.querySelector('.cookie-notice a')?.getAttribute('href')).toBe('/privacy');
  });

  it('"Só os necessários" grava a escolha e some', () => {
    create();
    buttons()[0].click();
    fixture.detectChanges();

    expect(page.querySelector('.cookie-notice')).toBeNull();
    expect(document.cookie).toContain(`${CONSENT_COOKIE}=necessary`);
  });

  it('"Aceitar todos" grava a escolha e some', () => {
    create();
    buttons()[1].click();
    fixture.detectChanges();

    expect(page.querySelector('.cookie-notice')).toBeNull();
    expect(document.cookie).toContain(`${CONSENT_COOKIE}=all`);
  });

  it('não aparece quando já existe uma escolha', () => {
    document.cookie = `${CONSENT_COOKIE}=necessary; path=/`;
    create();
    expect(page.querySelector('.cookie-notice')).toBeNull();
  });
});
