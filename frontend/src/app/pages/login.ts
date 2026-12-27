import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { I18n } from '../i18n/i18n.service';

/** Tela de entrada. Formulário e botão Google ainda não estão ligados ao backend. */
@Component({
  selector: 'app-login',
  imports: [RouterLink],
  templateUrl: './login.html',
  styleUrl: './auth.css',
})
export class Login {
  protected readonly i18n = inject(I18n);
  protected readonly showPassword = signal(false);

  /** Ainda sem autenticação: o envio não faz nada até o provedor ser escolhido (docs/pendencias.md). */
  protected submit(event: Event): void {
    event.preventDefault();
  }

  protected togglePassword(): void {
    this.showPassword.update((shown) => !shown);
  }
}
