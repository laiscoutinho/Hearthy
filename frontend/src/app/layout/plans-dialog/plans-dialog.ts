import { AfterViewInit, Component, ElementRef, HostListener, inject, output, viewChild } from '@angular/core';

import { I18n } from '../../core/i18n/i18n.service/i18n.service';
import { Toasts } from '../../core/toast/toast';

/**
 * Popup com os planos, aberto quando a conta chega ao limite de grupos. Escolher um plano não muda
 * nada: o pagamento ainda não está ligado, então a mensagem explica e a conta segue no plano atual.
 */
@Component({
  selector: 'app-plans-dialog',
  templateUrl: './plans-dialog.html',
  styleUrl: './plans-dialog.css',
})
export class PlansDialog implements AfterViewInit {
  protected readonly i18n = inject(I18n);
  private readonly toasts = inject(Toasts);

  readonly closed = output<void>();

  private readonly closeButton = viewChild<ElementRef<HTMLButtonElement>>('closeButton');

  ngAfterViewInit(): void {
    this.closeButton()?.nativeElement.focus();
  }

  @HostListener('document:keydown.escape')
  protected onEscape(): void {
    this.closed.emit();
  }

  protected choosePlan(): void {
    this.toasts.show(this.i18n.text().settings.plans.notConnected, 'info');
  }

  protected close(): void {
    this.closed.emit();
  }
}
