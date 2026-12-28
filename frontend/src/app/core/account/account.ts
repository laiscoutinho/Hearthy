import { Injectable, computed, signal } from '@angular/core';

import { apiRequest, apiUrl } from '../api/api';

/** Fundos da tela inicial. A chave é a que o backend guarda na conta (`backgroundKey`). */
export const BACKGROUND_KEYS = ['PRAIA', 'CASA', 'FLORESTA'] as const;
export type BackgroundKey = (typeof BACKGROUND_KEYS)[number];

export interface BackgroundScene {
  /** Imagem em `public/`. Todas têm proporção de panorama, com altura de tela. */
  url: string;
  /**
   * Largura do panorama em alturas de tela. Com um valor, a tela gira conforme o grupo escolhido
   * (a imagem é uma volta completa de 360°). `null` mostra a imagem inteira, sem girar.
   */
  widthVh: number | null;
}

export const BACKGROUNDS: Record<BackgroundKey, BackgroundScene> = {
  PRAIA: { url: '/home/praia.jpg', widthVh: 300 },
  CASA: { url: '/others/quarto-360.jpeg', widthVh: 200 },
  FLORESTA: { url: '/others/camping-01.jpeg', widthVh: null },
};

/** Dados da conta que a tela usa (`GET /v1/me`). */
export interface AccountInfo {
  displayName: string;
  email: string;
  emailVerified: boolean;
  /** Instante ISO 8601. */
  createdAt: string;
  backgroundKey: BackgroundKey;
  /** Instante ISO 8601 da última troca de foto; `null` quando não há foto. */
  avatarUpdatedAt: string | null;
}

/**
 * Estado da conta no navegador. O backend guarda tudo: fundo, nome e foto valem em qualquer aparelho.
 * O guard de sessão carrega o estado no primeiro acesso; cada troca atualiza o estado depois de salvar.
 */
@Injectable({ providedIn: 'root' })
export class Account {
  private readonly state = signal<AccountInfo | null>(null);

  readonly info = this.state.asReadonly();
  readonly backgroundKey = computed<BackgroundKey>(() => this.state()?.backgroundKey ?? 'PRAIA');
  /** Foto com a data da troca no endereço, para o navegador não usar a foto antiga do cache. */
  readonly avatarUrl = computed<string | null>(() => {
    const updated = this.state()?.avatarUpdatedAt;
    return updated ? apiUrl(`/me/avatar?v=${encodeURIComponent(updated)}`) : null;
  });

  /** Lê `GET /v1/me` e guarda o resultado. */
  async load(): Promise<AccountInfo> {
    const info = (await (await apiRequest('GET', '/me')).json()) as AccountInfo;
    this.store(info);
    return info;
  }

  /** Guarda uma resposta de `/me` que outro código já leu (ex.: o guard de sessão). */
  store(info: AccountInfo): void {
    this.state.set(info);
  }

  async rename(displayName: string): Promise<void> {
    const name = displayName.trim();
    await apiRequest('PATCH', '/me', { displayName: name });
    this.state.update((info) => (info ? { ...info, displayName: name } : info));
  }

  async chooseBackground(backgroundKey: BackgroundKey): Promise<void> {
    await apiRequest('PUT', '/me/background', { backgroundKey });
    this.state.update((info) => (info ? { ...info, backgroundKey } : info));
  }

  async uploadAvatar(file: File): Promise<void> {
    const form = new FormData();
    form.append('file', file);
    await apiRequest('PUT', '/me/avatar', form);
    this.state.update((info) => (info ? { ...info, avatarUpdatedAt: new Date().toISOString() } : info));
  }

  async removeAvatar(): Promise<void> {
    await apiRequest('DELETE', '/me/avatar');
    this.state.update((info) => (info ? { ...info, avatarUpdatedAt: null } : info));
  }
}
