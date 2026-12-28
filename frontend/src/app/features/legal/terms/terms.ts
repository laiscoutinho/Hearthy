import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

import { I18n } from '../../../core/i18n/i18n.service/i18n.service';

/** Termos de uso. Pública: quem ainda não tem conta precisa ler antes de aceitar. */
@Component({
  selector: 'app-terms',
  imports: [RouterLink],
  templateUrl: './terms.html',
  styleUrl: '../legal.css',
})
export class Terms {
  protected readonly i18n = inject(I18n);
}
