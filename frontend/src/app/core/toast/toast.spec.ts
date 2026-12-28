import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import { TOAST_MS, Toasts } from './toast';

describe('Toasts', () => {
  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({});
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it('mostra o aviso de erro por padrão, com o tempo padrão', () => {
    const toasts = TestBed.inject(Toasts);
    toasts.show('Algo deu errado');

    expect(toasts.items()).toEqual([expect.objectContaining({ message: 'Algo deu errado', tone: 'error', ms: TOAST_MS })]);
  });

  it('some sozinho depois do tempo', () => {
    const toasts = TestBed.inject(Toasts);
    toasts.show('Sumindo');

    vi.advanceTimersByTime(TOAST_MS - 1);
    expect(toasts.items()).toHaveLength(1);

    vi.advanceTimersByTime(1);
    expect(toasts.items()).toHaveLength(0);
  });

  it('fechar com o X tira só o aviso escolhido', () => {
    const toasts = TestBed.inject(Toasts);
    const first = toasts.show('primeiro');
    toasts.show('segundo');

    toasts.dismiss(first);

    expect(toasts.items().map((toast) => toast.message)).toEqual(['segundo']);
  });

  it('empilha no máximo três avisos; o mais antigo sai primeiro', () => {
    const toasts = TestBed.inject(Toasts);
    ['a', 'b', 'c', 'd'].forEach((message) => toasts.show(message));

    expect(toasts.items().map((toast) => toast.message)).toEqual(['b', 'c', 'd']);
  });
});
