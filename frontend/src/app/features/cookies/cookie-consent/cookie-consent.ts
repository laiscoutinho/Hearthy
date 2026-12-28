import { DOCUMENT } from '@angular/common';
import { Injectable, inject, signal } from '@angular/core';

import { Analytics } from '../analytics/analytics';

/** Cookie da escolha de cookies. Um ano, para o site inteiro (não usa localStorage). */
export const CONSENT_COOKIE = 'hearthy_cookies';

/** `necessary`: só cookies necessários. `all`: também métricas de uso anônimas. */
export type CookieChoice = 'necessary' | 'all';

export function readChoice(cookies: string): CookieChoice | null {
  const match = cookies.match(/(?:^|; )hearthy_cookies=(necessary|all)(?:;|$)/);
  return match ? (match[1] as CookieChoice) : null;
}

/** Guarda a escolha do visitante e liga ou desliga as métricas de uso conforme ela. */
@Injectable({ providedIn: 'root' })
export class CookieConsent {
  private readonly document = inject(DOCUMENT);
  private readonly analytics = inject(Analytics);

  /** `null` enquanto o visitante não escolheu: o aviso aparece nesse caso. */
  readonly choice = signal<CookieChoice | null>(readChoice(this.document.cookie));

  constructor() {
    if (this.choice() === 'all') this.analytics.start();
  }

  choose(choice: CookieChoice): void {
    this.document.cookie = `${CONSENT_COOKIE}=${choice}; Path=/; Max-Age=31536000; SameSite=Lax`;
    this.choice.set(choice);
    if (choice === 'all') {
      this.analytics.start();
    } else {
      this.analytics.stop();
    }
  }

  /** Apaga a escolha: o aviso volta a aparecer e as métricas param. */
  reset(): void {
    this.document.cookie = `${CONSENT_COOKIE}=; Path=/; Max-Age=0; SameSite=Lax`;
    this.choice.set(null);
    this.analytics.stop();
  }
}
