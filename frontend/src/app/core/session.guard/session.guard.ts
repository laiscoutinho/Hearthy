import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { ApiError, apiRequest } from '../api/api';

/**
 * Acesso às rotas, definido aqui e em app.routes.ts:
 * - pública: sem guarda (landing, termos, privacidade, convite, verificação, 404);
 * - só visitante: `requireGuest`, quem já tem sessão vai para /inicio (entrar, cadastro);
 * - privada: `requireSession`, sem sessão vai para /entrar (início, configurações, perfil, criar grupo).
 *   O onboarding não bloqueia mais a entrada: a tela inicial mostra o passo a passo.
 * Erros de rede ou servidor deixam a página abrir, que mostra o próprio estado de erro.
 */
export const requireSession: CanActivateFn = async () => {
  const router = inject(Router);
  try {
    await apiRequest('GET', '/me');
    return true;
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) {
      return router.createUrlTree(['/entrar']);
    }
    return true;
  }
};

export const requireGuest: CanActivateFn = async () => {
  const router = inject(Router);
  try {
    await apiRequest('GET', '/me');
    return router.createUrlTree(['/inicio']);
  } catch {
    return true;
  }
};
