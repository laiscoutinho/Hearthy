import { Component, inject } from '@angular/core';

import { I18n } from '../i18n/i18n.service';
import { ThemeService } from '../core/theme';

/** Alterna entre tema escuro (padrão) e claro. O nome do que acontece aparece na dica. */
@Component({
  selector: 'app-theme-toggle',
  templateUrl: './theme-toggle.html',
  styleUrl: './theme-toggle.css',
})
export class ThemeToggle {
  protected readonly i18n = inject(I18n);
  protected readonly theme = inject(ThemeService);
}
