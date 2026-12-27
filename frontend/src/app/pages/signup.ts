import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { ApiError } from '../core/api';
import { signup } from '../core/auth';
import { I18n } from '../i18n/i18n.service';

/** Tela de cadastro. Depois de enviar, pede para a pessoa confirmar o e-mail. Google fica para depois. */
@Component({
  selector: 'app-signup',
  imports: [RouterLink],
  templateUrl: './signup.html',
  styleUrl: './auth.css',
})
export class Signup {
  protected readonly i18n = inject(I18n);

  protected readonly showPassword = signal(false);
  protected readonly pending = signal(false);
  protected readonly errorCode = signal<string | null>(null);
  /** E-mail para o qual o link foi pedido. Quando preenchido, a tela mostra a confirmação no lugar do formulário. */
  protected readonly sentTo = signal<string | null>(null);

  protected async submit(event: Event): Promise<void> {
    event.preventDefault();
    if (this.pending()) {
      return;
    }
    const form = event.target as HTMLFormElement;
    const data = new FormData(form);
    const displayName = String(data.get('name') ?? '').trim();
    const email = String(data.get('email') ?? '').trim();
    const password = String(data.get('password') ?? '');

    this.pending.set(true);
    this.errorCode.set(null);
    try {
      await signup({ email, password, displayName });
      this.sentTo.set(email);
    } catch (error) {
      this.errorCode.set(error instanceof ApiError ? error.code : 'UNKNOWN');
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
