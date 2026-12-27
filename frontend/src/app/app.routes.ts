import { Routes } from '@angular/router';

import { requireSession } from './core/session.guard';
import { Landing } from './landing/landing';
import { Home } from './pages/home';
import { Invite } from './pages/invite';
import { Login } from './pages/login';
import { NotFound } from './pages/not-found';
import { Privacy } from './pages/privacy';
import { Settings } from './pages/settings';
import { Signup } from './pages/signup';
import { Terms } from './pages/terms';
import { VerifyEmail } from './pages/verify-email';

export const routes: Routes = [
  { path: '', component: Landing },
  { path: 'entrar', component: Login },
  { path: 'cadastro', component: Signup },
  { path: 'verificar-email', component: VerifyEmail },
  { path: 'inicio', component: Home, canActivate: [requireSession] },
  { path: 'configuracoes', component: Settings, canActivate: [requireSession] },
  { path: 'convite/:token', component: Invite },
  { path: 'terms', component: Terms },
  { path: 'privacy', component: Privacy },
  { path: '**', component: NotFound },
];
