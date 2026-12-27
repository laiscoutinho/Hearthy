import { apiRequest } from './api';

/** Tipos de grupo aceitos pelo backend (`GroupInput.kind`). */
export type GroupKind = 'COUPLE' | 'FRIENDS';

/** Grupo como o `GET /v1/groups` devolve. Campos ainda sem endpoint (arquivar, fixar, ordenar) entram aqui quando existirem. */
export interface GroupSummary {
  id: string;
  name: string;
  description: string | null;
  imageUrl: string | null;
  kind: GroupKind;
  /** Instante ISO 8601 (com hora e fuso). */
  createdAt: string;
  myRole: string;
  memberCount: number;
  unreadCount: number;
  lastInteractionAt: string | null;
}

interface GroupPage {
  data: GroupSummary[];
  nextCursor: string | null;
}

export interface InvitePreview {
  groupName: string;
  memberCount: number;
  kind: GroupKind;
  /** Instante ISO 8601. */
  expiresAt: string;
}

/** Lista todos os grupos da pessoa, seguindo o cursor até o fim. */
export async function listGroups(): Promise<GroupSummary[]> {
  const all: GroupSummary[] = [];
  let cursor: string | null = null;
  do {
    const query = new URLSearchParams({ limit: '50' });
    if (cursor) query.set('cursor', cursor);
    const response = await apiRequest('GET', `/groups?${query.toString()}`);
    const page = (await response.json()) as GroupPage;
    all.push(...page.data);
    cursor = page.nextCursor;
  } while (cursor);
  return all;
}

/** Prévia do convite: nome, tamanho e validade. Não entra no grupo. */
export async function previewInvite(token: string): Promise<InvitePreview> {
  const response = await apiRequest('GET', `/invites/${encodeURIComponent(token)}`);
  return (await response.json()) as InvitePreview;
}

/** Pede para entrar pelo convite. O backend responde 202 e a decisão fica com quem administra o grupo. */
export async function requestJoin(token: string): Promise<void> {
  await apiRequest('POST', `/invites/${encodeURIComponent(token)}/requests`);
}
