import { DOCUMENT } from '@angular/common';
import { Injectable, computed, effect, inject, signal } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { TranslocoService } from '@jsverse/transloco';

import { Language, Translation, languages, locales } from '../translations/translations';

/** Cookie do idioma. Não guardamos nada no localStorage: a escolha vai num cookie comum. */
const LANGUAGE_COOKIE = 'hearthy_lang';
const ONE_YEAR_SECONDS = 60 * 60 * 24 * 365;

/** Valor do cookie para "seguir o idioma do dispositivo". */
export const SYSTEM_PREFERENCE = 'system';

/** O que a pessoa escolheu: um idioma fixo ou o do dispositivo. */
export type LanguagePreference = Language | typeof SYSTEM_PREFERENCE;

/** Idioma padrão do site é português. */
export const DEFAULT_LANGUAGE: Language = 'pt-BR';

/** Escolha salva no cookie. Sem cookie (ou com valor desconhecido), vale o padrão. */
export function readStoredPreference(): LanguagePreference {
  const stored = readLanguageCookie();
  if (stored === SYSTEM_PREFERENCE) return SYSTEM_PREFERENCE;
  return languages.find((code) => code === stored) ?? DEFAULT_LANGUAGE;
}

/** Idioma que vale agora: a escolha fixa, ou o do dispositivo quando a pessoa pediu isso. */
export function resolveLanguage(preference: LanguagePreference): Language {
  if (preference !== SYSTEM_PREFERENCE) return preference;
  return languageFromTag(typeof navigator === 'undefined' ? '' : navigator.language);
}

/** Usado pelo Transloco ao iniciar, para já abrir no idioma certo. */
export function readStoredLanguage(): Language {
  return resolveLanguage(readStoredPreference());
}

function languageFromTag(tag: string): Language {
  const lower = tag.toLowerCase();
  if (lower.startsWith('pt')) return 'pt-BR';
  if (lower.startsWith('es')) return 'es';
  if (lower.startsWith('en')) return 'en';
  return DEFAULT_LANGUAGE;
}

function readLanguageCookie(): string | null {
  if (typeof document === 'undefined') return null;
  const match = document.cookie.split('; ').find((part) => part.startsWith(`${LANGUAGE_COOKIE}=`));
  return match ? decodeURIComponent(match.slice(LANGUAGE_COOKIE.length + 1)) : null;
}

/**
 * Fachada sobre o Transloco. Os templates leem `text()` (o objeto do idioma atual),
 * e `format()` monta textos com valores, como "{{count}} membros".
 */
@Injectable({ providedIn: 'root' })
export class I18n {
  private readonly document = inject(DOCUMENT);
  private readonly title = inject(Title);
  private readonly transloco = inject(TranslocoService);

  /** Escolha da pessoa (idioma fixo ou o do dispositivo). */
  readonly preference = signal<LanguagePreference>(readStoredPreference());
  readonly language = signal<Language>(resolveLanguage(this.preference()));
  /** Textos do idioma atual. Vêm do mesmo bundle que o loader do Transloco entrega. */
  readonly text = computed<Translation>(() => locales[this.language()]);

  constructor() {
    effect(() => {
      this.document.documentElement.lang = this.language();
      this.title.setTitle(this.text().pageTitle);
    });

    // Com "seguir o dispositivo", o idioma acompanha uma troca feita no sistema operacional.
    if (typeof window !== 'undefined') {
      window.addEventListener('languagechange', () => {
        if (this.preference() === SYSTEM_PREFERENCE) this.apply(SYSTEM_PREFERENCE);
      });
    }
  }

  /** Troca para um idioma fixo (seletor do site). */
  use(language: Language): void {
    this.choose(language);
  }

  /** Grava a escolha (idioma fixo ou dispositivo) no cookie e aplica na hora. */
  choose(preference: LanguagePreference): void {
    this.apply(preference);
    if (typeof document !== 'undefined') {
      document.cookie = `${LANGUAGE_COOKIE}=${encodeURIComponent(preference)}; Path=/; Max-Age=${ONE_YEAR_SECONDS}; SameSite=Lax`;
    }
  }

  private apply(preference: LanguagePreference): void {
    const language = resolveLanguage(preference);
    this.preference.set(preference);
    this.language.set(language);
    this.transloco.setActiveLang(language);
  }

  /**
   * Texto com valores (ex.: 'home.members', { count: 3 }), trocando `{{nome}}`.
   * Lê do mesmo objeto de `text()`: o `translate()` do Transloco só responde depois
   * de alguém assinar a tradução, e aqui ninguém assina.
   */
  format(key: string, params: Record<string, string | number>): string {
    const template = key
      .split('.')
      .reduce<unknown>((node, part) => (node as Record<string, unknown> | undefined)?.[part], this.text());
    return String(template ?? key).replace(/\{\{\s*(\w+)\s*\}\}/g, (_, name: string) => String(params[name] ?? ''));
  }
}
