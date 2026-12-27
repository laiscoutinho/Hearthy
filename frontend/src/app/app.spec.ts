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

  const trigger = (page: HTMLElement) => page.querySelector<HTMLButtonElement>('app-language-select .trigger')!;

  it('mostra a página não encontrada em endereço inexistente', async () => {
    const { page } = await render('/nao-existe');

    expect(page.querySelector('h1')?.textContent).toContain('This fire went out');
  });

  it('abre o seletor de idioma com opções e bandeiras', async () => {
    const { fixture, page } = await render('/');
    trigger(page).click();
    await fixture.whenStable();

    expect(trigger(page).getAttribute('aria-expanded')).toBe('true');
    const options = page.querySelectorAll('[role="option"]');
    expect(options).toHaveLength(2);
    expect(options[0].querySelector('app-flag')).not.toBeNull();
  });

  it('troca o site para português do Brasil pelo seletor', async () => {
    const { fixture, page } = await render('/');
    trigger(page).click();
    await fixture.whenStable();
    page.querySelector<HTMLElement>('[role="option"][lang="pt-BR"]')!.click();
    await fixture.whenStable();

    expect(page.querySelector('h1')?.textContent).toContain('Reúna');
    expect(document.documentElement.lang).toBe('pt-BR');
    expect(trigger(page).getAttribute('aria-expanded')).toBe('false');
  });

  it('fecha o seletor com Escape', async () => {
    const { fixture, page } = await render('/');
    trigger(page).click();
    await fixture.whenStable();
    page.querySelector<HTMLElement>('[role="listbox"]')!.dispatchEvent(
      new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }),
    );
    await fixture.whenStable();

    expect(page.querySelector('[role="listbox"]')).toBeNull();
  });

  it('o botão Entrar do cabeçalho leva para a página de entrada', async () => {
    const { page } = await render('/');
    const link = page.querySelector<HTMLAnchorElement>('a.button.ghost')!;

    expect(link.getAttribute('href')).toContain('/entrar');
  });

  it('a página de entrada mostra as duas opções sem pedir dados', async () => {
    const { page } = await render('/entrar');

    expect(page.textContent).toContain('Sign in to Hearthy');
    expect(page.querySelector('input')).toBeNull();
  });
});
