import { Routes } from '@angular/router';

import { requireGuest, requireSession } from './core/session.guard';
import { Landing } from './landing/landing';
import { Home } from './pages/home';
import { Invite } from './pages/invite';
import { Login } from './pages/login';
import { NotFound } from './pages/not-found';
import { Onboarding } from './pages/onboarding';
import { Privacy } from './pages/privacy';
import { Profile } from './pages/profile';
import { ResetPassword } from './pages/reset-password';
import { Settings } from './pages/settings';
import { Signup } from './pages/signup';
import { Terms } from './pages/terms';
import { VerifyEmail } from './pages/verify-email';
import { PrivateLayout } from './layout/private-layout';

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
    ],
  },
  { path: '**', component: NotFound, data: { chrome: 'public' } },
];
