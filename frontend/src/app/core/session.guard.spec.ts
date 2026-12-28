import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { requireGuest, requireSession } from './session.guard';

function run() {
  return TestBed.runInInjectionContext(() =>
    requireSession({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot),
  );
}

describe('requireSession', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('libera a rota quando /me responde 200', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('{}', { status: 200 })));
    expect(await run()).toBe(true);
  });

  it('manda para /entrar quando /me responde 401', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        new Response('{"code":"UNAUTHENTICATED"}', {
          status: 401,
          headers: { 'Content-Type': 'application/problem+json' },
        }),
      ),
    );
    const result = await run();
    expect(result).not.toBe(true);
    expect(TestBed.inject(Router).serializeUrl(result as UrlTree)).toBe('/entrar');
  });

  it('deixa a página abrir em erro de servidor, sem redirecionar', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(null, { status: 500 })));
    expect(await run()).toBe(true);
  });
});

function runWith<T>(guard: (route: ActivatedRouteSnapshot, state: RouterStateSnapshot) => T) {
  return TestBed.runInInjectionContext(() => guard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot));
}

describe('requireGuest', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('manda quem já tem sessão para /inicio', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('{}', { status: 200 })));
    const result = await runWith(requireGuest);
    expect(TestBed.inject(Router).serializeUrl(result as UrlTree)).toBe('/inicio');
  });

  it('libera entrar e cadastro sem sessão (401)', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('{}', { status: 401 })));
    expect(await runWith(requireGuest)).toBe(true);
  });
});
