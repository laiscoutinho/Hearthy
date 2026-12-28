import { TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it } from 'vitest';

import { DEFAULT_THEME, ThemeService, readStoredTheme } from './theme';

describe('readStoredTheme', () => {
  it('sem cookie cai no escuro', () => {
    expect(readStoredTheme('')).toBe('dark');
    expect(DEFAULT_THEME).toBe('dark');
  });

  it('lê o tema claro guardado', () => {
    expect(readStoredTheme('hearthy_lang=pt-BR; hearthy_theme=light')).toBe('light');
  });

  it('valor inválido cai no escuro', () => {
    expect(readStoredTheme('hearthy_theme=azul')).toBe('dark');
  });
});

describe('ThemeService', () => {
  beforeEach(() => {
    document.documentElement.removeAttribute('data-theme');
    TestBed.resetTestingModule();
  });

  it('começa escuro e aplica data-theme no html', () => {
    const service = TestBed.inject(ThemeService);
    expect(service.theme()).toBe('dark');
    expect(document.documentElement.dataset['theme']).toBe('dark');
  });

  it('alterna para claro e grava o cookie', () => {
    const service = TestBed.inject(ThemeService);
    service.toggle();
    expect(service.theme()).toBe('light');
    expect(service.isDark()).toBe(false);
    expect(document.documentElement.dataset['theme']).toBe('light');
    expect(document.cookie).toContain('hearthy_theme=light');
  });

  it('volta ao escuro no segundo toggle', () => {
    const service = TestBed.inject(ThemeService);
    service.toggle();
    service.toggle();
    expect(service.theme()).toBe('dark');
    expect(document.cookie).toContain('hearthy_theme=dark');
  });
});
