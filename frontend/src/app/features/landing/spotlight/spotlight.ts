import { Directive, ElementRef, OnDestroy, OnInit, inject } from '@angular/core';

/**
 * Luz suave que acompanha o mouse dentro do cartão.
 * Só funciona com ponteiro fino e suporte a hover; em toque não faz nada.
 */
@Directive({
  selector: '[appSpotlight]',
  host: { class: 'spot' },
})
export class Spotlight implements OnInit, OnDestroy {
  private readonly el = inject(ElementRef).nativeElement as HTMLElement;
  private readonly media = typeof window.matchMedia === 'function'
    ? window.matchMedia('(hover: hover) and (pointer: fine)')
    : null;
  private frame = 0;

  private readonly onMove = (event: PointerEvent): void => {
    cancelAnimationFrame(this.frame);
    this.frame = requestAnimationFrame(() => {
      const rect = this.el.getBoundingClientRect();
      this.el.style.setProperty('--mx', `${event.clientX - rect.left}px`);
      this.el.style.setProperty('--my', `${event.clientY - rect.top}px`);
    });
  };

  ngOnInit(): void {
    if (this.media?.matches) {
      this.el.addEventListener('pointermove', this.onMove);
    }
  }

  ngOnDestroy(): void {
    this.el.removeEventListener('pointermove', this.onMove);
    cancelAnimationFrame(this.frame);
  }
}
