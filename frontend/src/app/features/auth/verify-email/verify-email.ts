import { Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';

import { Toasts } from '../../../core/toast/toast';
import { I18n } from '../../../core/i18n/i18n.service/i18n.service';
import { ConfirmCode } from '../confirm-code/confirm-code';

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

/**
 * Confirmação de e-mail para quem saiu da tela de cadastro antes de digitar o código
 * (por exemplo, ao tentar entrar). Pede o e-mail e depois o código. Nada vai na URL.
 */
@Component({
  selector: 'app-verify-email',
  imports: [ConfirmCode],
  templateUrl: './verify-email.html',
  styleUrl: '../../../shared/auth-form/auth-form.css',
})
export class VerifyEmail {
  protected readonly i18n = inject(I18n);
  private readonly toasts = inject(Toasts);

  /** E-mail informado no passo 1. Preenchido, a tela mostra o campo de código. */
  protected readonly email = signal<string | null>(null);
  private readonly router = inject(Router);

  protected continue(event: Event): void {
    event.preventDefault();
    const data = new FormData(event.target as HTMLFormElement);
    const email = String(data.get('email') ?? '').trim();
    if (!EMAIL_PATTERN.test(email) || email.length > 254) {
      this.toasts.show(this.i18n.text().auth.emailInvalid);
      return;
    }
    this.email.set(email);
  }

  /** Conta confirmada: manda para a entrada com o aviso no topo. */
  protected onConfirmed(): void {
    this.toasts.show(this.i18n.text().feedback.verified, 'info');
    void this.router.navigateByUrl('/entrar');
  }
}
