import { Component, inject } from '@angular/core';

import { CookieConsent } from '../../cookies/cookie-consent/cookie-consent';
import { I18n } from '../../../core/i18n/i18n.service/i18n.service';

/** Política de privacidade. Pública, pelo mesmo motivo dos termos. */
@Component({
  selector: 'app-privacy',
  imports: [],
  templateUrl: './privacy.html',
  styleUrl: '../legal.css',
})
export class Privacy {
  protected readonly i18n = inject(I18n);
  protected readonly consent = inject(CookieConsent);
}
