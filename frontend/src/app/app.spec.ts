import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { App } from './app';
import { routes } from './app.routes';

describe('App', () => {
  async function render(url: string) {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideRouter(routes)] });
    const fixture = TestBed.createComponent(App);
    await TestBed.inject(Router).navigateByUrl(url);
    await fixture.whenStable();
    return { fixture, page: fixture.nativeElement as HTMLElement };
  }

  it('mostra a página não encontrada em endereço inexistente', async () => {
    const { page } = await render('/nao-existe');

    expect(page.querySelector('h1')?.textContent).toContain('This fire went out');
  });

  it('troca o site para português do Brasil', async () => {
    const { fixture, page } = await render('/');
    page.querySelector<HTMLButtonElement>('button[lang="pt-BR"]')!.click();
    await fixture.whenStable();

    expect(page.querySelector('h1')?.textContent).toContain('já conhece');
    expect(document.documentElement.lang).toBe('pt-BR');
  });

  it('abre o aviso de acesso sem pedir nenhum dado', async () => {
    const { page } = await render('/');
    const dialog = page.querySelector('dialog')!;
    // jsdom não implementa showModal
    dialog.showModal = vi.fn();
    page.querySelector<HTMLButtonElement>('button.access')!.click();

    expect(dialog.showModal).toHaveBeenCalled();
    expect(dialog.querySelector('input')).toBeNull();
  });
});
