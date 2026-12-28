import { Component, computed, effect, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { ApiError } from '../../../core/api/api';
import { createInvite, GroupKind, GroupSummary, listGroups } from '../groups/groups';
import { completeOnboarding, getOnboarding } from '../onboarding-state/onboarding-state';
import { ShellStatus } from '../../../core/shell-status/shell-status';
import { Toasts } from '../../../core/toast/toast';
import { I18n } from '../../../core/i18n/i18n.service/i18n.service';
import { OnboardingTour, TourStep } from '../onboarding-tour/onboarding-tour';

interface Person {
  name: string;
  /** Dias desde a última vez que a pessoa esteve ativa. */
  seenDaysAgo: number;
}

/** Grupo como a tela mostra. Os campos sem endpoint ainda (avisos, pessoas) ficam vazios ou zerados. */
interface Group {
  id: string;
  name: string;
  kind: GroupKind;
  members: number;
  /** Instante ISO 8601 de criação. */
  createdAt: string;
  unread: number;
  /** Nome de quem administra o grupo: recebe destaque na lista de pessoas. Ainda sem dado da API. */
  admin: string | null;
  people: Person[];
}

interface RingItem {
  group: Group;
  /** Distância em posições até o escolhido: 0 é o da frente, negativo fica à esquerda. */
  offset: number;
  front: boolean;
  visible: boolean;
  scale: number;
  opacity: number;
}

function toGroup(summary: GroupSummary): Group {
  return {
    id: summary.id,
    name: summary.name,
    kind: summary.kind,
    members: summary.memberCount,
    createdAt: summary.createdAt,
    unread: summary.unreadCount,
    admin: null,
    people: [],
  };
}

/** Quantos grupos aparecem ao mesmo tempo no anel: o de frente, dois de cada lado. */
const VISIBLE_SIDE = 2;

/** Distância em pixels que o dedo precisa percorrer para trocar de grupo uma posição. */
const DRAG_STEP = 60;

/**
 * Fundos que cada grupo pode usar: deslocamento em px dentro do cenário (public/home/veranda.svg).
 * Cada grupo começa num deles e guarda a escolha enquanto a pessoa está na tela.
 */
const BACKDROPS = [0, 700, 1400, 2100] as const;

/** Largura de uma cópia do cenário (2800px, ver public/home/veranda.svg). */
const SCENE_PX = 2800;

/** Posição de `index` em relação ao escolhido, entre -n/2 e n/2: o caminho mais curto. */
function offsetOf(index: number, selected: number, n: number): number {
  let d = (index - selected) % n;
  if (d >= n / 2) d -= n;
  if (d < -n / 2) d += n;
  return d;
}

@Component({
  selector: 'app-home',
  imports: [RouterLink, OnboardingTour],
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class Home {
  protected readonly i18n = inject(I18n);
  private readonly shell = inject(ShellStatus);
  private readonly toasts = inject(Toasts);

  /** Grupos carregados da API, na ordem em que vieram. */
  private readonly loaded = signal<readonly Group[]>([]);
  /** Ordem que a pessoa escolheu. Fixados aparecem primeiro, sem mudar esta ordem. Ainda só fica nesta visita. */
  private readonly order = signal<readonly string[]>([]);
  private readonly pinnedIds = signal<ReadonlySet<string>>(new Set());
  private readonly chosenId = signal<string | null>(null);
  /** Fundo escolhido por grupo (índice em BACKDROPS). Só vale nesta visita, como a ordem e os fixados. */
  private readonly backdropChoice = signal<Readonly<Record<string, number>>>({});
  /** Pedido de convite em andamento: evita criar vários links com dois cliques. */
  protected readonly copying = signal(false);
  /** Modo "Editar ordem": só nele aparecem os botões de fixar e de mover. */
  protected readonly editing = signal(false);
  /** Listagem de todos os grupos, aberta pelo botão à direita. */
  protected readonly listOpen = signal(false);
  /** Menu da conta (ícone de perfil). O idioma fica nas configurações. */
  protected readonly loading = signal(true);
  /** Código do erro da última carga; `null` quando deu certo. */
  protected readonly errorCode = signal<string | null>(null);
  /** Sessão ausente ou expirada: a tela oferece entrar de novo, em vez de repetir a carga. */
  protected readonly needsSignIn = signal(false);
  /** Passo a passo do primeiro acesso, sobre esta tela. Abre quando o onboarding ainda não foi concluído. */
  protected readonly tourOpen = signal(false);
  /** A lista aparece quando estiver aberta ou em modo de editar. */
  protected readonly showList = computed(() => this.listOpen() || this.editing());
  /** Com grupo escolhido, a fogueira vai para a esquerda e a ficha para a direita. Sem grupo, tudo centraliza. */
  protected readonly hasSelection = computed(() => this.selected() !== null);
  /** Sem grupos e sem erro nem carga: a tela mostra o convite para começar. */
  protected readonly isEmpty = computed(
    () => !this.loading() && this.errorCode() === null && !this.needsSignIn() && this.groups().length === 0,
  );
  private dragStartX: number | null = null;
  private dragCaptured = false;

  constructor() {
    void this.load();
    // O cabeçalho do layout privado mostra o total de avisos; a tela inicial é quem sabe o número.
    effect(() => this.shell.unreadCount.set(this.totalUnread()));
  }

  /** Passos do tour. Os de grupo só entram quando há pelo menos um grupo, pois o anel e o dock só existem então. */
  protected readonly tourSteps = computed<TourStep[]>(() => {
    const steps: TourStep[] = [
      { key: 'welcome', target: null },
      { key: 'newGroup', target: 'new-group' },
      { key: 'spark', target: 'spark' },
      { key: 'store', target: 'store' },
      { key: 'notifications', target: 'notifications' },
      { key: 'profile', target: 'profile' },
    ];
    if (this.groups().length > 0) {
      steps.push(
        { key: 'stage', target: 'stage' },
        { key: 'list', target: 'list' },
        { key: 'edit', target: 'edit' },
        { key: 'letters', target: 'letters' },
      );
    }
    steps.push({ key: 'done', target: null });
    return steps;
  });

  protected readonly groups = computed<Group[]>(() => {
    const byId = new Map(this.loaded().map((group) => [group.id, group]));
    const pinned = this.pinnedIds();
    const list = this.order().flatMap((id): Group[] => {
      const group = byId.get(id);
      return group ? [group] : [];
    });
    return list.sort((a, b) => Number(pinned.has(b.id)) - Number(pinned.has(a.id)));
  });

  protected readonly selected = computed<Group | null>(() => {
    const list = this.groups();
    return list.find((group) => group.id === this.chosenId()) ?? list[0] ?? null;
  });

  /** Total de notificações de todos os grupos, mostrado no sino. */
  protected readonly totalUnread = computed(() =>
    this.groups().reduce((sum, group) => sum + group.unread, 0),
  );

  /** Posição de cada grupo na fila. Só os mais próximos do escolhido aparecem; os outros ficam fora da tela. */
  protected readonly ring = computed<RingItem[]>(() => {
    const list = this.groups();
    const n = list.length;
    const selectedIndex = Math.max(0, list.findIndex((group) => group.id === this.selected()?.id));
    return list.map((group, i) => {
      const offset = offsetOf(i, selectedIndex, n);
      const distance = Math.abs(offset);
      return {
        group,
        offset,
        front: offset === 0,
        visible: distance <= VISIBLE_SIDE,
        scale: offset === 0 ? 1.3 : Math.max(0.62, 1 - 0.18 * distance),
        opacity: offset === 0 ? 1 : Math.max(0, 1 - 0.3 * distance),
      };
    });
  });

  /** Índice do fundo do grupo escolhido. Sem escolha, usa a posição do grupo na lista. */
  protected readonly backdropIndex = computed(() => {
    const id = this.selected()?.id;
    if (!id) return 0;
    const index = this.groups().findIndex((group) => group.id === id);
    return this.backdropChoice()[id] ?? Math.max(index, 0) % BACKDROPS.length;
  });

  /** Deslocamento da varanda em pixels: o fundo do grupo escolhido. Trocar de grupo desliza a cena até ele. */
  protected readonly camera = computed(() => BACKDROPS[this.backdropIndex()]);

  /** Cópias do cenário em volta da tela atual: o cenário é contínuo, então a varanda parece não acabar. */
  protected readonly copies = computed(() => {
    const base = Math.floor(this.camera() / SCENE_PX) - 1;
    return [0, 1, 2, 3].map((k) => (base + k) * SCENE_PX);
  });

  /** Mensagem do erro da carga. Código sem texto próprio cai na mensagem genérica. */
  protected readonly errorText = computed(() => {
    const t = this.i18n.text();
    const code = this.errorCode();
    if (code === null || code === 'UNKNOWN') return t.home.loadError;
    return (t.feedback as Record<string, string>)[code] ?? t.home.loadError;
  });

  /** Recarrega os grupos. Usado na entrada da tela e pelo botão de tentar de novo. */
  protected async load(): Promise<void> {
    this.loading.set(true);
    this.errorCode.set(null);
    this.needsSignIn.set(false);
    try {
      const summaries = await listGroups();
      const groups = summaries.map(toGroup);
      this.loaded.set(groups);
      this.order.set(groups.map((group) => group.id));
      void this.loadTour();
    } catch (error) {
      this.loaded.set([]);
      this.order.set([]);
      this.needsSignIn.set(error instanceof ApiError && error.status === 401);
      this.errorCode.set(error instanceof ApiError ? error.code : 'UNKNOWN');
    } finally {
      this.loading.set(false);
    }
  }

  /** Abre o passo a passo se o onboarding ainda não foi concluído. Falha aqui não afeta a lista de grupos. */
  private async loadTour(): Promise<void> {
    try {
      this.tourOpen.set(!(await getOnboarding()).completed);
    } catch {
      this.tourOpen.set(false);
    }
  }

  /**
   * Fecha o passo a passo (até o fim, pulado ou fechado no meio) e marca o onboarding como concluído,
   * para ele não voltar a abrir. Quem quer criar um grupo usa "Novo grupo" no cabeçalho.
   */
  protected async finishTour(): Promise<void> {
    this.tourOpen.set(false);
    try {
      await completeOnboarding({ createFirstGroup: false });
    } catch {
      this.toasts.show(this.i18n.text().feedback.UNKNOWN);
    }
  }

  protected isPinned(id: string): boolean {
    return this.pinnedIds().has(id);
  }

  protected initial(name: string): string {
    return name.charAt(0).toUpperCase();
  }

  /** Última atividade da pessoa: "hoje", "ontem" ou "há N dias", no idioma atual. */
  protected seenText(days: number): string {
    const t = this.i18n.text().home;
    if (days === 0) return t.seenToday;
    if (days === 1) return t.seenYesterday;
    return this.i18n.format('home.seenDays', { count: days });
  }

  /** Data de criação por extenso, no idioma atual. */
  protected createdDate(createdAt: string): string {
    return new Intl.DateTimeFormat(this.i18n.language(), { dateStyle: 'long' }).format(new Date(createdAt));
  }

  protected toggleEditing(): void {
    this.editing.update((on) => !on);
  }

  protected toggleList(): void {
    this.listOpen.update((on) => !on);
  }

  protected select(id: string): void {
    this.chosenId.set(id);
  }

  protected step(delta: number): void {
    const list = this.groups();
    if (list.length === 0) return;
    const index = list.findIndex((group) => group.id === this.selected()?.id);
    this.chosenId.set(list[(index + delta + list.length) % list.length].id);
  }

  /** Troca o fundo do grupo escolhido e guarda a escolha: ao voltar para ele, o fundo continua o mesmo. */
  protected cycleBackdrop(): void {
    const id = this.selected()?.id;
    if (!id) return;
    const next = (this.backdropIndex() + 1) % BACKDROPS.length;
    this.backdropChoice.update((choice) => ({ ...choice, [id]: next }));
  }

  /** Cria um link de convite do grupo escolhido e copia para a área de transferência. */
  protected async copyInviteLink(): Promise<void> {
    const id = this.selected()?.id;
    if (!id || this.copying()) return;
    this.copying.set(true);
    try {
      const invite = await createInvite(id);
      await navigator.clipboard.writeText(invite.url);
      this.toasts.show(this.i18n.text().home.inviteCopied, 'info');
    } catch (error) {
      this.toasts.show(this.inviteErrorText(error));
    } finally {
      this.copying.set(false);
    }
  }

  private inviteErrorText(error: unknown): string {
    const feedback: Record<string, string> = this.i18n.text().feedback;
    const code = error instanceof ApiError ? error.code : 'UNKNOWN';
    return feedback[code] ?? feedback['UNKNOWN'];
  }

  protected togglePin(id: string): void {
    this.pinnedIds.update((pinned) => {
      const next = new Set(pinned);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  /** Troca a posição com o vizinho visível, para cima (-1) ou para baixo (1). */
  protected move(id: string, delta: number): void {
    const list = this.groups();
    const index = list.findIndex((group) => group.id === id);
    const target = index >= 0 ? list[index + delta] : undefined;
    if (!target) return;
    this.order.update((order) => {
      const next = [...order];
      const a = next.indexOf(id);
      const b = next.indexOf(target.id);
      [next[a], next[b]] = [next[b], next[a]];
      return next;
    });
  }

  protected onPointerDown(event: PointerEvent): void {
    this.dragStartX = event.clientX;
    this.dragCaptured = false;
  }

  protected onPointerMove(event: PointerEvent): void {
    if (this.dragStartX === null) return;
    const dx = event.clientX - this.dragStartX;
    if (!this.dragCaptured && Math.abs(dx) > 8) {
      // Só captura depois de mexer: um toque simples continua selecionando o grupo.
      this.dragCaptured = true;
      (event.currentTarget as HTMLElement).setPointerCapture(event.pointerId);
    }
    if (Math.abs(dx) >= DRAG_STEP) {
      this.step(dx < 0 ? 1 : -1);
      this.dragStartX = event.clientX;
    }
  }

  protected onPointerEnd(): void {
    this.dragStartX = null;
    this.dragCaptured = false;
  }
}
