import { apiRequest } from '../../../core/api/api';

/** Tipos de grupo aceitos pelo backend (`GroupInput.kind`). */
export type GroupKind = 'COUPLE' | 'FRIENDS';

/** Grupo como o `GET /v1/groups` devolve. `myOrder` é a posição que a pessoa escolheu (`null` = ainda não ordenado). */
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
  myOrder: number | null;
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

/** Salva a ordem da lista para a pessoa (vale só para ela, em qualquer aparelho). */
export async function saveGroupOrder(groupIds: readonly string[]): Promise<void> {
  await apiRequest('PUT', '/groups/order', { groupIds });
}

/** Prévia do convite: nome, tamanho e validade. Não entra no grupo. */
export async function previewInvite(token: string): Promise<InvitePreview> {
  const response = await apiRequest('GET', `/invites/${encodeURIComponent(token)}`);
  return (await response.json()) as InvitePreview;
}

/** Convite por link criado pelo admin (ou por quem pode convidar). `url` é o que vai para a pessoa. */
export interface GroupInvite {
  id: string;
  token: string;
  url: string;
  expiresAt: string | null;
}

/** Cria um link de convite para o grupo. Só existe em grupo público; em grupo fechado o backend responde GROUP_NOT_PUBLIC. */
export async function createInvite(groupId: string): Promise<GroupInvite> {
  const response = await apiRequest('POST', `/groups/${encodeURIComponent(groupId)}/invites`);
  return (await response.json()) as GroupInvite;
}

/** Entra no grupo pelo convite (link público ou convite por e-mail). O backend responde 200 com o grupo. */
export async function joinInvite(token: string): Promise<void> {
  await apiRequest('POST', `/invites/${encodeURIComponent(token)}/join`);
}

/** Dados para criar um grupo. Visibilidade fechada é o padrão (convite por e-mail). */
interface GroupCreateInput {
  name: string;
  kind: GroupKind;
  visibility: 'CLOSED' | 'PUBLIC';
}

/** Cria um grupo para quem já concluiu o primeiro acesso. A pessoa vira admin. */
export async function createGroup(input: GroupCreateInput): Promise<GroupSummary> {
  const response = await apiRequest('POST', '/groups', { ...input, description: null });
  return (await response.json()) as GroupSummary;
}
