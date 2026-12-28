import { describe, expect, it } from 'vitest';

import { requireGuest, requireSession } from './core/session.guard/session.guard';
import { routes } from './app.routes';

/** Rotas privadas ficam dentro do layout privado (`path: ''`), então a busca vai também pelos filhos. */
const flat = routes.flatMap((route) => [route, ...(route.children ?? [])]);
const byPath = (path: string) => flat.find((route) => route.path === path);

describe('matriz de acesso', () => {
  it('deixa sem guarda a landing, termos, privacidade, verificação, recuperação e o 404', () => {
    const unguarded = routes.filter((route) => !route.canActivate?.length).map((route) => route.path);
    expect(unguarded).toEqual(['', 'terms', 'privacy', 'verificar-email', 'recuperar-senha', '**']);
  });

  it('exige sessão no layout privado, que cobre todas as rotas privadas', () => {
    const layout = routes.find((route) => route.children);
    expect(layout?.canActivate).toEqual([requireSession]);
    for (const path of ['inicio', 'bem-vindo', 'perfil', 'configuracoes', 'convite/:token']) {
      expect(byPath(path), path).toBeDefined();
    }
  });

  it('o início não exige onboarding concluído: o passo a passo acontece na própria tela', () => {
    expect(byPath('inicio')?.canActivate).toBeUndefined();
  });

  it('entrar e cadastro são só para visitante', () => {
    expect(byPath('entrar')?.canActivate).toEqual([requireGuest]);
    expect(byPath('cadastro')?.canActivate).toEqual([requireGuest]);
  });
});

describe('cromo de cada rota', () => {
  const chromeOf = (path: string) => byPath(path)?.data?.['chrome'];

  it('a landing, login, cadastro, termos, privacidade e 404 usam o cabeçalho público', () => {
    for (const path of ['', 'entrar', 'cadastro', 'terms', 'privacy', '**']) {
      expect(chromeOf(path), path).toBe('public');
    }
  });

  it('o início usa o cabeçalho de início, e as demais rotas privadas usam o privado', () => {
    expect(chromeOf('inicio')).toBe('home');
    expect(chromeOf('verificar-email')).toBe('public');
    for (const path of ['bem-vindo', 'perfil', 'configuracoes', 'convite/:token']) {
      expect(chromeOf(path), path).toBe('private');
    }
  });
});
