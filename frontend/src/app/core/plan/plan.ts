import { Injectable, computed, signal } from '@angular/core';

import { apiRequest } from '../api/api';

/** Plano da conta e o que ela já usou (`GET /v1/groups/plan`). Os limites vêm do backend. */
export interface PlanStatus {
  planKey: string;
  createdGroups: number;
  createdLimit: number;
  totalGroups: number;
  totalLimit: number;
}

/** Estado do plano no navegador. Sem pagamento ainda: a conta fica no Grátis. */
@Injectable({ providedIn: 'root' })
export class Plan {
  readonly status = signal<PlanStatus | null>(null);

  /** Verdadeiro quando a conta já criou o máximo de grupos do plano. */
  readonly newGroupBlocked = computed(() => {
    const s = this.status();
    return s !== null && s.createdGroups >= s.createdLimit;
  });

  /** Falha de rede mantém o último valor: o botão não some nem libera o limite por engano. */
  async load(): Promise<void> {
    try {
      this.status.set((await (await apiRequest('GET', '/groups/plan')).json()) as PlanStatus);
    } catch {
      // Mantém o estado anterior.
    }
  }
}
