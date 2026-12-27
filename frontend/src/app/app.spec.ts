import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { App } from './app';
import { provideI18n } from './i18n/i18n.providers';
import { routes } from './app.routes';

describe('App', () => {
  async function render(url: string) {
    localStorage.clear();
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

  it('o botão Entrar do cabeçalho leva para a página de entrada', async () => {
    const { page } = await render('/');
    const link = page.querySelector<HTMLAnchorElement>('a.button.ghost')!;

    expect(link.getAttribute('href')).toContain('/entrar');
  });

  it('a página de entrada mostra e-mail, senha e o botão Google abaixo', async () => {
    const { page } = await render('/entrar');
    const inputs = page.querySelectorAll('input');

    expect(page.querySelector('h1')?.textContent).toContain('Sign in to Hearthy');
    expect(inputs).toHaveLength(2);
    expect(inputs[0].getAttribute('type')).toBe('email');
    expect(inputs[1].getAttribute('type')).toBe('password');
    expect(page.querySelector('button.google')).not.toBeNull();
  });

  it('a página de cadastro tem nome, e-mail e senha, e link para entrar', async () => {
    const { page } = await render('/cadastro');

    expect(page.querySelector('h1')?.textContent).toContain('Create your account');
    expect(page.querySelectorAll('input')).toHaveLength(3);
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

  it('a tela inicial mostra o grupo escolhido e no máximo cinco no anel', async () => {
    const { page } = await render('/inicio');

    expect(page.querySelector('h1')?.textContent).toContain('Your groups');
    expect(page.querySelectorAll('.ring-item')).toHaveLength(6);
    expect(page.querySelectorAll('.ring-item:not(.is-hidden)')).toHaveLength(5);
    expect(page.querySelector('.ring-item.is-selected')?.getAttribute('aria-label')).toBe('Us two');
  });

  it('a ficha do grupo escolhido mostra o nome, a data de criação, o admin e quando cada um esteve ativo', async () => {
    const { page } = await render('/inicio');

    expect(page.querySelector('.sheet .group-name')?.textContent).toBe('Us two');
    expect(page.querySelector('.sheet .created')?.textContent).toContain('Created');
    expect(page.querySelectorAll('.sheet .person')).toHaveLength(2);
    expect(page.querySelector('.sheet .facts')?.textContent).toContain('3 notifications to see');
    expect(page.querySelector('.sheet .person.is-admin .admin-tag')?.textContent).toBe('Admin');
    const seen = [...page.querySelectorAll('.sheet .person-seen')].map((el) => el.textContent?.trim());
    expect(seen).toEqual(['Active today', 'Active yesterday']);
  });

  it('o sino mostra o total de notificações de todos os grupos', async () => {
    const { page } = await render('/inicio');

    // 3 + 0 + 12 + 1 + 5 + 0
    expect(page.querySelector('.topbar .badge')?.textContent).toBe('21');
    expect(page.querySelector('.topbar [aria-label^="Notifications"]')?.getAttribute('aria-label')).toBe('Notifications, 21 to see');
  });

  it('a tela inicial não mostra o cabeçalho nem o rodapé do site', async () => {
    const { page } = await render('/inicio');

    expect(page.querySelector('.site-header')).toBeNull();
    expect(page.querySelector('app-footer')).toBeNull();
    expect(page.querySelector('.topbar .icon-button')).not.toBeNull();
  });

  it('a listagem começa fechada; o modo Editar ordem mostra os botões de fixar', async () => {
    const { fixture, page } = await render('/inicio');
    expect(page.querySelectorAll('.dock .row')).toHaveLength(0);

    page.querySelector<HTMLButtonElement>('.dock .list-toggle')!.click();
    await fixture.whenStable();
    expect(page.querySelectorAll('.dock .row')).toHaveLength(6);
    expect(page.querySelectorAll('.dock .pin')).toHaveLength(0);

    page.querySelector<HTMLButtonElement>('.dock .edit-toggle')!.click();
    await fixture.whenStable();
    expect(page.querySelectorAll('.dock .pin')).toHaveLength(6);
  });

  it('o cabeçalho traz Spark, loja, perfil e sair junto das ações principais', async () => {
    const { page } = await render('/inicio');

    expect(page.querySelector('.topbar .spark')?.getAttribute('aria-label')).toBe('120 Spark');
    expect(page.querySelector('.topbar [aria-label="Store"]')).not.toBeNull();
    expect(page.querySelector('.topbar [aria-label="Profile"]')).not.toBeNull();
    expect(page.querySelector('.sheet .enter')?.textContent?.trim()).toBe('Enter group');
  });

  it('fixar um grupo em modo de edição o põe no topo da lista', async () => {
    const { fixture, page } = await render('/inicio');
    page.querySelector<HTMLButtonElement>('.dock .edit-toggle')!.click();
    await fixture.whenStable();

    page.querySelectorAll<HTMLButtonElement>('.dock .pin')[2].click();
    await fixture.whenStable();

    expect(page.querySelector('.dock .row .name-text')?.textContent).toBe('Cousins');
    expect(page.querySelectorAll('.dock .pin')[0].getAttribute('aria-pressed')).toBe('true');
    expect(page.querySelectorAll('.dock .pin')[1].getAttribute('aria-pressed')).toBe('false');
  });
});
