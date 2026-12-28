import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { Toasts } from '../../../core/toast/toast';
import { ShellStatus } from '../../../core/shell-status/shell-status';
import { provideI18n } from '../../../core/i18n/i18n.providers/i18n.providers';
import { Home } from './home';

function group(id: string, name: string, extra: Record<string, unknown> = {}) {
  return {
    id,
    name,
    description: null,
    imageUrl: null,
    kind: 'COUPLE',
    createdAt: '2026-01-10T12:00:00Z',
    myRole: 'ADMIN',
    memberCount: 2,
    unreadCount: 0,
    lastInteractionAt: null,
    ...extra,
  };
}

/** Seis grupos com avisos 3, 0, 12, 1, 5 e 0 (total 21), na ordem da resposta. */
const SIX_GROUPS = [
  group('g0', 'Us two', { unreadCount: 3 }),
  group('g1', 'Work', { kind: 'FRIENDS', unreadCount: 0 }),
  group('g2', 'Cousins', { kind: 'FRIENDS', memberCount: 9, unreadCount: 12 }),
  group('g3', 'Roommates', { kind: 'FRIENDS', unreadCount: 1 }),
  group('g4', 'Trip', { kind: 'FRIENDS', unreadCount: 5 }),
  group('g5', 'Book club', { kind: 'FRIENDS', unreadCount: 0 }),
];

