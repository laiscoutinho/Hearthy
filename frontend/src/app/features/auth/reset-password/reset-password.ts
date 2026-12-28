import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { ApiError } from '../../../core/api/api';
import { requestPasswordReset, resetPassword } from '../auth/auth';
import { Toasts } from '../../../core/toast/toast';
import { I18n } from '../../../core/i18n/i18n.service/i18n.service';
import { PASSWORD_MAX_LENGTH, isStrongPassword } from '../../../core/password/password-rules';
import { PasswordChecklist } from '../../../shared/password-checklist/password-checklist';

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const CODE_PATTERN = /^\d{6}$/;

/**
 * Troca de senha por código. Passo 1: e-mail da conta. Passo 2: código de 6 dígitos e nova senha.
 * O e-mail e o código vão no corpo da requisição, nunca na URL. Ao trocar, a tela volta para a entrada.
 */
@Component({
  selector: 'app-reset-password',
  imports: [RouterLink, PasswordChecklist],
  templateUrl: './reset-password.html',
  styleUrl: '../../../shared/auth-form/auth-form.css',
})
export class ResetPassword {
  protected readonly i18n = inject(I18n);
  private readonly toasts = inject(Toasts);
  private readonly router = inject(Router);

  /** E-mail do passo 1. Preenchido, a tela mostra o passo 2 (código e nova senha). */
  protected readonly email = signal<string | null>(null);
  protected readonly pending = signal(false);
  protected readonly showPassword = signal(false);
  /** Nova senha digitada, para o checklist de regras acompanhar a digitação. */
  protected readonly password = signal('');

  protected onPasswordInput(event: Event): void {
    this.password.set((event.target as HTMLInputElement).value);
  }

  /** Passo 1. Responde igual com ou sem conta, então o aviso é o mesmo nos dois casos. */
  protected async requestCode(event: Event): Promise<void> {
    event.preventDefault();
    if (this.pending()) {
      return;
    }
    const data = new FormData(event.target as HTMLFormElement);
    const email = String(data.get('email') ?? '').trim();
    if (!EMAIL_PATTERN.test(email) || email.length > 254) {
      this.toasts.show(this.i18n.text().auth.emailInvalid);
      return;
    }
    this.pending.set(true);
    try {
      await requestPasswordReset(email);
      this.email.set(email);
      this.toasts.show(this.i18n.text().feedback.resetRequested, 'info');
    } catch (error) {
      this.toasts.show(this.message(error instanceof ApiError ? error.code : 'UNKNOWN'));
    } finally {
      this.pending.set(false);
    }
  }

  /** Passo 2. Confere código e senha antes de chamar a API, com as mesmas regras do servidor. */
  protected async confirm(event: Event): Promise<void> {
    event.preventDefault();
    const email = this.email();
    if (this.pending() || !email) {
      return;
    }
    const data = new FormData(event.target as HTMLFormElement);
    const code = String(data.get('code') ?? '').trim();
    const password = String(data.get('password') ?? '');
    if (!CODE_PATTERN.test(code)) {
      this.toasts.show(this.i18n.text().feedback.codeFormat);
      return;
    }
    if (password.length > PASSWORD_MAX_LENGTH || !isStrongPassword(password)) {
      this.toasts.show(this.i18n.text().auth.passwordInvalid);
      return;
    }
    this.pending.set(true);
    try {
      await resetPassword(email, code, password);
      this.toasts.show(this.i18n.text().feedback.passwordChanged, 'info');
      await this.router.navigateByUrl('/entrar');
    } catch (error) {
      this.toasts.show(this.message(error instanceof ApiError ? error.code : 'UNKNOWN'));
    } finally {
      this.pending.set(false);
    }
  }

  /** Reenvia o código para o mesmo e-mail. */
  protected async resend(): Promise<void> {
    const email = this.email();
    if (this.pending() || !email) {
      return;
    }
    this.pending.set(true);
    try {
      await requestPasswordReset(email);
      this.toasts.show(this.i18n.text().feedback.resetRequested, 'info');
    } catch (error) {
      this.toasts.show(this.message(error instanceof ApiError ? error.code : 'UNKNOWN'));
    } finally {
      this.pending.set(false);
    }
  }

  /** Mantém só dígitos e no máximo 6. Colar um código com espaço ou traço também funciona. */
  protected onCodeInput(event: Event): void {
    const field = event.target as HTMLInputElement;
    field.value = field.value.replace(/\D/g, '').slice(0, 6);
  }

  protected togglePassword(): void {
    this.showPassword.update((shown) => !shown);
  }

  /** Texto para um código de erro. Código sem tradução cai na mensagem genérica. */
  protected message(code: string): string {
    const feedback = this.i18n.text().feedback as Record<string, string>;
    return feedback[code] ?? feedback['UNKNOWN'];
  }
}
