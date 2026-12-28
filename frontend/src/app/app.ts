import { DOCUMENT } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { filter, fromEvent, skip } from 'rxjs';

import { Chrome, chromeOf, leafData } from './core/chrome/chrome';
import { ThemeService } from './core/theme/theme';
import { I18n } from './core/i18n/i18n.service/i18n.service';
import { CookieNotice } from './features/cookies/cookie-notice/cookie-notice';
import { Footer } from './layout/footer/footer';
import { LanguageSelect } from './layout/language-select/language-select';
import { ThemeToggle } from './layout/theme-toggle/theme-toggle';
import { ToastHost } from './layout/toast-host/toast-host';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, Footer, LanguageSelect, ThemeToggle, ToastHost, CookieNotice],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly i18n = inject(I18n);
  private readonly theme = inject(ThemeService);
  /** Tema claro: o cabeçalho público troca o logo (o escuro tem texto branco). */
  protected readonly lightTheme = computed(() => this.theme.theme() === 'light');
  private readonly document = inject(DOCUMENT);
  private readonly router = inject(Router);

  /** Cabeçalho e rodapé da rota atual. */
  protected readonly chrome = signal<Chrome>(chromeOf(this.router.routerState.snapshot.root));
  /** Na landing o cabeçalho fica por cima do topo da página, sem faixa escura. */
  protected readonly transparentHeader = signal<boolean>(this.isTransparent());
  /** Rolou a página: o cabeçalho transparente ganha fundo sólido. */
  protected readonly scrolled = signal(false);

  constructor() {
    fromEvent(this.document.defaultView ?? window, 'scroll', { passive: true })
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.scrolled.set((this.document.defaultView?.scrollY ?? 0) > 8));

    const navigations = this.router.events.pipe(
      filter((event) => event instanceof NavigationEnd),
      takeUntilDestroyed(),
    );

    navigations.subscribe(() => {
      this.chrome.set(chromeOf(this.router.routerState.snapshot.root));
      this.transparentHeader.set(this.isTransparent());
    });

    // Ao navegar, o foco vai junto, para quem usa teclado ou leitor de tela.
    navigations.pipe(skip(1)).subscribe(() => {
      const fragment = this.router.parseUrl(this.router.url).fragment ?? 'content';
      setTimeout(() => this.document.getElementById(fragment)?.focus({ preventScroll: true }));
    });
  }

  private isTransparent(): boolean {
    return leafData(this.router.routerState.snapshot.root)['transparentHeader'] === true;
  }

  protected skipToContent(event: Event): void {
    event.preventDefault();
    this.document.getElementById('content')?.focus();
  }
}
