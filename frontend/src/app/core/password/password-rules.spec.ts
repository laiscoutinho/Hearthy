import { describe, expect, it } from 'vitest';

import { isStrongPassword, passwordRules, unmetPasswordRules } from './password-rules';

describe('regras de senha', () => {
  it('aceita senha com 6 caracteres, letra, número e especial', () => {
    expect(isStrongPassword('a1!b2c')).toBe(true);
    expect(isStrongPassword('senha-bem-longa-1')).toBe(true);
  });

  it('exige no mínimo 6 caracteres', () => {
    expect(unmetPasswordRules('a1!b2')).toEqual(['length']);
  });

  it('informa cada regra que falta, na ordem da tela', () => {
    expect(unmetPasswordRules('abcdef')).toEqual(['digit', 'special', 'sequence']);
    expect(unmetPasswordRules('12345!')).toEqual(['letter', 'sequence']);
    expect(unmetPasswordRules('ab 9x7')).toEqual(['special']);
  });

  it('recusa sequências crescentes e decrescentes de números e de letras', () => {
    expect(passwordRules('a1!123').sequence).toBe(false);
    expect(passwordRules('x!321z').sequence).toBe(false);
    expect(passwordRules('ab!ABC').sequence).toBe(false);
    expect(passwordRules('cba1!x').sequence).toBe(false);
  });

  it('deixa passar combinações sem sequência', () => {
    expect(passwordRules('a1!b2c').sequence).toBe(true);
    expect(passwordRules('ab!1-9').sequence).toBe(true);
    expect(passwordRules('9a!bc').sequence).toBe(true);
  });

  it('marca a senha vazia com todas as regras faltando', () => {
    expect(unmetPasswordRules('')).toEqual(['length', 'letter', 'digit', 'special']);
  });
});
