import { Component, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';

import { I18n } from '../../core/i18n/i18n.service/i18n.service';

interface PathCrumb {
  label: string;
  /** Sem link: é a tela atual. */
  link?: string;
}

/**
 * Caminho da tela ("Início > Configurações") e botão de voltar só com ícone.
 * `back` leva para a rota anterior; sem ele, o botão não aparece.
 */
@Component({
  selector: 'app-page-path',
  imports: [RouterLink],
  templateUrl: './page-path.html',
  styleUrl: './page-path.css',
})
export class PagePath {
  protected readonly i18n = inject(I18n);

  readonly crumbs = input.required<PathCrumb[]>();
  readonly back = input<string | null>(null);
}
