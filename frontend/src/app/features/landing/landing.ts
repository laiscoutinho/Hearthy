import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

import { I18n } from '../../core/i18n/i18n.service/i18n.service';
import { Reveal } from './reveal/reveal';
import { Spotlight } from './spotlight/spotlight';

/** Traços dos ícones das funcionalidades (viewBox 24x24). */
const icons: Record<string, string> = {
  chat: 'M4 5h16v11H9l-5 4z',
  poll: 'M5 20V11M12 20V4M19 20v-6',
  calendar: 'M4 6h16v14H4zM4 10h16M8 3v5M16 3v5',
  letter: 'M3 6h18v13H3zM3 7l9 7 9-7',
  game: 'M8 8a4 4 0 1 1 5 4c-1 .5-1 1-1 3M12 19v1',
  avatar: 'M12 4a4 4 0 1 1 0 8 4 4 0 0 1 0-8zM4 21c1-8 15-8 16 0',
  gift: 'M4 11h16v9H4zM3 7h18v4H3zM12 7v13M12 7C5 6 8 0 12 7c4-7 7-1 0 0',
  market: 'M4 9l2-5h12l2 5zM5 9v11h14V9M10 20v-6h4v6',
  star: 'M12 3l3 6 6 1-4.5 4 1 6-5.5-3-5.5 3 1-6L3 10l6-1z',
  clock: 'M12 3a9 9 0 1 1 0 18 9 9 0 0 1 0-18zM12 7v5l4 2',
  spark: 'M12 2c1 7 3 9 10 10-7 1-9 3-10 10-1-7-3-9-10-10 7-1 9-3 10-10z',
};

@Component({
  selector: 'app-landing',
  imports: [RouterLink, Reveal, Spotlight],
  templateUrl: './landing.html',
  styleUrl: './landing.css',
})
export class Landing {
  protected readonly i18n = inject(I18n);
  protected readonly icons = icons;
}
