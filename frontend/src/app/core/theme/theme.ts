import { DOCUMENT } from '@angular/common';
import { Injectable, computed, inject, signal } from '@angular/core';

/** Cookie do tema (não usa localStorage: regra do projeto). Um ano, para o site inteiro. */
const THEME_COOKIE = 'hearthy_theme';

export type Theme = 'dark' | 'light';

/** Escuro é o padrão. Cookie ausente ou inválido também cai no escuro. */
export const DEFAULT_THEME: Theme = 'dark';

export function readStoredTheme(cookies: string = currentCookies()): Theme {
  const match = cookies.match(new RegExp(`(?:^|; )${THEME_COOKIE}=([^;]*)`));
  const value = match ? decodeURIComponent(match[1]) : '';
  return value === 'light' || value === 'dark' ? value : DEFAULT_THEME;
}

function currentCookies(): string {
  return typeof document === 'undefined' ? '' : document.cookie;
}

/** Tema claro ou escuro, guardado em cookie e aplicado em `data-theme` no <html>. */
@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly document = inject(DOCUMENT);

  readonly theme = signal<Theme>(readStoredTheme());
  readonly isDark = computed(() => this.theme() === 'dark');

  constructor() {
    this.apply(this.theme());
  }

  toggle(): void {
    this.set(this.isDark() ? 'light' : 'dark');
  }

  set(theme: Theme): void {
    this.theme.set(theme);
    this.apply(theme);
    this.document.cookie = `${THEME_COOKIE}=${theme}; Path=/; Max-Age=31536000; SameSite=Lax`;
  }

  private apply(theme: Theme): void {
    this.document.documentElement.dataset['theme'] = theme;
  }
}
