import { Injectable, signal } from '@angular/core';

/**
 * Números que o cabeçalho privado mostra (Spark e avisos não vistos). A tela inicial
 * atualiza os avisos quando carrega os grupos; o cabeçalho só lê.
 */
@Injectable({ providedIn: 'root' })
export class ShellStatus {
  /** Saldo de Spark. Zero até existir saldo no backend. */
  readonly sparkBalance = signal(0);
  /** Avisos ainda não vistos, somados de todos os grupos. Zero esconde a bolinha. */
  readonly unreadCount = signal(0);
}
