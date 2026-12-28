import { ActivatedRouteSnapshot } from '@angular/router';

/**
 * Qual cabeçalho e rodapé a rota pede. Vem de `data.chrome` em app.routes.ts:
 * - public: cabeçalho público e rodapé da landing (entrada, cadastro, termos, 404);
 * - private: layout privado com cabeçalho e rodapé pequeno;
 * - home: layout privado sem rodapé, com a tela inicial em tela cheia.
 */
export type Chrome = 'public' | 'private' | 'home';

/** Desce até a rota mais interna e devolve os dados dela. */
export function leafData(root: ActivatedRouteSnapshot): Record<string, unknown> {
  let node = root;
  while (node.firstChild) node = node.firstChild;
  return node.data;
}

export function chromeOf(root: ActivatedRouteSnapshot): Chrome {
  return (leafData(root)['chrome'] as Chrome | undefined) ?? 'public';
}
