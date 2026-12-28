import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import { ApiError, apiUrl } from '../../../core/api/api';
import { login } from '../auth/auth';
import { Toasts } from '../../../core/toast/toast';
import { I18n } from '../../../core/i18n/i18n.service/i18n.service';

/** Formato mínimo de e-mail: algo@algo.algo, sem espaços. O backend valida o resto. */
const EMAIL_FORMAT = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

/**
 * Tela de entrada. Envia para o backend e grava a sessão nos cookies. O login com Google é um redirecionamento
 * para o backend, que devolve para cá com ?erro=CODIGO quando algo falha.
 */
@Component({
  selector: 'app-login',
  imports: [RouterLink],
  templateUrl: './login.html',
  styleUrl: '../../../shared/auth-form/auth-form.css',
})
export class Login implements OnInit {
  protected readonly i18n = inject(I18n);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly toasts = inject(Toasts);

  protected readonly showPassword = signal(false);
  protected readonly pending = signal(false);

  ngOnInit(): void {
    // Volta do login com Google com erro: mostra a mensagem e tira o parâmetro da barra de endereço.
    const erro = this.route.snapshot.queryParamMap.get('erro');
    if (erro) {
      this.toasts.show(this.message(erro));
      void this.router.navigate([], { queryParams: { erro: null }, replaceUrl: true });
    }
  }

  /** Redireciona o navegador para o início do login com Google no backend. */
  protected loginWithGoogle(): void {
    window.location.href = apiUrl('/auth/google/start');
  }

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
