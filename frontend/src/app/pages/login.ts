import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { ApiError } from '../core/api';
import { login } from '../core/auth';
import { I18n } from '../i18n/i18n.service';

/** Tela de entrada. Envia para o backend e grava a sessão nos cookies. Google fica para depois (docs/pendencias.md). */
@Component({
  selector: 'app-login',
  imports: [RouterLink],
  templateUrl: './login.html',
  styleUrl: './auth.css',
})
export class Login {
  protected readonly i18n = inject(I18n);
  private readonly router = inject(Router);

  protected readonly showPassword = signal(false);
  protected readonly pending = signal(false);
  /** Código de erro do backend (ex.: INVALID_CREDENTIALS). `null` quando não há erro. */
  protected readonly errorCode = signal<string | null>(null);

  protected async submit(event: Event): Promise<void> {
    event.preventDefault();
    // Bloqueia reenvio enquanto a requisição anterior não terminou.
    if (this.pending()) {
      return;
    }
    const form = event.target as HTMLFormElement;
    const data = new FormData(form);
    const email = String(data.get('email') ?? '').trim();
    const password = String(data.get('password') ?? '');

    this.pending.set(true);
    this.errorCode.set(null);
    try {
      await login(email, password);
      await this.router.navigateByUrl('/inicio');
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
