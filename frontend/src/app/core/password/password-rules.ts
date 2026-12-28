/**
 * Regras de senha para cadastro e troca de senha. Espelha o backend (PasswordPolicy.java):
 * mudar um, muda o outro. O login não usa estas regras: contas antigas continuam entrando.
 */
export const PASSWORD_MIN_LENGTH = 6;
export const PASSWORD_MAX_LENGTH = 64;

export type PasswordRule = 'length' | 'letter' | 'digit' | 'special' | 'sequence';

/** Ordem em que as regras aparecem na tela. */
export const PASSWORD_RULES: readonly PasswordRule[] = ['length', 'letter', 'digit', 'special', 'sequence'];

const LETTER = /^\p{L}$/u;
const DIGIT = /^\p{Nd}$/u;
const SPECIAL = /^[^\p{L}\p{Nd}\s]$/u;

/** Três caracteres seguidos, em ordem crescente ou decrescente, todos números ou todos letras. */
function hasSequence(password: string): boolean {
  const chars = [...password.toLowerCase()];
  for (let i = 0; i + 2 < chars.length; i++) {
    const [a, b, c] = [chars[i], chars[i + 1], chars[i + 2]];
    const allDigits = DIGIT.test(a) && DIGIT.test(b) && DIGIT.test(c);
    const allLetters = LETTER.test(a) && LETTER.test(b) && LETTER.test(c);
    if (!allDigits && !allLetters) {
      continue;
    }
    const first = b.codePointAt(0)! - a.codePointAt(0)!;
    const second = c.codePointAt(0)! - b.codePointAt(0)!;
    if ((first === 1 && second === 1) || (first === -1 && second === -1)) {
      return true;
    }
  }
  return false;
}

/** Quais regras a senha ainda não cumpre, na ordem da tela. Lista vazia quando a senha é aceita. */
export function unmetPasswordRules(password: string): PasswordRule[] {
  const met = passwordRules(password);
  return PASSWORD_RULES.filter((rule) => !met[rule]);
}

/** Cada regra e se a senha já a cumpre. */
export function passwordRules(password: string): Record<PasswordRule, boolean> {
  const chars = [...password];
  return {
    length: chars.length >= PASSWORD_MIN_LENGTH && chars.length <= PASSWORD_MAX_LENGTH,
    letter: chars.some((ch) => LETTER.test(ch)),
    digit: chars.some((ch) => DIGIT.test(ch)),
    special: chars.some((ch) => SPECIAL.test(ch)),
    sequence: !hasSequence(password),
  };
}

export function isStrongPassword(password: string): boolean {
  return unmetPasswordRules(password).length === 0;
}
