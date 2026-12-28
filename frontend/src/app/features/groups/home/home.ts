import { Component, computed, effect, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { ApiError } from '../../../core/api/api';
import { createInvite, GroupKind, GroupSummary, listGroups, saveGroupOrder } from '../groups/groups';
import { completeOnboarding, getOnboarding } from '../onboarding-state/onboarding-state';
import { ShellStatus } from '../../../core/shell-status/shell-status';
import { Toasts } from '../../../core/toast/toast';
import { I18n } from '../../../core/i18n/i18n.service/i18n.service';
import { OnboardingTour, TourStep } from '../onboarding-tour/onboarding-tour';
import { Account, BACKGROUNDS, BackgroundScene } from '../../../core/account/account';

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
 * Cada grupo tem um ângulo fixo na volta do panorama, pela posição dele no anel: o da direita fica
 * 20° à direita do de frente, e o da esquerda 20° à esquerda. Escolher um grupo gira a câmera até o ângulo dele.
 */
const STEP_DEG = 20;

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
  /** Ordem da listagem: a que a conta guarda, mudada ao arrastar ou com as setas. */
  private readonly order = signal<readonly string[]>([]);
  /** Última ordem confirmada pelo servidor. Se o salvamento falhar, a lista volta para ela. */
  private savedOrder: readonly string[] = [];
  private readonly chosenId = signal<string | null>(null);
  /** Pedido de convite em andamento: evita criar vários links com dois cliques. */
  protected readonly copying = signal(false);
  /** Listagem de todos os grupos, aberta pelo botão à direita. Arrastar a alça de cada linha reordena. */
  protected readonly listOpen = signal(false);
  /** Grupo que está sendo arrastado na listagem, ou `null`. */
  protected readonly dragging = signal<string | null>(null);
  /** Menu da conta (ícone de perfil). O idioma fica nas configurações. */
  protected readonly loading = signal(true);
  /** Código do erro da última carga; `null` quando deu certo. */
  protected readonly errorCode = signal<string | null>(null);
  /** Sessão ausente ou expirada: a tela oferece entrar de novo, em vez de repetir a carga. */
  protected readonly needsSignIn = signal(false);
  /** Passo a passo do primeiro acesso, sobre esta tela. Abre quando o onboarding ainda não foi concluído. */
  protected readonly tourOpen = signal(false);
  /** A lista aparece quando a pessoa a abre. */
  protected readonly showList = computed(() => this.listOpen());
  /** Com grupo escolhido, a fogueira vai para a esquerda e a ficha para a direita. Sem grupo, tudo centraliza. */
  protected readonly hasSelection = computed(() => this.selected() !== null);
  /** Sem grupos e sem erro nem carga: a tela mostra o convite para começar. */
  protected readonly isEmpty = computed(
    () => !this.loading() && this.errorCode() === null && !this.needsSignIn() && this.groups().length === 0,
  );
  private readonly account = inject(Account);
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
        { key: 'letters', target: 'letters' },
      );
    }
    steps.push({ key: 'done', target: null });
    return steps;
  });

  protected readonly groups = computed<Group[]>(() => {
    const byId = new Map(this.loaded().map((group) => [group.id, group]));
    return this.order().flatMap((id): Group[] => {
      const group = byId.get(id);
      return group ? [group] : [];
    });
  });

  /** Fundo escolhido nas configurações. */
  protected readonly scene = computed<BackgroundScene>(() => BACKGROUNDS[this.account.backgroundKey()]);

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
    const selectedIndex = this.selectedIndex();
    return list.map((group, i) => {
      const offset = i - selectedIndex;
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

  /** Posição do grupo escolhido na lista (0 quando não há escolha). */
  protected readonly selectedIndex = computed(() => {
    const id = this.selected()?.id;
    return Math.max(0, this.groups().findIndex((group) => group.id === id));
  });

  /**
   * Posição do fundo. Panorama: o ângulo do grupo escolhido fica no centro da tela (ele é o mesmo
   * sempre que a pessoa volta ao grupo). Fundo que não gira: centralizado.
   */
  protected readonly camera = computed(() => {
    const { widthVh } = this.scene();
    if (widthVh === null) return 'center';
    // Uma volta de 360° ocupa `widthVh`; o centro da imagem é o ângulo de frente.
    const vhPerDeg = widthVh / 360;
    const offsetVh = widthVh / 2 + this.selectedIndex() * STEP_DEG * vhPerDeg;
    return `calc(50vw - ${offsetVh.toFixed(4)}vh)`;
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
      // A API já devolve os grupos na ordem salva da pessoa.
      this.savedOrder = groups.map((group) => group.id);
      this.order.set(this.savedOrder);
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

  protected toggleList(): void {
    this.listOpen.update((on) => !on);
  }

  protected select(id: string): void {
    this.chosenId.set(id);
  }

  /** Anda uma posição no anel. Não dá a volta: o fundo é uma sequência de ângulos, então o fim é o fim. */
  protected step(delta: number): void {
    const list = this.groups();
    if (list.length === 0) return;
    const target = Math.min(list.length - 1, Math.max(0, this.selectedIndex() + delta));
    this.chosenId.set(list[target].id);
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

  /** Pegou a alça de um grupo: a partir daqui o movimento do ponteiro reordena a lista. */
  protected startDrag(id: string, event: PointerEvent): void {
    this.dragging.set(id);
    (event.currentTarget as HTMLElement).setPointerCapture(event.pointerId);
  }

  /** Enquanto arrasta, o grupo vai para a linha que está embaixo do ponteiro. */
  protected dragOver(event: PointerEvent): void {
    const id = this.dragging();
    if (id === null) return;
    const list = (event.currentTarget as HTMLElement).closest('.list');
    const rows = list ? Array.from(list.querySelectorAll<HTMLElement>('.row')) : [];
    const row = rows.find((el) => {
      const box = el.getBoundingClientRect();
      return event.clientY >= box.top && event.clientY < box.bottom;
    });
    const targetId = row?.dataset['groupId'];
    if (targetId && targetId !== id) this.reorder(id, targetId);
  }

  protected endDrag(): void {
    this.dragging.set(null);
    this.commitOrder();
  }

  /** Alternativa ao arrastar pelo teclado: setas para cima e para baixo na alça focada. */
  protected onGripKey(id: string, event: KeyboardEvent): void {
    if (event.key !== 'ArrowUp' && event.key !== 'ArrowDown') return;
    event.preventDefault();
    this.move(id, event.key === 'ArrowUp' ? -1 : 1);
    this.commitOrder();
  }

  /**
   * Grava a ordem na conta quando ela muda. Chamado ao soltar o arraste e a cada seta.
   * Se o servidor recusar, a lista volta à última ordem salva e um aviso aparece.
   */
  private commitOrder(): void {
    const ids = this.order();
    if (ids.length === this.savedOrder.length && ids.every((id, i) => id === this.savedOrder[i])) return;
    const previous = this.savedOrder;
    this.savedOrder = [...ids];
    saveGroupOrder(ids).catch(() => {
      this.savedOrder = previous;
      this.order.set(previous);
      this.toasts.show(this.i18n.text().home.orderError);
    });
  }

  /** Troca o grupo com o vizinho, para cima (-1) ou para baixo (1). */
  private move(id: string, delta: number): void {
    const list = this.groups();
    const index = list.findIndex((group) => group.id === id);
    const target = list[index + delta];
    if (index < 0 || !target) return;
    this.reorder(id, target.id);
  }

  /** Põe `id` na posição de `targetId`: depois dele se desceu, antes dele se subiu. */
  private reorder(id: string, targetId: string): void {
    this.order.update((order) => {
      const from = order.indexOf(id);
      const to = order.indexOf(targetId);
      const next = order.filter((item) => item !== id);
      next.splice(next.indexOf(targetId) + (from < to ? 1 : 0), 0, id);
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
