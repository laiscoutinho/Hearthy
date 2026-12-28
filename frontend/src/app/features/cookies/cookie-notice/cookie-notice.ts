import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

import { CookieConsent } from '../cookie-consent/cookie-consent';
import { I18n } from '../../../core/i18n/i18n.service/i18n.service';

/**
 * Aviso de cookies (LGPD), na primeira visita. O visitante escolhe "Só os necessários" ou
 * "Aceitar todos" (que liga as métricas de uso anônimas). Some depois da escolha.
 */
@Component({
  selector: 'app-cookie-notice',
  imports: [RouterLink],
  templateUrl: './cookie-notice.html',
  styleUrl: './cookie-notice.css',
})
export class CookieNotice {
  protected readonly i18n = inject(I18n);
  protected readonly consent = inject(CookieConsent);
}
