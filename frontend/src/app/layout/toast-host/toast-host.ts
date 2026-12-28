import { Component, inject } from '@angular/core';

import { Toasts } from '../../core/toast/toast';
import { I18n } from '../../core/i18n/i18n.service/i18n.service';

/** Pilha de avisos do canto superior direito. Fica montada uma vez, no shell da aplicação. */
@Component({
  selector: 'app-toast-host',
  templateUrl: './toast-host.html',
  styleUrl: './toast-host.css',
})
export class ToastHost {
  protected readonly i18n = inject(I18n);
  protected readonly toasts = inject(Toasts);
}
