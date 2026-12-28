import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { ApiError } from '../../../core/api/api';
import { I18n } from '../../../core/i18n/i18n.service/i18n.service';
import { Toasts } from '../../../core/toast/toast';
import { acceptTerms, logout } from '../auth/auth';

/**
 * Pergunta a quem entrou sem ter aceitado os termos (ex.: conta criada com Google).
 * Sem o aceite, o guarda de sessão não libera as rotas privadas (core/session.guard).
 */
@Component({
  selector: 'app-accept-terms',
  imports: [RouterLink],
  templateUrl: './accept-terms.html',
  styleUrl: '../../../shared/auth-form/auth-form.css',
})
export class AcceptTerms {
  protected readonly i18n = inject(I18n);
  private readonly router = inject(Router);
  private readonly toasts = inject(Toasts);

  protected readonly pending = signal(false);

  protected async accept(): Promise<void> {
    if (this.pending()) {
      return;
    }
    this.pending.set(true);
    try {
      await acceptTerms();
      await this.router.navigateByUrl('/inicio');
    } catch (error) {
      this.toasts.show(this.message(error instanceof ApiError ? error.code : 'UNKNOWN'));
    } finally {
      this.pending.set(false);
    }
  }

  /** Não aceitou: encerra a sessão e volta para a entrada. */
  protected async decline(): Promise<void> {
    try {
      await logout();
    } catch {
      // Mesmo com falha de rede, a tela volta para a entrada; a sessão expira pelo próprio backend.
    }
    await this.router.navigateByUrl('/entrar');
  }

  private message(code: string): string {
    const feedback = this.i18n.text().feedback as Record<string, string>;
    return feedback[code] ?? feedback['UNKNOWN'];
  }
}
