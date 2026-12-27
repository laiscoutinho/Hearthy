import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { I18n } from '../i18n/i18n.service';

/** Tela de cadastro. Formulário e botão Google ainda não estão ligados ao backend. */
@Component({
  selector: 'app-signup',
  imports: [RouterLink],
  templateUrl: './signup.html',
  styleUrl: './auth.css',
})
export class Signup {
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
