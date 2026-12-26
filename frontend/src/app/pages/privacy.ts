import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

import { I18n } from '../i18n/i18n.service';

@Component({
  selector: 'app-privacy',
  imports: [RouterLink],
  templateUrl: './privacy.html',
  styleUrl: './page.css',
})
export class Privacy {
  protected readonly i18n = inject(I18n);
}
