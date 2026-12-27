import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

import { I18n } from '../i18n/i18n.service';

@Component({
  selector: 'app-not-found',
  imports: [RouterLink],
  templateUrl: './not-found.html',
  styleUrl: './page.css',
})
export class NotFound {
  protected readonly i18n = inject(I18n);
}
