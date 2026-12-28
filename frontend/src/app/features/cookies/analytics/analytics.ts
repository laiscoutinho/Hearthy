import { DOCUMENT } from '@angular/common';
import { Injectable, inject } from '@angular/core';
import { NavigationEnd, Router } from '@angular/router';
import { Subscription, filter } from 'rxjs';

import { I18n } from '../../../core/i18n/i18n.service/i18n.service';
import { apiRequest } from '../../../core/api/api';

/** Quantos eventos juntos seguem para o backend. */
const BATCH_SIZE = 50;
/** Intervalo de envio dos eventos que já estão na fila. */
const FLUSH_INTERVAL_MS = 5000;
/** Limite da fila. Se o envio falhar por muito tempo, os eventos mais antigos são descartados. */
const MAX_QUEUE = 500;
const CONTROL_SELECTOR = 'a, button, [role="button"], label, input, summary';
const SEGMENT_PATTERN = /^[a-zA-Z0-9-]+$/;
const CLASS_PATTERN = /^[a-z][a-z0-9-]*$/;
const TARGET_PATTERN = /^[a-z0-9 ._:#-]{1,120}$/i;

export interface AnalyticsEventInput {
  kind: 'pageview' | 'click';
  path: string;
  target?: string;
  viewportWidth: number;
  viewportHeight: number;
  xPct?: number;
  yPct?: number;
  lang: string;
}

/**
 * Caminho da rota sem query e sem fragmento. Trechos que parecem identificadores (longos, ou com
 * caracteres fora de letras, números e hífen, como um e-mail) viram `:id`.
 */
export function routePath(url: string): string {
  const pathname = url.split(/[?#]/)[0] || '/';
  const segments = pathname
    .split('/')
    .filter((segment) => segment.length > 0)
    .map((segment) => (segment.length >= 16 || !SEGMENT_PATTERN.test(segment) ? ':id' : segment));
  return ('/' + segments.join('/')).slice(0, 200);
}

/**
 * Rótulo do alvo de um clique: `data-track` quando existe; senão o controle (link, botão, etc.) como
 * `tag.classe`. Nunca lê texto, valor de campo ou atributos de conteúdo.
 */
export function targetLabel(element: Element): string | undefined {
  const tracked = element.closest('[data-track]')?.getAttribute('data-track');
  if (tracked && TARGET_PATTERN.test(tracked)) {
    return tracked;
  }
  const node = element.closest(CONTROL_SELECTOR) ?? element;
  const classes = Array.from(node.classList)
    .filter((name) => CLASS_PATTERN.test(name))
    .slice(0, 2);
  const label = [node.tagName.toLowerCase(), ...classes].join('.');
  return TARGET_PATTERN.test(label) ? label : undefined;
}

function percent(value: number, total: number): number {
  if (total <= 0) return 0;
  return Math.round(Math.min(100, Math.max(0, (value / total) * 100)) * 100) / 100;
}

/**
 * Métricas de uso anônimas, só com consentimento do visitante (ver `CookieConsent`).
 * Guarda páginas visitadas e cliques (onde e em que botão). Não guarda IP, usuário, cookie, nem texto digitado.
 */
@Injectable({ providedIn: 'root' })
export class Analytics {
  private readonly document = inject(DOCUMENT);
  private readonly router = inject(Router);
  private readonly i18n = inject(I18n);

  private started = false;
  private queue: AnalyticsEventInput[] = [];
  private routeSub: Subscription | null = null;
  private timer: ReturnType<typeof setInterval> | null = null;

  start(): void {
    if (this.started) return;
    this.started = true;
    this.routeSub = this.router.events
      .pipe(filter((event): event is NavigationEnd => event instanceof NavigationEnd))
      .subscribe((event) => this.track('pageview', routePath(event.urlAfterRedirects)));
    this.document.addEventListener('click', this.onClick, true);
    this.document.addEventListener('visibilitychange', this.onVisibilityChange);
    this.timer = setInterval(() => this.flush(false), FLUSH_INTERVAL_MS);
  }

  stop(): void {
    if (!this.started) return;
    this.started = false;
    this.routeSub?.unsubscribe();
    this.routeSub = null;
    this.document.removeEventListener('click', this.onClick, true);
    this.document.removeEventListener('visibilitychange', this.onVisibilityChange);
    if (this.timer !== null) clearInterval(this.timer);
    this.timer = null;
    this.queue = [];
  }

  /** Envia a fila agora. `keepalive` deixa o envio terminar quando a aba está sendo fechada. */
  flush(keepalive: boolean): void {
    if (this.queue.length === 0) return;
    const events = this.queue.splice(0, BATCH_SIZE);
    apiRequest('POST', '/analytics/events', { events }, { keepalive }).catch(() => {
      // Métrica é opcional: falha de rede não pode aparecer para o visitante.
    });
    if (this.queue.length > 0) this.flush(keepalive);
  }

  private readonly onClick = (event: MouseEvent): void => {
    const element = event.target instanceof Element ? event.target : null;
    if (!element || element.closest('[data-no-track]')) return;
    const target = targetLabel(element);
    const docEl = this.document.documentElement;
    this.track('click', routePath(this.router.url), {
      target,
      xPct: percent(event.pageX, docEl.scrollWidth),
      yPct: percent(event.pageY, docEl.scrollHeight),
    });
  };

  private readonly onVisibilityChange = (): void => {
    if (this.document.visibilityState === 'hidden') this.flush(true);
  };

  private track(
    kind: 'pageview' | 'click',
    path: string,
    extra: { target?: string; xPct?: number; yPct?: number } = {},
  ): void {
    const win = this.document.defaultView;
    const input: AnalyticsEventInput = {
      kind,
      path,
      viewportWidth: Math.round(win?.innerWidth ?? 0),
      viewportHeight: Math.round(win?.innerHeight ?? 0),
      lang: this.i18n.language(),
      ...extra,
    };
    if (kind === 'pageview') {
      delete input.target;
    }
    this.queue.push(input);
    if (this.queue.length > MAX_QUEUE) this.queue.splice(0, this.queue.length - MAX_QUEUE);
    if (this.queue.length >= BATCH_SIZE) this.flush(false);
  }
}
