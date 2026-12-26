import { DOCUMENT } from '@angular/common';
import { Injectable, computed, effect, inject, signal } from '@angular/core';
import { Title } from '@angular/platform-browser';

import { Language, translations } from './translations';

const STORAGE_KEY = 'hearthy.language';

/** Idioma padrão é inglês. A escolha da pessoa fica salva no navegador. */
@Injectable({ providedIn: 'root' })
export class I18n {
  private readonly document = inject(DOCUMENT);
  private readonly title = inject(Title);

  readonly language = signal<Language>(readStoredLanguage());
  readonly text = computed(() => translations[this.language()]);

  constructor() {
    effect(() => {
      this.document.documentElement.lang = this.language();
      this.title.setTitle(this.text().pageTitle);
    });
  }

  use(language: Language): void {
    this.language.set(language);
    try {
      localStorage.setItem(STORAGE_KEY, language);
    } catch {
      // armazenamento bloqueado: a escolha vale só nesta visita
    }
  }
}

function readStoredLanguage(): Language {
  try {
    return localStorage.getItem(STORAGE_KEY) === 'pt-BR' ? 'pt-BR' : 'en';
  } catch {
    return 'en';
  }
}
