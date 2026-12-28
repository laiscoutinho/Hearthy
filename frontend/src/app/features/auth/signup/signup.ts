import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { ConfirmCode } from '../confirm-code/confirm-code';

import { ApiError, apiUrl } from '../../../core/api/api';
import { signup } from '../auth/auth';
import { Toasts } from '../../../core/toast/toast';
import { I18n } from '../../../core/i18n/i18n.service/i18n.service';
import { PASSWORD_MAX_LENGTH, isStrongPassword } from '../../../core/password/password-rules';
import { PasswordChecklist } from '../../../shared/password-checklist/password-checklist';

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

interface FieldErrors {
  name?: string;
  email?: string;
  password?: string;
}

/** Tela de cadastro. Depois de enviar, pede o código de 6 dígitos do e-mail. O botão do Google usa o mesmo fluxo da entrada. */
@Component({
  selector: 'app-signup',
  imports: [RouterLink, ConfirmCode, PasswordChecklist],
  templateUrl: './signup.html',
  styleUrl: '../../../shared/auth-form/auth-form.css',
})
export class Signup {
  protected readonly i18n = inject(I18n);
  private readonly toasts = inject(Toasts);

  protected readonly showPassword = signal(false);
  /** Senha digitada, para o checklist de regras acompanhar a digitação. */
  protected readonly password = signal('');
  protected readonly pending = signal(false);
  protected readonly fieldErrors = signal<FieldErrors>({});
  /** Aceite dos termos e da privacidade: obrigatório para criar a conta. */
  protected readonly termsAccepted = signal(false);
  protected readonly termsMissing = signal(false);
  /** E-mail para o qual o código foi enviado. Quando preenchido, a tela mostra a confirmação no lugar do formulário. */
  protected readonly sentTo = signal<string | null>(null);
  private readonly router = inject(Router);

  /** Redireciona o navegador para o início do login com Google no backend (cria a conta se ainda não existir). */
  protected loginWithGoogle(): void {
    window.location.href = apiUrl('/auth/google/start');
  }

  protected async submit(event: Event): Promise<void> {
    event.preventDefault();
    this.termsMissing.set(!this.termsAccepted());
    if (this.termsMissing()) {
      this.toasts.show(this.i18n.text().legal.acceptRequired);
      return;
    }
    if (this.pending()) {
      return;
    }
    const form = event.target as HTMLFormElement;
    const data = new FormData(form);
    const displayName = String(data.get('name') ?? '').trim();
    const email = String(data.get('email') ?? '').trim();
    const password = String(data.get('password') ?? '');

    const errors = this.validate(displayName, email, password);
    this.fieldErrors.set(errors);
    const firstError = Object.values(errors)[0];
    if (firstError) {
      this.toasts.show(firstError);
      return;
    }

    this.pending.set(true);
    try {
      await signup({ email, password, displayName, acceptTerms: true });
      this.sentTo.set(email);
    } catch (error) {
      this.toasts.show(this.message(error instanceof ApiError ? error.code : 'UNKNOWN'));
    } finally {
      this.pending.set(false);
    }
  }

  /** Regras iguais às do servidor (nome 2–60, e-mail válido, senha 6–64), com mensagem do Hearthy por campo. */
  private validate(name: string, email: string, password: string): FieldErrors {
    const text = this.i18n.text().auth as Record<string, string>;
    const errors: FieldErrors = {};
    if (name.length < 2 || name.length > 60) {
      errors.name = text['nameInvalid'];
    }
    if (!EMAIL_PATTERN.test(email) || email.length > 254) {
      errors.email = text['emailInvalid'];
    }
    if (password.length > PASSWORD_MAX_LENGTH || !isStrongPassword(password)) {
      errors.password = text['passwordInvalid'];
    }
    return errors;
  }

  protected onPasswordInput(event: Event): void {
    this.password.set((event.target as HTMLInputElement).value);
  }

  /** Conta confirmada: manda para a entrada com o aviso no topo. */
  protected onConfirmed(): void {
    this.toasts.show(this.i18n.text().feedback.verified, 'info');
    void this.router.navigateByUrl('/entrar');
  }

  /** Texto para um código de erro. Código sem tradução cai na mensagem genérica. */
  protected message(code: string): string {
    const feedback = this.i18n.text().feedback as Record<string, string>;
    return feedback[code] ?? feedback['UNKNOWN'];
  }

  protected togglePassword(): void {
    this.showPassword.update((shown) => !shown);
  }
}
