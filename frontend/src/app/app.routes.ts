import { Routes } from '@angular/router';

import { Landing } from './landing/landing';
import { Login } from './pages/login';
import { NotFound } from './pages/not-found';
import { Privacy } from './pages/privacy';
import { Terms } from './pages/terms';

export const routes: Routes = [
  { path: '', component: Landing },
  { path: 'entrar', component: Login },
  { path: 'terms', component: Terms },
  { path: 'privacy', component: Privacy },
  { path: '**', component: NotFound },
];
