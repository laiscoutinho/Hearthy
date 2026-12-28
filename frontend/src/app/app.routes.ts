import { Routes } from '@angular/router';

import { requireGuest, requireSession } from './core/session.guard/session.guard';
import { Landing } from './features/landing/landing';
import { Home } from './features/groups/home/home';
import { Invite } from './features/groups/invite/invite';
import { AcceptTerms } from './features/auth/accept-terms/accept-terms';
import { Login } from './features/auth/login/login';
import { NotFound } from './layout/not-found/not-found';
import { Onboarding } from './features/groups/onboarding/onboarding';
import { Privacy } from './features/legal/privacy/privacy';
import { Profile } from './features/account/profile/profile';
import { ResetPassword } from './features/auth/reset-password/reset-password';
import { Settings } from './features/settings/settings';
import { Signup } from './features/auth/signup/signup';
import { Terms } from './features/legal/terms/terms';
import { VerifyEmail } from './features/auth/verify-email/verify-email';
import { PrivateLayout } from './layout/private-layout/private-layout';

/**
 * Matriz de acesso (detalhes em docs/decisoes.md):
 * - pública: landing, entrar, cadastro, termos, privacidade, verificação e 404 (sem trilha nem voltar);
 * - só visitante: entrar e cadastro (quem já tem sessão vai para /inicio);
 * - privada: layout privado (cabeçalho, tela e rodapé) com sessão obrigatória; sem sessão vai para /entrar.
 *   A tela inicial usa o mesmo layout, sem rodapé. O onboarding é um passo a passo dentro dela.
 *
 * `data.chrome` diz ao shell qual cabeçalho e rodapé mostrar: 'public' | 'private' | 'home'.
 */
export const routes: Routes = [
  { path: '', component: Landing, data: { chrome: 'public', transparentHeader: true } },
  { path: 'entrar', component: Login, canActivate: [requireGuest], data: { chrome: 'public' } },
  { path: 'cadastro', component: Signup, canActivate: [requireGuest], data: { chrome: 'public' } },
  { path: 'terms', component: Terms, data: { chrome: 'public' } },
  { path: 'privacy', component: Privacy, data: { chrome: 'public' } },
  { path: 'verificar-email', component: VerifyEmail, data: { chrome: 'public' } },
  { path: 'recuperar-senha', component: ResetPassword, data: { chrome: 'public' } },
  {
    path: '',
    component: PrivateLayout,
    canActivate: [requireSession],
    children: [
      { path: 'inicio', component: Home, data: { chrome: 'home' } },
      { path: 'bem-vindo', component: Onboarding, data: { chrome: 'private' } },
      { path: 'perfil', component: Profile, data: { chrome: 'private' } },
      { path: 'configuracoes', component: Settings, data: { chrome: 'private' } },
      { path: 'convite/:token', component: Invite, data: { chrome: 'private' } },
      { path: 'aceitar-termos', component: AcceptTerms, data: { chrome: 'private' } },
    ],
  },
  { path: '**', component: NotFound, data: { chrome: 'public' } },
];
