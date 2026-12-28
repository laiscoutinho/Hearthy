import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { App } from './app';
import { provideI18n } from './core/i18n/i18n.providers/i18n.providers';
import { routes } from './app.routes';

describe('App', () => {
  async function render(url: string) {
    TestBed.configureTestingModule({ providers: [provideI18n(), provideRouter(routes)] });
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
    expect(options).toHaveLength(3);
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

  it('o cabeçalho da landing fica fixo e ganha fundo sólido ao rolar', async () => {
    const { fixture, page } = await render('/');
    const header = page.querySelector<HTMLElement>('.site-header')!;

    expect(header.classList).toContain('is-transparent');
    expect(header.classList).not.toContain('is-scrolled');

    Object.defineProperty(window, 'scrollY', { configurable: true, value: 300 });
    window.dispatchEvent(new Event('scroll'));
    fixture.detectChanges();

    expect(header.classList).toContain('is-scrolled');
    Object.defineProperty(window, 'scrollY', { configurable: true, value: 0 });
  });

  it('o botão Entrar do cabeçalho leva para a página de entrada', async () => {
    const { page } = await render('/');
    const link = page.querySelector<HTMLAnchorElement>('.site-header a.button')!;

    expect(link.getAttribute('href')).toContain('/entrar');
  });

  it('a página de entrada mostra e-mail, senha e o botão Google abaixo', async () => {
    const { page } = await render('/entrar');
    const inputs = page.querySelectorAll('input');

    expect(page.querySelector('h1')?.textContent).toContain('Sign in to Hearthy');
    expect(inputs).toHaveLength(3);
    expect(inputs[0].getAttribute('type')).toBe('email');
    expect(inputs[1].getAttribute('type')).toBe('password');
    expect(inputs[2].getAttribute('type')).toBe('checkbox');
    expect(page.querySelector('button.google')).not.toBeNull();
  });

  it('a página de cadastro tem nome, e-mail e senha, e link para entrar', async () => {
    const { page } = await render('/cadastro');

    expect(page.querySelector('h1')?.textContent).toContain('Create your account');
    expect(page.querySelectorAll('input')).toHaveLength(4);
    expect(page.querySelector('a[href="/entrar"]')).not.toBeNull();
  });

  it('o botão do olho mostra e oculta a senha', async () => {
    const { fixture, page } = await render('/entrar');
    const password = page.querySelector<HTMLInputElement>('#login-password')!;
    const toggle = page.querySelector<HTMLButtonElement>('.toggle')!;

    expect(password.type).toBe('password');
    toggle.click();
    await fixture.whenStable();
    expect(password.type).toBe('text');
    expect(toggle.getAttribute('aria-pressed')).toBe('true');
    toggle.click();
    await fixture.whenStable();
    expect(password.type).toBe('password');
  });

  it('a página de entrada leva para o cadastro', async () => {
    const login = await render('/entrar');
    expect(login.page.querySelector('a[href="/cadastro"]')).not.toBeNull();
  });

  it('a página 404 oferece voltar ao início e entrar', async () => {
    const { page } = await render('/nao-existe');

    expect(page.querySelector('a[href="/"]')).not.toBeNull();
    expect(page.querySelector('a[href="/entrar"]')).not.toBeNull();
  });

  it('o seletor de idioma mostra só a bandeira, com o nome no rótulo acessível', async () => {
    const { page } = await render('/');

    expect(trigger(page).querySelector('.name')).toBeNull();
    expect(trigger(page).textContent?.trim()).toBe('');
    expect(trigger(page).getAttribute('aria-label')).toContain('English (United States)');
  });
});
