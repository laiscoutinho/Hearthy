import { Component, computed, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';

import { chromeOf } from '../../core/chrome/chrome';
import { PrivateFooter } from '../private-footer/private-footer';
import { PrivateHeader } from '../private-header/private-header';

/**
 * Base de todas as telas privadas: cabeçalho, a tela no meio e o rodapé. A tela inicial
 * (`data.chrome = 'home'`) usa a mesma base, sem rodapé e sem alternador de tema.
 */
@Component({
  selector: 'app-private-layout',
  imports: [RouterOutlet, PrivateHeader, PrivateFooter],
  templateUrl: './private-layout.html',
  styleUrl: './private-layout.css',
})
export class PrivateLayout {
  private readonly router = inject(Router);

  private readonly chrome = signal(chromeOf(this.router.routerState.snapshot.root));
  protected readonly isHome = computed(() => this.chrome() === 'home');

  constructor() {
    this.router.events
      .pipe(
        filter((event) => event instanceof NavigationEnd),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.chrome.set(chromeOf(this.router.routerState.snapshot.root)));
  }
}
