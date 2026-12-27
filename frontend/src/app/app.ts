import { DOCUMENT } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { filter, skip } from 'rxjs';

import { I18n } from './i18n/i18n.service';
import { Footer } from './layout/footer';
import { LanguageSelect } from './layout/language-select';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, Footer, LanguageSelect],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly i18n = inject(I18n);
  private readonly document = inject(DOCUMENT);
  private readonly router = inject(Router);

  /** Rotas privadas (hoje só a tela inicial) ocupam a tela inteira e não mostram o cabeçalho nem o rodapé do site. */
  protected readonly fullscreen = signal(isFullscreen(this.router.url));

  constructor() {
    const navigations = this.router.events.pipe(
      filter((event) => event instanceof NavigationEnd),
      takeUntilDestroyed(),
    );

    navigations.subscribe((event) => this.fullscreen.set(isFullscreen(event.urlAfterRedirects)));

    // Ao navegar, o foco vai junto, para quem usa teclado ou leitor de tela.
    navigations.pipe(skip(1)).subscribe(() => {
      const fragment = this.router.parseUrl(this.router.url).fragment ?? 'content';
      setTimeout(() => this.document.getElementById(fragment)?.focus({ preventScroll: true }));
    });
  }

  protected skipToContent(event: Event, content: HTMLElement): void {
    event.preventDefault();
    content.focus();
  }
}

/** Endereços que usam a tela inteira, sem o cabeçalho e o rodapé do site. */
function isFullscreen(url: string): boolean {
  return url.split(/[?#]/)[0] === '/inicio';
}
