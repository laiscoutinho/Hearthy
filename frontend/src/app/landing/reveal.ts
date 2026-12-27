import { Directive, ElementRef, OnDestroy, OnInit, inject } from '@angular/core';

/**
 * Revela o elemento com um leve fade e subida quando ele entra na tela.
 * Com "reduzir movimento" ligado, ou sem IntersectionObserver, mostra direto.
 */
@Directive({ selector: '[appReveal]' })
export class Reveal implements OnInit, OnDestroy {
  private readonly el = inject(ElementRef).nativeElement as HTMLElement;
  private observer?: IntersectionObserver;

  ngOnInit(): void {
    const reduced = typeof window.matchMedia === 'function'
      && window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    if (reduced || typeof IntersectionObserver === 'undefined') {
      this.el.classList.add('is-visible');
      return;
    }

    this.el.classList.add('reveal');
    this.observer = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          this.el.classList.add('is-visible');
          this.observer?.disconnect();
        }
      },
      { rootMargin: '0px 0px -8% 0px' },
    );
    this.observer.observe(this.el);
  }

  ngOnDestroy(): void {
    this.observer?.disconnect();
  }
}
