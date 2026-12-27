import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { ApiError, apiRequest } from './api';

/**
 * Guarda das rotas privadas. Sem sessão válida (401 em `GET /v1/me`), manda para a entrada.
 * Outros erros (rede, servidor) deixam a página abrir, que mostra o próprio estado de erro.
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
