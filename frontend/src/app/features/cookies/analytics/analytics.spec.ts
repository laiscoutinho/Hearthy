import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { provideI18n } from '../../../core/i18n/i18n.providers/i18n.providers';
import { Analytics, routePath, targetLabel } from './analytics';

describe('routePath', () => {
  it('mantém as rotas e tira query e fragmento', () => {
    expect(routePath('/')).toBe('/');
    expect(routePath('/inicio?aba=grupos#topo')).toBe('/inicio');
    expect(routePath('/grupos/convite/abc')).toBe('/grupos/convite/abc');
  });

  it('troca identificadores por :id', () => {
    expect(routePath('/convite/ana@example.com')).toBe('/convite/:id');
    expect(routePath('/grupos/3f9a1c2e8b7d6a5f4e3d2c1b')).toBe('/grupos/:id');
  });
});

describe('targetLabel', () => {
  it('prefere o data-track quando existe', () => {
    document.body.innerHTML = '<button data-track="menu.sair"><span>Sair</span></button>';
    const span = document.querySelector('span')!;
    expect(targetLabel(span)).toBe('menu.sair');
  });

  it('usa tag e classes do controle, sem ler o texto', () => {
    document.body.innerHTML = '<a class="nav-link active" href="/inicio">Ana Souza</a>';
    expect(targetLabel(document.querySelector('a')!)).toBe('a.nav-link.active');
  });

  it('usa a tag quando não há controle', () => {
    document.body.innerHTML = '<div class="card"><p>texto</p></div>';
    expect(targetLabel(document.querySelector('p')!)).toBe('p');
  });
});

describe('Analytics', () => {
  let analytics: Analytics;
  let fetchMock: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    fetchMock = vi.fn(async () => new Response(null, { status: 204 }));
    vi.stubGlobal('fetch', fetchMock);
    TestBed.configureTestingModule({ providers: [provideI18n(), provideRouter([])] });
    analytics = TestBed.inject(Analytics);
  });

  afterEach(() => {
    analytics.stop();
    vi.unstubAllGlobals();
    document.body.innerHTML = '';
    TestBed.resetTestingModule();
  });

  function sentEvents(): unknown[] {
    const calls = fetchMock.mock.calls as unknown as [string, RequestInit][];
    const post = calls.find(([url]) => url.endsWith('/analytics/events'));
    return post ? (JSON.parse(String(post[1].body)) as { events: unknown[] }).events : [];
  }

  it('não registra nada sem consentimento (antes de start)', async () => {
    document.body.innerHTML = '<button data-track="x">x</button>';
    document.querySelector('button')!.click();
    analytics.flush(false);
    await Promise.resolve();
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it('envia cliques e páginas em lote, sem texto digitado', async () => {
    analytics.start();
    document.body.innerHTML = '<button data-track="inicio.novo-grupo">Criar grupo</button>';
    document.querySelector('button')!.click();
    analytics.flush(false);

    await vi.waitFor(() => expect(sentEvents().length).toBeGreaterThan(0));
    const events = sentEvents() as Record<string, unknown>[];
    const click = events.find((event) => event['kind'] === 'click');
    expect(click).toMatchObject({ path: '/', target: 'inicio.novo-grupo' });
    expect(JSON.stringify(events)).not.toContain('Criar grupo');
  });

  it('para de registrar ao chamar stop', async () => {
    analytics.start();
    analytics.stop();
    document.body.innerHTML = '<button>x</button>';
    document.querySelector('button')!.click();
    analytics.flush(false);
    await Promise.resolve();
    expect(fetchMock).not.toHaveBeenCalled();
  });
});
