import { Component, inject, input, output, signal } from '@angular/core';

import { ApiError } from '../../../core/api/api';
import { resendVerification, verifyEmail } from '../auth/auth';
import { Toasts } from '../../../core/toast/toast';
import { I18n } from '../../../core/i18n/i18n.service/i18n.service';

const CODE_PATTERN = /^\d{6}$/;

/**
 * Campo de código de 6 dígitos da confirmação de e-mail. Usado no cadastro, logo depois do envio,
 * e na página /verificar-email. Confirma com e-mail + código; reenvio gera um código novo.
 */
@Component({
  selector: 'app-confirm-code',
  templateUrl: './confirm-code.html',
  styleUrl: '../../../shared/auth-form/auth-form.css',
})
export class ConfirmCode {
  protected readonly i18n = inject(I18n);
  private readonly toasts = inject(Toasts);

  /** E-mail da conta. Vai no corpo da requisição, nunca na URL. */
  readonly email = input.required<string>();
  readonly confirmed = output<void>();

  protected readonly code = signal('');
  protected readonly pending = signal(false);

  /** Mantém só dígitos e no máximo 6, para colar um código com espaço ou traço também funcionar. */
  protected onInput(event: Event): void {
    const field = event.target as HTMLInputElement;
    const digits = field.value.replace(/\D/g, '').slice(0, 6);
    field.value = digits;
    this.code.set(digits);
  }

  /** Colar: guarda só os dígitos do texto colado, antes do limite de tamanho cortar o código. */
  protected onPaste(event: ClipboardEvent): void {
    const text = event.clipboardData?.getData('text') ?? '';
    const digits = text.replace(/\D/g, '').slice(0, 6);
    if (!digits) {
      event.preventDefault();
      return;
    }
    event.preventDefault();
    const field = event.target as HTMLInputElement;
    field.value = digits;
    this.code.set(digits);
  }

  protected async submit(event: Event): Promise<void> {
    event.preventDefault();
    if (this.pending()) {
      return;
    }
    if (!CODE_PATTERN.test(this.code())) {
      this.toasts.show(this.i18n.text().feedback.codeFormat);
      return;
    }
    this.pending.set(true);
    try {
      await verifyEmail(this.email(), this.code());
      this.confirmed.emit();
    } catch (error) {
      this.toasts.show(this.message(error instanceof ApiError ? error.code : 'UNKNOWN'));
    } finally {
      this.pending.set(false);
    }
  }

  protected async resend(): Promise<void> {
    if (this.pending()) {
      return;
    }
    this.pending.set(true);
    try {
      await resendVerification(this.email());
      this.toasts.show(this.i18n.text().feedback.codeResent, 'info');
    } catch (error) {
      this.toasts.show(this.message(error instanceof ApiError ? error.code : 'UNKNOWN'));
    } finally {
      this.pending.set(false);
    }
  }

  private message(code: string): string {
    const feedback = this.i18n.text().feedback as Record<string, string>;
    return feedback[code] ?? feedback['UNKNOWN'];
  }
}
