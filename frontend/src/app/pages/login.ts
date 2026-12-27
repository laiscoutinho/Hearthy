import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

import { I18n } from '../i18n/i18n.service';

/** Tela de entrada. Os métodos de login ainda não estão ligados ao backend. */
@Component({
  selector: 'app-login',
  imports: [RouterLink],
  template: `
    @let t = i18n.text();
    <section class="login container" aria-labelledby="login-title">
      <h1 id="login-title">{{ t.login.title }}</h1>
      <p class="lead">{{ t.login.lead }}</p>
      <div class="methods">
        <button type="button" class="button">{{ t.login.google }}</button>
        <button type="button" class="button secondary">{{ t.login.email }}</button>
      </div>
      <a routerLink="/">{{ t.login.back }}</a>
    </section>
  `,
  styles: [
    `
      .login {
        display: grid;
        justify-items: center;
        gap: var(--space-2);
        padding-block: var(--space-5);
        text-align: center;
      }

      h1 {
        font-size: clamp(2rem, 5vw, 3rem);
        font-weight: 700;
        letter-spacing: -0.015em;
      }

      .lead {
        max-width: 30rem;
        margin: 0;
      }

      .methods {
        display: grid;
        gap: var(--space-1);
        width: min(100%, 22rem);
        margin-block: var(--space-2);
      }

      .methods .button {
        width: 100%;
      }
    `,
  ],
})
export class Login {
  protected readonly i18n = inject(I18n);
}