describe('Home', () => {
  let fixture: ComponentFixture<Home>;
  let page: HTMLElement;
  let fetchMock: ReturnType<typeof vi.fn>;

  function json(body: unknown, status = 200): Response {
    return new Response(JSON.stringify(body), {
      status,
      headers: { 'Content-Type': 'application/json' },
    });
  }

  /** Espera as leituras de corpo das respostas e atualiza a tela. */
  async function settle(): Promise<void> {
    for (let i = 0; i < 20; i++) {
      await new Promise((resolve) => setTimeout(resolve, 0));
    }
    fixture.detectChanges();
  }

  /** Cria a tela com as respostas dadas para `GET /v1/groups`, uma por chamada. */
  async function render(...responses: Response[]): Promise<void> {
    fetchMock = vi.fn();
    responses.forEach((response) => fetchMock.mockResolvedValueOnce(response));
    vi.stubGlobal('fetch', fetchMock);
    fixture = TestBed.createComponent(Home);
    fixture.detectChanges();
    await settle();
    page = fixture.nativeElement;
  }

  const text = () => page.textContent ?? '';
  const button = (label: string) =>
    [...page.querySelectorAll<HTMLButtonElement>('button')].find(
      (el) => el.textContent?.trim() === label || el.getAttribute('aria-label') === label,
    )!;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideI18n(), provideRouter([])] });
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('mostra os grupos da API, sem exemplos no código', async () => {
    await render(
      json({
        data: [group('g1', 'Nós dois'), group('g2', 'Viagem', { kind: 'FRIENDS', memberCount: 5 })],
        nextCursor: null,
      }),
    );

    expect(text()).toContain('Nós dois');
    expect(text()).toContain('Couple');
    expect(page.querySelector('.state')).toBeNull();
    expect(fetchMock.mock.calls[0][0]).toContain('/v1/groups?limit=50');
  });

  it('segue o cursor até a última página', async () => {
    await render(
      json({ data: [group('g1', 'Primeiro')], nextCursor: 'c2' }),
      json({ data: [group('g2', 'Segundo')], nextCursor: null }),
    );

    // O anel guarda o nome de cada grupo no aria-label.
    const labels = [...page.querySelectorAll('.ring-item')].map((el) =>
      el.getAttribute('aria-label'),
    );
    expect(labels).toEqual(['Primeiro', 'Segundo']);
    expect(fetchMock.mock.calls[1][0]).toContain('cursor=c2');
  });

  it('sem grupos mostra o estado vazio, sem anel nem ficha', async () => {
    await render(json({ data: [], nextCursor: null }));

    expect(page.querySelector('.state')?.textContent).toContain('Your little corner is still empty');
    expect(page.querySelector('.sheet')).toBeNull();
    expect(page.querySelector('.controls')).toBeNull();
  });

  it('erro da API mostra a mensagem e tentar de novo recarrega', async () => {
    await render(
      json({ code: 'UNKNOWN' }, 500),
      json({ data: [group('g1', 'Nós dois')], nextCursor: null }),
    );

    expect(page.querySelector('[role="alert"]')?.textContent).toContain(
      'We could not load your groups.',
    );

    button('Try again').click();
    await settle();

    expect(fetchMock.mock.calls[1][0]).toContain('/v1/groups');
    expect(text()).toContain('Nós dois');
  });

  it('sessão expirada oferece entrar de novo', async () => {
    await render(json({ code: 'UNAUTHENTICATED' }, 401));

    expect(page.querySelector('[role="alert"]')?.textContent).toContain(
      'Your session has expired.',
    );
    expect(page.querySelector<HTMLAnchorElement>('a[href="/entrar"]')).not.toBeNull();
  });

  it('sem grupos o dock de ações não aparece', async () => {
    await render(json({ data: [], nextCursor: null }));

    expect(page.querySelector('.dock')).toBeNull();
  });

  it('mostra o grupo escolhido e só os vizinhos próximos no anel (sem dar a volta)', async () => {
    await render(json({ data: SIX_GROUPS, nextCursor: null }));

    expect(page.querySelector('h1')?.textContent).toContain('Your groups');
    expect(page.querySelectorAll('.ring-item')).toHaveLength(6);
    // Primeiro grupo: nada à esquerda, então só ele e os dois da direita aparecem.
    expect(page.querySelectorAll('.ring-item:not(.is-hidden)')).toHaveLength(3);
    expect(page.querySelector('.ring-item.is-selected')?.getAttribute('aria-label')).toBe('Us two');
  });

  it('a ficha do grupo escolhido mostra o nome, a data de criação e os avisos', async () => {
    await render(json({ data: SIX_GROUPS, nextCursor: null }));

    expect(page.querySelector('.sheet .group-name')?.textContent).toBe('Us two');
    expect(page.querySelector('.sheet .created')?.textContent).toContain('Created');
    expect(page.querySelector('.sheet .facts')?.textContent).toContain('3');
    // Sem pessoas na API ainda: a seção "Quem está aqui" não aparece.
    expect(page.querySelector('.sheet .people')).toBeNull();
  });

  it('o total de avisos de todos os grupos vai para o cabeçalho do layout', async () => {
    await render(json({ data: SIX_GROUPS, nextCursor: null }));

    expect(TestBed.inject(ShellStatus).unreadCount()).toBe(21);
  });

  it('a listagem começa fechada e, aberta, cada grupo tem alça de arrastar, sem pino nem setas', async () => {
    await render(json({ data: SIX_GROUPS, nextCursor: null }));
    expect(page.querySelectorAll('.dock .row')).toHaveLength(0);

    page.querySelector<HTMLButtonElement>('.dock .list-toggle')!.click();
    fixture.detectChanges();
    expect(page.querySelectorAll('.dock .row')).toHaveLength(6);
    expect(page.querySelectorAll('.dock .grip')).toHaveLength(6);
    expect(page.querySelector('.dock .pin')).toBeNull();
    expect(page.querySelector('.dock .edit-toggle')).toBeNull();
    expect(page.querySelectorAll('.dock .row .mini')).toHaveLength(0);
  });

  it('a seta para baixo na alça move o grupo uma posição para baixo', async () => {
    await render(json({ data: SIX_GROUPS, nextCursor: null }));
    page.querySelector<HTMLButtonElement>('.dock .list-toggle')!.click();
    fixture.detectChanges();

    const grip = page.querySelectorAll<HTMLButtonElement>('.dock .grip')[0];
    grip.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowDown', bubbles: true }));
    fixture.detectChanges();

    const names = Array.from(page.querySelectorAll('.dock .row .name-text')).map((el) => el.textContent);
    expect(names.slice(0, 2)).toEqual(['Work', 'Us two']);
  });

  it('a nova ordem vai para a conta ao usar a seta', async () => {
    await render(json({ data: SIX_GROUPS, nextCursor: null }));
    page.querySelector<HTMLButtonElement>('.dock .list-toggle')!.click();
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 204 }));
    fixture.detectChanges();

    page.querySelectorAll<HTMLButtonElement>('.dock .grip')[0].dispatchEvent(
      new KeyboardEvent('keydown', { key: 'ArrowDown', bubbles: true }),
    );
    await settle();

    const call = fetchMock.mock.calls.find((item) => String(item[0]).includes('/groups/order'))!;
    expect(call[1].method).toBe('PUT');
    const ids = SIX_GROUPS.map((group) => group.id);
    expect(JSON.parse(call[1].body)).toEqual({ groupIds: [ids[1], ids[0], ...ids.slice(2)] });
  });

  it('se a ordem não for salva, a lista volta à ordem anterior', async () => {
    await render(json({ data: SIX_GROUPS, nextCursor: null }));
    page.querySelector<HTMLButtonElement>('.dock .list-toggle')!.click();
    fetchMock.mockResolvedValueOnce(json({ code: 'UNKNOWN', message: 'x' }, 500));
    fixture.detectChanges();

    page.querySelectorAll<HTMLButtonElement>('.dock .grip')[0].dispatchEvent(
      new KeyboardEvent('keydown', { key: 'ArrowDown', bubbles: true }),
    );
    await settle();

    const names = Array.from(page.querySelectorAll('.dock .row .name-text')).map((el) => el.textContent);
    expect(names.slice(0, 2)).toEqual([SIX_GROUPS[0].name, SIX_GROUPS[1].name]);
  });

  it('a tela inicial não tem cabeçalho próprio nem o rodapé do site: quem traz isso é o layout privado', async () => {
    await render(json({ data: SIX_GROUPS, nextCursor: null }));

    expect(page.querySelector('.site-header')).toBeNull();
    expect(page.querySelector('app-footer')).toBeNull();
    expect(page.querySelector('app-private-header')).toBeNull();
  });

  it('o dock tem Todos os grupos e Cartas, com os marcadores do passo a passo', async () => {
    await render(json({ data: SIX_GROUPS, nextCursor: null }));

    expect(page.querySelector('.dock [data-tour="list"]')).not.toBeNull();
    expect(page.querySelector('.dock [data-tour="edit"]')).toBeNull();
    expect(page.querySelector('.dock [data-tour="letters"]')).not.toBeNull();
    expect(page.querySelector('[data-tour="stage"]')).not.toBeNull();
  });

  it('onboarding ainda não concluído abre o passo a passo sobre a tela', async () => {
    await render(
      json({ data: SIX_GROUPS, nextCursor: null }),
      json({ completed: false, purpose: null }),
    );

    expect(page.querySelector('[role="dialog"]')?.textContent).toContain('Welcome to Hearthy');
  });

  it('pular o passo a passo fecha o balão e marca o onboarding como concluído', async () => {
    document.cookie = 'hearthy_csrf=t; path=/';
    await render(
      json({ data: SIX_GROUPS, nextCursor: null }),
      json({ completed: false, purpose: null }),
      json({ onboarding: { completed: true, purpose: null }, group: null }),
    );

    button('Skip').click();
    await settle();

    expect(page.querySelector('[role="dialog"]')).toBeNull();
    const complete = fetchMock.mock.calls.find((call) => String(call[0]).includes('/me/onboarding/complete'));
    expect(complete?.[1]?.body).toContain('"createFirstGroup":false');
  });

  it('onboarding já concluído não abre o passo a passo', async () => {
    await render(
      json({ data: SIX_GROUPS, nextCursor: null }),
      json({ completed: true, purpose: 'COUPLE' }),
    );

    expect(page.querySelector('[role="dialog"]')).toBeNull();
  });
  it('copiar link de convite cria o convite do grupo escolhido e copia a URL', async () => {
    await render(json({ data: SIX_GROUPS, nextCursor: null }));
    const writeText = vi.fn().mockResolvedValue(undefined);
    Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true });
    fetchMock.mockResolvedValueOnce(
      json({ id: 'i1', token: 't', url: 'https://hearthy.test/convite/t', expiresAt: null }, 201),
    );

    button('Copy invite link').click();
    await settle();

    const call = fetchMock.mock.calls.at(-1)!;
    expect(String(call[0])).toContain('/v1/groups/');
    expect(String(call[0])).toContain('/invites');
    expect((call[1] as RequestInit).method).toBe('POST');
    expect(writeText).toHaveBeenCalledWith('https://hearthy.test/convite/t');
  });

  it('grupo fechado não tem link: a API recusa e a mensagem aparece, sem copiar nada', async () => {
    await render(json({ data: SIX_GROUPS, nextCursor: null }));
    const writeText = vi.fn();
    Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true });
    const show = vi.spyOn(TestBed.inject(Toasts), 'show');
    fetchMock.mockResolvedValueOnce(json({ code: 'GROUP_NOT_PUBLIC', message: 'x' }, 409));

    button('Copy invite link').click();
    await settle();

    expect(writeText).not.toHaveBeenCalled();
    expect(show).toHaveBeenCalledWith('Only public groups have invite links. For closed groups, invite by email.');
  });

  it('a câmera gira até o grupo escolhido; voltar ao primeiro devolve o mesmo ângulo', async () => {
    await render(json({ data: SIX_GROUPS, nextCursor: null }));
    const panorama = () => page.querySelector<HTMLElement>('.panorama')!;
    const first = panorama().style.getPropertyValue('--cam');

    button('Next group').click();
    fixture.detectChanges();
    const second = panorama().style.getPropertyValue('--cam');
    expect(second).not.toBe(first);

    button('Previous group').click();
    fixture.detectChanges();
    expect(panorama().style.getPropertyValue('--cam')).toBe(first);
  });

  it('o anel não dá a volta: no primeiro grupo, voltar não muda a câmera', async () => {
    await render(json({ data: SIX_GROUPS, nextCursor: null }));
    const panorama = () => page.querySelector<HTMLElement>('.panorama')!;
    const first = panorama().style.getPropertyValue('--cam');

    button('Previous group').click();
    fixture.detectChanges();
    expect(panorama().style.getPropertyValue('--cam')).toBe(first);
  });
});
