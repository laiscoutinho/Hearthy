import { Injectable, signal } from '@angular/core';

export type ToastTone = 'error' | 'info';

export interface Toast {
  id: number;
  message: string;
  tone: ToastTone;
  /** Tempo até sumir, em ms. A barrinha no aviso mostra esse tempo passando. */
  ms: number;
}

/** Tempo padrão: longo o bastante para ler, curto o bastante para não atrapalhar. */
export const TOAST_MS = 6000;
/** Quantos avisos ficam empilhados ao mesmo tempo; o mais antigo sai primeiro. */
const MAX_VISIBLE = 3;

/**
 * Avisos no canto superior direito. Somem sozinhos depois de `ms`, ou quando a pessoa
 * fecha com o X. Não guarda nada no navegador: vive só na memória desta tela.
 */
@Injectable({ providedIn: 'root' })
export class Toasts {
  readonly items = signal<readonly Toast[]>([]);
  private nextId = 1;

  show(message: string, tone: ToastTone = 'error', ms = TOAST_MS): number {
    const id = this.nextId++;
    this.items.update((list) => [...list, { id, message, tone, ms }].slice(-MAX_VISIBLE));
    setTimeout(() => this.dismiss(id), ms);
    return id;
  }

  dismiss(id: number): void {
    this.items.update((list) => list.filter((toast) => toast.id !== id));
  }
}
