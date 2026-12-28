import {
  Component,
  ElementRef,
  HostListener,
  Injector,
  afterNextRender,
  computed,
  effect,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';

import { I18n } from '../../../core/i18n/i18n.service/i18n.service';

/** Um passo do tour: a chave do texto e o elemento que ele destaca (`data-tour`), se houver. */
export interface TourStep {
  key: string;
  target: string | null;
}

interface StepText {
  title: string;
  body: string;
  tip?: string;
}

/** Espaço entre o elemento destacado e o balão, em pixels. */
const GAP = 14;
/** Folga ao redor do elemento destacado. */
const PAD = 8;
const BUBBLE_WIDTH = 320;
const EDGE = 12;

/**
 * Passo a passo sobre a tela inicial. Escurece a tela, destaca um elemento por vez
 * e mostra um balão com o que ele é e o que fazer ali. Não bloqueia a tela:
 * o elemento destacado continua clicável, para a pessoa tentar.
 */
@Component({
  selector: 'app-onboarding-tour',
  templateUrl: './onboarding-tour.html',
  styleUrl: './onboarding-tour.css',
})
export class OnboardingTour {
  protected readonly i18n = inject(I18n);
  private readonly injector = inject(Injector);

  /** Passos na ordem; o componente só mostra os que o chamador já filtrou. */
  readonly steps = input.required<readonly TourStep[]>();
  /** Terminou o tour até o último passo. */
  readonly finished = output<void>();
  /** Fechou ou pulou no meio: o chamador marca o onboarding como concluído nos dois casos. */
  readonly dismissed = output<void>();

  protected readonly index = signal(0);
  protected readonly bubble = viewChild.required<ElementRef<HTMLElement>>('bubble');
  /** Retângulo do elemento destacado; `null` quando o passo não tem alvo (tela toda escurecida). */
  protected readonly spot = signal<{ top: number; left: number; width: number; height: number } | null>(null);
  protected readonly position = signal<{ top: number; left: number }>({ top: 0, left: 0 });

  protected readonly current = computed(() => this.steps()[this.index()]);
  protected readonly isLast = computed(() => this.index() === this.steps().length - 1);
  protected readonly text = computed<StepText | null>(() => {
    const step = this.current();
    if (!step) return null;
    return (this.i18n.text().tour.steps as Record<string, StepText>)[step.key] ?? null;
  });

  constructor() {
    effect(() => {
      this.index();
      afterNextRender(() => this.place(), { injector: this.injector });
    });
  }

  protected next(): void {
    if (this.isLast()) {
      this.finished.emit();
      return;
    }
    this.index.update((i) => i + 1);
  }

  protected back(): void {
    this.index.update((i) => Math.max(0, i - 1));
  }

  protected close(): void {
    this.dismissed.emit();
  }

  @HostListener('window:resize')
  @HostListener('window:scroll')
  protected onViewportChange(): void {
    this.place();
  }

  @HostListener('document:keydown.escape')
  protected onEscape(): void {
    this.close();
  }

  /** Mede o alvo do passo atual e posiciona o balão abaixo ou acima dele, sempre dentro da tela. */
  private place(): void {
    const step = this.current();
    const target = step?.target ? document.querySelector<HTMLElement>(`[data-tour="${step.target}"]`) : null;
    const bubble = this.bubble().nativeElement;
    const height = bubble.offsetHeight || 200;
    const viewWidth = window.innerWidth;
    const viewHeight = window.innerHeight;

    if (!target) {
      this.spot.set(null);
      this.position.set({
        top: Math.max(EDGE, viewHeight / 2 - height / 2),
        left: Math.max(EDGE, viewWidth / 2 - BUBBLE_WIDTH / 2),
      });
      return;
    }

    target.scrollIntoView({ block: 'nearest', inline: 'nearest' });
    const r = target.getBoundingClientRect();
    this.spot.set({
      top: r.top - PAD,
      left: r.left - PAD,
      width: r.width + PAD * 2,
      height: r.height + PAD * 2,
    });

    const below = r.bottom + PAD + GAP + height <= viewHeight - EDGE;
    const top = below ? r.bottom + PAD + GAP : Math.max(EDGE, r.top - PAD - GAP - height);
    const centred = r.left + r.width / 2 - BUBBLE_WIDTH / 2;
    const left = Math.min(Math.max(EDGE, centred), viewWidth - BUBBLE_WIDTH - EDGE);
    this.position.set({ top, left });
  }
}
