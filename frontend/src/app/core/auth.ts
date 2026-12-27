import { apiRequest } from './api';

export interface SignupInput {
  email: string;
  password: string;
  displayName: string;
}

/** Cadastro. O backend responde 202 sempre, então a tela não revela se o e-mail já existe. */
export function signup(input: SignupInput): Promise<Response> {
  return apiRequest('POST', '/auth/signup', input);
}

/** Entrada. Em sucesso o backend grava os cookies de sessão e responde 204. */
export function login(email: string, password: string): Promise<Response> {
  return apiRequest('POST', '/auth/login', { email, password });
}

/** Confirma o e-mail com o token do link. Cada token vale uma vez. */
export function verifyEmail(token: string): Promise<Response> {
  return apiRequest('POST', '/auth/verify-email', { token });
}

/** Encerra a sessão no backend. Ele apaga os cookies de sessão na resposta (204). */
export function logout(): Promise<Response> {
  return apiRequest('POST', '/auth/logout');
}
