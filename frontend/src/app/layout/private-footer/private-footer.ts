import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

import { ThemeService } from '../../core/theme/theme';
import { I18n } from '../../core/i18n/i18n.service/i18n.service';
import { siteLinks } from '../../core/site-links/site-links';

/** Rodapé das rotas privadas: logo centralizada, "desenvolvido com carinho por Coutinho Labs" e os termos. */
@Component({
  selector: 'app-private-footer',
  imports: [RouterLink],
  templateUrl: './private-footer.html',
  styleUrl: './private-footer.css',
})
export class PrivateFooter {
  protected readonly i18n = inject(I18n);
  private readonly theme = inject(ThemeService);
  protected readonly links = siteLinks;
  /** Tema claro usa o logo escuro; o escuro usa o logo claro. */
  protected readonly light = computed(() => this.theme.theme() === 'light');
}
