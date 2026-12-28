import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { provideI18n } from '../../../core/i18n/i18n.providers/i18n.providers';
import { Invite } from './invite';

const TOKEN = 'a'.repeat(40);

const preview = {
  groupName: 'Nós dois',
  memberCount: 2,
  kind: 'COUPLE',
  expiresAt: '2027-01-03T12:00:00Z',
};

describe('Invite', () => {
  let fixture: ComponentFixture<Invite>;
  let page: HTMLElement;
  let fetchMock: ReturnType<typeof vi.fn>;

  function json(body: unknown, status = 200): Response {
    return new Response(JSON.stringify(body), {
      status,
      headers: { 'Content-Type': 'application/json' },
    });
  }

  /** Respostas por "MÉTODO caminho". Cada chamada recebe uma Response nova. */
  function respond(routes: Record<string, () => Promise<Response> | Response>): void {
    fetchMock = vi.fn().mockImplementation((url: string, init?: RequestInit) => {
      const key = `${init?.method ?? 'GET'} ${new URL(url).pathname}`;
      const handler = routes[key];
      if (!handler) throw new Error(`sem resposta para ${key}`);
      return Promise.resolve(handler());
    });
    vi.stubGlobal('fetch', fetchMock);
  }

  async function render(): Promise<void> {
    TestBed.configureTestingModule({
      providers: [
        provideI18n(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap({ token: TOKEN }) } },
        },
      ],
    });
    fixture = TestBed.createComponent(Invite);
    fixture.detectChanges();
    await settle();
    page = fixture.nativeElement;
  }

  /** Espera as leituras de corpo das respostas e atualiza a tela. */
  async function settle(): Promise<void> {
    for (let i = 0; i < 20; i++) {
      await new Promise((resolve) => setTimeout(resolve, 0));
    }
    fixture.detectChanges();
  }

  const text = () => page.textContent ?? '';
  const requestButton = () => page.querySelector<HTMLButtonElement>('button.submit');
  const alertText = () => page.querySelector('[role="alert"]')?.textContent ?? '';

  beforeEach(() => {
    localStorage.clear();
    document.cookie = 'hearthy_csrf=token-123; path=/';
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    document.cookie = 'hearthy_csrf=; Max-Age=0; path=/';
  });

  it('mostra o grupo do convite antes de pedir para entrar', async () => {
    respond({ [`GET /v1/invites/${TOKEN}`]: () => json(preview) });
    await render();

    expect(text()).toContain('Nós dois');
    expect(text()).toContain('2 members');
    expect(requestButton()?.textContent?.trim()).toBe('Join group');
    expect(fetchMock.mock.calls[0][0]).toContain(`/v1/invites/${TOKEN}`);
  });

  it('entra no grupo com o token CSRF e mostra a confirmação', async () => {
    respond({
      [`GET /v1/invites/${TOKEN}`]: () => json(preview),
      [`POST /v1/invites/${TOKEN}/join`]: () => json({ id: 'g1', name: 'Nós dois' }),
    });
    await render();

    requestButton()!.click();
    await settle();

    const post = fetchMock.mock.calls[1][1] as RequestInit;
    expect(post.method).toBe('POST');
    expect((post.headers as Record<string, string>)['X-CSRF-Token']).toBe('token-123');
    expect(text()).toContain('You joined Nós dois.');
    expect(page.querySelector<HTMLAnchorElement>('a[href="/inicio"]')).not.toBeNull();
    expect(requestButton()).toBeNull();
  });

  it('desabilita o botão enquanto o pedido é enviado', async () => {
    let finish!: (response: Response) => void;
    respond({
      [`GET /v1/invites/${TOKEN}`]: () => json(preview),
      [`POST /v1/invites/${TOKEN}/join`]: () =>
        new Promise<Response>((resolve) => (finish = resolve)),
    });
    await render();

    requestButton()!.click();
    await settle();

    expect(requestButton()!.disabled).toBe(true);
    expect(requestButton()!.textContent?.trim()).toBe('Joining…');

    // Um segundo clique durante o envio não manda outro pedido.
    requestButton()!.click();
    await settle();
    expect(
      fetchMock.mock.calls.filter(
        ([, init]) => (init as RequestInit | undefined)?.method === 'POST',
      ),
    ).toHaveLength(1);

    finish(json({ id: 'g1', name: 'Nós dois' }));
    await settle();
  });

  it('quem já participa do grupo vê o aviso e só pode voltar ao início', async () => {
    respond({
      [`GET /v1/invites/${TOKEN}`]: () => json(preview),
      [`POST /v1/invites/${TOKEN}/join`]: () => problem(409, 'ALREADY_MEMBER'),
    });
    await render();

    requestButton()!.click();
    await settle();

    expect(alertText()).toContain('You are already in this group.');
    expect(requestButton()).toBeNull();
    expect(page.querySelector<HTMLAnchorElement>('a[href="/inicio"]')).not.toBeNull();
  });

  it('convite inexistente mostra a mensagem própria', async () => {
    respond({ [`GET /v1/invites/${TOKEN}`]: () => problem(404, 'INVITE_NOT_FOUND') });
    await render();

    expect(alertText()).toContain('This invite does not exist.');
    expect(requestButton()).toBeNull();
  });

  it('convite expirado mostra a mensagem própria', async () => {
    respond({ [`GET /v1/invites/${TOKEN}`]: () => problem(410, 'INVITE_EXPIRED') });
    await render();

    expect(alertText()).toContain('This invite has expired.');
  });

  it('sem sessão oferece entrar, sem perder o convite da tela', async () => {
    respond({ [`GET /v1/invites/${TOKEN}`]: () => problem(401, 'UNAUTHENTICATED') });
    await render();

    expect(text()).toContain('Sign in to your account to see this invite.');
    expect(page.querySelector<HTMLAnchorElement>('a[href="/entrar"]')).not.toBeNull();
  });

  function problem(status: number, code: string): Response {
    return json({ code }, status);
  }

  it('convite de outro e-mail explica que é preciso entrar com o endereço convidado', async () => {
    respond({
      [`GET /v1/invites/${TOKEN}`]: () => json(preview),
      [`POST /v1/invites/${TOKEN}/join`]: () => problem(403, 'INVITE_OTHER_EMAIL'),
    });
    await render();

    requestButton()!.click();
    await settle();

    expect(alertText()).toContain('sent to another e-mail');
    expect(requestButton()).toBeNull();
  });

  it('grupo cheio mostra o aviso próprio', async () => {
    respond({
      [`GET /v1/invites/${TOKEN}`]: () => json(preview),
      [`POST /v1/invites/${TOKEN}/join`]: () => problem(409, 'GROUP_FULL'),
    });
    await render();

    requestButton()!.click();
    await settle();

    expect(alertText()).toContain('already full');
  });
});
