import { DOCUMENT } from '@angular/common';
import { Component, ElementRef, inject, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { filter, skip } from 'rxjs';

import { I18n } from './i18n/i18n.service';
import { Footer } from './layout/footer';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, Footer],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly i18n = inject(I18n);
  private readonly document = inject(DOCUMENT);
  private readonly accessDialog = viewChild.required<ElementRef<HTMLDialogElement>>('access');

  constructor() {
    const router = inject(Router);
    // Ao navegar, o foco vai junto, para quem usa teclado ou leitor de tela.
    router.events
      .pipe(
        filter((event) => event instanceof NavigationEnd),
        skip(1),
        takeUntilDestroyed(),
      )
      .subscribe(() => {
        const fragment = router.parseUrl(router.url).fragment ?? 'content';
        setTimeout(() => this.document.getElementById(fragment)?.focus({ preventScroll: true }));
      });
  }

  protected skipToContent(event: Event, content: HTMLElement): void {
    event.preventDefault();
    content.focus();
  }

  protected openAccess(): void {
    this.accessDialog().nativeElement.showModal();
  }
}
