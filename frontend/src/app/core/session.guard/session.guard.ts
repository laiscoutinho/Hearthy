import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { Account, AccountInfo } from '../account/account';
import { ApiError, apiRequest } from '../api/api';

/** Tela que pede o aceite dos termos a quem ainda não aceitou (ex.: entrou com Google). */
export const ACCEPT_TERMS_PATH = '/aceitar-termos';

/**
 * Acesso às rotas, definido aqui e em app.routes.ts:
 * - pública: sem guarda (landing, termos, privacidade, convite, verificação, 404);
 * - só visitante: `requireGuest`, quem já tem sessão vai para /inicio (entrar, cadastro);
 * - privada: `requireSession`, sem sessão vai para /entrar (início, configurações, perfil, criar grupo).
 *   Sem o aceite dos termos (`termsAccepted` em /me), só a tela de aceite fica disponível.
 *   O onboarding não bloqueia mais a entrada: a tela inicial mostra o passo a passo.
 * Erros de rede ou servidor deixam a página abrir, que mostra o próprio estado de erro.
 */
export const requireSession: CanActivateFn = async (_route, state) => {
  const router = inject(Router);
  const account = inject(Account);
  try {
    const response = await apiRequest('GET', '/me');
    const me = (await response.json()) as AccountInfo & { termsAccepted?: boolean };
    // Guarda fundo, nome e foto para as telas privadas usarem sem outra chamada.
    account.store(me);
    const onAcceptPage = state.url.startsWith(ACCEPT_TERMS_PATH);
    if (me.termsAccepted !== true) {
      return onAcceptPage ? true : router.createUrlTree([ACCEPT_TERMS_PATH]);
    }
    return onAcceptPage ? router.createUrlTree(['/inicio']) : true;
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
