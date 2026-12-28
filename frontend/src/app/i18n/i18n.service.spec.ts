import { describe, expect, it } from 'vitest';

import { DEFAULT_LANGUAGE, SYSTEM_PREFERENCE, readStoredPreference, resolveLanguage } from './i18n.service';

describe('preferência de idioma', () => {
  it('começa em português quando não há cookie', () => {
    document.cookie = 'hearthy_lang=; Path=/; Max-Age=0';
    expect(DEFAULT_LANGUAGE).toBe('pt-BR');
    expect(readStoredPreference()).toBe('pt-BR');
  });

  it('lê a escolha fixa e a opção de seguir o dispositivo do cookie', () => {
    document.cookie = 'hearthy_lang=es; Path=/';
    expect(readStoredPreference()).toBe('es');

    document.cookie = `hearthy_lang=${SYSTEM_PREFERENCE}; Path=/`;
    expect(readStoredPreference()).toBe(SYSTEM_PREFERENCE);

    document.cookie = 'hearthy_lang=fr; Path=/';
    expect(readStoredPreference()).toBe('pt-BR');
  });

  it('com seguir o dispositivo, usa o idioma do navegador e cai no português se não houver suporte', () => {
    const original = Object.getOwnPropertyDescriptor(navigator, 'language');
    const setLanguage = (value: string) =>
      Object.defineProperty(navigator, 'language', { configurable: true, get: () => value });

    setLanguage('en-US');
    expect(resolveLanguage(SYSTEM_PREFERENCE)).toBe('en');
    setLanguage('es-MX');
    expect(resolveLanguage(SYSTEM_PREFERENCE)).toBe('es');
    setLanguage('fr-FR');
    expect(resolveLanguage(SYSTEM_PREFERENCE)).toBe('pt-BR');

    if (original) Object.defineProperty(navigator, 'language', original);
    else delete (navigator as { language?: string }).language;
  });
});
