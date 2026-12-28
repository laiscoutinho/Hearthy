import { apiRequest } from '../../../core/api/api';

interface SignupInput {
  email: string;
  password: string;
  displayName: string;
  /** Obrigatório: o backend só cria a conta com o aceite dos termos. */
  acceptTerms: true;
}

/** Cadastro. E-mail já cadastrado responde 409 EMAIL_TAKEN, e a tela avisa que a conta já existe. */
export function signup(input: SignupInput): Promise<Response> {
  return apiRequest('POST', '/auth/signup', input);
}

/** Registra o aceite dos termos para a conta logada (ex.: entrou com Google). Responde 204. */
export function acceptTerms(): Promise<Response> {
  return apiRequest('POST', '/auth/terms');
}

/** Entrada. Em sucesso o backend grava os cookies de sessão e responde 204. */
export function login(email: string, password: string): Promise<Response> {
  return apiRequest('POST', '/auth/login', { email, password });
}

/** Confirma o e-mail com o código de 6 dígitos enviado por e-mail. Errado ou vencido: CODE_INVALID. */
export function verifyEmail(email: string, code: string): Promise<Response> {
  return apiRequest('POST', '/auth/verify-email', { email, code });
}

/** Pede um novo código. Responde 202 com ou sem conta, então a tela não revela quem existe. */
export function resendVerification(email: string): Promise<Response> {
  return apiRequest('POST', '/auth/resend-verification', { email });
}

/** Pede o código de troca de senha. Responde 202 com ou sem conta, então a tela não revela quem existe. */
export function requestPasswordReset(email: string): Promise<Response> {
  return apiRequest('POST', '/auth/forgot-password', { email });
}

/** Troca a senha com o código de 6 dígitos. Errado ou vencido: CODE_INVALID. Sucesso encerra as sessões (204). */
export function resetPassword(email: string, code: string, newPassword: string): Promise<Response> {
  return apiRequest('POST', '/auth/reset-password', { email, code, newPassword });
}

/** Encerra a sessão no backend. Ele apaga os cookies de sessão na resposta (204). */
export function logout(): Promise<Response> {
  return apiRequest('POST', '/auth/logout');
}
