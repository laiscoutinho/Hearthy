import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withInMemoryScrolling, withRouterConfig, withViewTransitions } from '@angular/router';

import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(
      routes,
      withInMemoryScrolling({ anchorScrolling: 'enabled', scrollPositionRestoration: 'enabled' }),
      // permite clicar de novo no mesmo link de seção
      withRouterConfig({ onSameUrlNavigation: 'reload' }),
      // transição suave entre páginas (entrar ↔ cadastro); o CSS desliga para quem reduz movimento
      withViewTransitions(),
    ),
  ],
};
