import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { ApiError, apiRequest, readCookie } from './api';

function jsonResponse(status: number, body: unknown): Response {
  return new Response(body === undefined ? null : JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/problem+json' },
  });
}

describe('apiRequest', () => {
  let fetchMock: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    document.cookie = 'hearthy_csrf=; Max-Age=0; path=/';
    fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    document.cookie = 'hearthy_csrf=; Max-Age=0; path=/';
  });

  it('envia o cookie CSRF no cabeçalho em requisições que alteram dados', async () => {
    document.cookie = 'hearthy_csrf=token-123; path=/';
    fetchMock.mockResolvedValue(new Response(null, { status: 202 }));

    await apiRequest('POST', '/auth/signup', { email: 'a@b.com' });

    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toBe('http://localhost:8080/v1/auth/signup');
    expect(init.credentials).toBe('include');
    expect(init.headers['X-CSRF-Token']).toBe('token-123');
    expect(init.headers['Content-Type']).toBe('application/json');
    expect(init.body).toBe('{"email":"a@b.com"}');
  });

  it('busca um GET antes do primeiro envio quando ainda não há cookie CSRF', async () => {
    fetchMock.mockImplementation(async (url: string) => {
      if (url.endsWith('/health')) {
        document.cookie = 'hearthy_csrf=novo; path=/';
        return jsonResponse(200, { status: 'UP' });
      }
      return new Response(null, { status: 204 });
    });

    await apiRequest('POST', '/auth/login', { email: 'a@b.com', password: 'x' });

    expect(fetchMock.mock.calls[0][0]).toBe('http://localhost:8080/v1/health');
    expect(fetchMock.mock.calls[1][1].headers['X-CSRF-Token']).toBe('novo');
  });

  it('não envia CSRF em GET', async () => {
    fetchMock.mockResolvedValue(jsonResponse(200, { status: 'UP' }));
    await apiRequest('GET', '/health');
    expect(fetchMock.mock.calls[0][1].headers['X-CSRF-Token']).toBeUndefined();
  });

  it('transforma o código do Problem Details em ApiError', async () => {
    fetchMock.mockResolvedValue(jsonResponse(423, { code: 'ACCOUNT_LOCKED', status: 423 }));

    const error = await apiRequest('POST', '/auth/login', {}).catch((e: unknown) => e);

    expect(error).toBeInstanceOf(ApiError);
    expect((error as ApiError).status).toBe(423);
    expect((error as ApiError).code).toBe('ACCOUNT_LOCKED');
  });

  it('usa UNKNOWN quando o erro não traz corpo JSON', async () => {
    fetchMock.mockResolvedValue(new Response('<html>502</html>', { status: 502 }));

    const error = await apiRequest('GET', '/health').catch((e: unknown) => e);

    expect((error as ApiError).code).toBe('UNKNOWN');
  });

  it('transforma falha de rede em NETWORK', async () => {
    fetchMock.mockRejectedValue(new TypeError('Failed to fetch'));

    const error = await apiRequest('GET', '/health').catch((e: unknown) => e);

    expect((error as ApiError).code).toBe('NETWORK');
    expect((error as ApiError).status).toBe(0);
  });
});

describe('readCookie', () => {
  afterEach(() => {
    document.cookie = 'hearthy_csrf=; Max-Age=0; path=/';
  });

  it('lê o valor certo mesmo com outros cookies antes', () => {
    document.cookie = 'outro=1; path=/';
    document.cookie = 'hearthy_csrf=abc; path=/';
    expect(readCookie('hearthy_csrf')).toBe('abc');
    expect(readCookie('ausente')).toBeNull();
  });
});
