import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { ApiError } from '../../../core/api/api';
import { login } from '../auth/auth';
import { Toasts } from '../../../core/toast/toast';
import { I18n } from '../../../core/i18n/i18n.service/i18n.service';

/** Formato mínimo de e-mail: algo@algo.algo, sem espaços. O backend valida o resto. */
const EMAIL_FORMAT = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

/** Tela de entrada. Envia para o backend e grava a sessão nos cookies. Google fica para depois (docs/pendencias.md). */
@Component({
  selector: 'app-login',
  imports: [RouterLink],
  templateUrl: './login.html',
  styleUrl: '../../../shared/auth-form/auth-form.css',
})
export class Login {
  protected readonly i18n = inject(I18n);
  private readonly router = inject(Router);
  private readonly toasts = inject(Toasts);

  protected readonly showPassword = signal(false);
  protected readonly pending = signal(false);
  /** Aceite dos termos: exigido antes de entrar. Fica na tela, não no backend (docs/pendencias.md). */
  protected readonly termsAccepted = signal(false);
  protected readonly termsMissing = signal(false);

  protected async submit(event: Event): Promise<void> {
    event.preventDefault();
    // Bloqueia reenvio enquanto a requisição anterior não terminou.
    if (this.pending()) {
      return;
    }
    this.termsMissing.set(!this.termsAccepted());
    if (this.termsMissing()) {
      this.toasts.show(this.i18n.text().legal.acceptRequired);
      return;
    }
    const form = event.target as HTMLFormElement;
    const data = new FormData(form);
    const email = String(data.get('email') ?? '').trim();
    const password = String(data.get('password') ?? '');
    // Validação própria, com toast: o formulário não usa a validação nativa do navegador.
    if (!email || !password) {
      this.toasts.show(this.i18n.text().feedback.fieldsRequired);
      return;
    }
    if (!EMAIL_FORMAT.test(email)) {
      this.toasts.show(this.i18n.text().feedback.emailFormat);
      return;
    }

    this.pending.set(true);
    try {
      await login(email, password);
      await this.router.navigateByUrl('/inicio');
    } catch (error) {
      this.toasts.show(this.message(error instanceof ApiError ? error.code : 'UNKNOWN'));
    } finally {
      this.pending.set(false);
    }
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
