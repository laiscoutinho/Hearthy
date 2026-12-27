import { DOCUMENT } from '@angular/common';
import { Injectable, computed, effect, inject, signal } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { TranslocoService } from '@jsverse/transloco';

import { Language, Translation, languages, locales } from './translations';

const STORAGE_KEY = 'hearthy.language';

/** Idioma padrão é inglês. A escolha da pessoa fica salva no navegador. */
export const DEFAULT_LANGUAGE: Language = 'en';

/** Usado pelo Transloco ao iniciar, para já abrir no idioma escolhido antes. */
export function readStoredLanguage(): Language {
  try {
    const stored = localStorage.getItem(STORAGE_KEY);
    return languages.find((code) => code === stored) ?? DEFAULT_LANGUAGE;
  } catch {
    return DEFAULT_LANGUAGE;
  }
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

  readonly language = signal<Language>(readStoredLanguage());
  /** Textos do idioma atual. Vêm do mesmo bundle que o loader do Transloco entrega. */
  readonly text = computed<Translation>(() => locales[this.language()]);

  constructor() {
    effect(() => {
      this.document.documentElement.lang = this.language();
      this.title.setTitle(this.text().pageTitle);
    });
  }

  use(language: Language): void {
    this.language.set(language);
    this.transloco.setActiveLang(language);
    try {
      localStorage.setItem(STORAGE_KEY, language);
    } catch {
      // armazenamento bloqueado: a escolha vale só nesta visita
    }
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
