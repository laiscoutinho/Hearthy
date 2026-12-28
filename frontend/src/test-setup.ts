import { afterEach, beforeEach } from 'vitest';

/**
 * Os testes escrevem em inglês por padrão. O idioma padrão do site é português,
 * então cada teste começa com o cookie de idioma fixado em inglês e sem tema salvo.
 */
beforeEach(() => {
  document.cookie = 'hearthy_lang=en; Path=/; SameSite=Lax';
  document.cookie = 'hearthy_theme=; Path=/; Max-Age=0';
});

afterEach(() => {
  document.cookie = 'hearthy_lang=; Path=/; Max-Age=0';
  document.cookie = 'hearthy_theme=; Path=/; Max-Age=0';
});
