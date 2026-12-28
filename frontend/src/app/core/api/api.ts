import { appConfig } from '../config/app-config';

/**
 * Cliente HTTP do backend. A sessão vai em cookies HttpOnly, então o JavaScript nunca lê o token.
 * Requisições que alteram dados levam o cookie `hearthy_csrf` de volta no cabeçalho `X-CSRF-Token`.
 */

/** Hosts de desenvolvimento local. O backend local responde na mesma máquina, na porta de FRONT_API_LOCAL_PORT. */
const LOCAL_HOSTS = ['localhost', '127.0.0.1'];

/**
 * Endereço do backend. Em `localhost` ou `127.0.0.1` usa o backend local, no mesmo host da página
 * (assim a origem continua a mesma para CORS e cookies); em qualquer outro host usa a API publicada.
 */
const API_BASE =
  typeof window !== 'undefined' && LOCAL_HOSTS.includes(window.location.hostname)
    ? `http://${window.location.hostname}:${appConfig.apiLocalPort}/v1`
    : appConfig.apiProdUrl;

/** Endereço absoluto de um caminho da API (para `<img src>` e links). */
export function apiUrl(path: string): string {
  return `${API_BASE}${path}`;
}

const CSRF_COOKIE = 'hearthy_csrf';
const CSRF_HEADER = 'X-CSRF-Token';
const UNSAFE_METHODS = new Set(['POST', 'PUT', 'PATCH', 'DELETE']);

/** Erro vindo do backend (Problem Details) ou de rede. `code` é fixo e serve para escolher a mensagem. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
  ) {
    super(code);
  }
}

/** Lê um cookie que não é HttpOnly (hoje só o CSRF). Devolve `null` se não existir. */
export function readCookie(name: string): string | null {
  const prefix = `${name}=`;
  for (const part of document.cookie.split(';')) {
    const trimmed = part.trim();
    if (trimmed.startsWith(prefix)) {
      return decodeURIComponent(trimmed.slice(prefix.length));
    }
  }
  return null;
}

async function ensureCsrfCookie(): Promise<string> {
  let token = readCookie(CSRF_COOKIE);
  if (!token) {
    // Qualquer GET faz o backend emitir o cookie CSRF.
    await fetch(`${API_BASE}/health`, { credentials: 'include' });
    token = readCookie(CSRF_COOKIE);
  }
  return token ?? '';
}

/**
 * Envia uma requisição com cookies: JSON por padrão, ou `FormData` (upload) quando o corpo é um `FormData`.
 * Lança `ApiError` em qualquer resposta de erro.
 * A resposta de sucesso é devolvida sem ler o corpo, porque as rotas de autenticação respondem 202 ou 204.
 */
export async function apiRequest(
  method: string,
  path: string,
  body?: unknown,
  options: { keepalive?: boolean } = {},
): Promise<Response> {
  const headers: Record<string, string> = {};
  // Com FormData o navegador põe o Content-Type (com o boundary do multipart).
  const isForm = body instanceof FormData;
  if (body !== undefined && !isForm) {
    headers['Content-Type'] = 'application/json';
  }
  if (UNSAFE_METHODS.has(method)) {
    headers[CSRF_HEADER] = await ensureCsrfCookie();
  }

  let response: Response;
  try {
    response = await fetch(`${API_BASE}${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : isForm ? body : JSON.stringify(body),
      credentials: 'include',
      // keepalive deixa a requisição terminar mesmo quando a aba está sendo fechada.
      keepalive: options.keepalive ?? false,
    });
  } catch {
    throw new ApiError(0, 'NETWORK');
  }

  if (!response.ok) {
    const problem: unknown = await response.json().catch(() => null);
    const code = problem && typeof problem === 'object' && 'code' in problem ? String(problem.code) : 'UNKNOWN';
    throw new ApiError(response.status, code);
  }
  return response;
}
