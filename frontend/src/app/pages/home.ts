import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { I18n } from '../i18n/i18n.service';
import { LanguageSelect } from '../layout/language-select';

interface Person {
  name: string;
  /** Dias desde a última vez que a pessoa esteve ativa. */
  seenDaysAgo: number;
}

interface Group {
  id: string;
  name: string;
  kind: string;
  members: number;
  createdAt: string;
  unread: number;
  /** Nome de quem administra o grupo: recebe destaque na lista de pessoas. */
  admin: string;
  people: Person[];
}

interface RingItem {
  group: Group;
  angle: number;
  front: boolean;
  visible: boolean;
  opacity: number;
}

/** Ids dos grupos de exemplo, na mesma ordem de `home.samples` nos arquivos de idioma. Somem quando houver dados reais. */
const SAMPLE_IDS = ['g0', 'g1', 'g2', 'g3', 'g4', 'g5'];

/** Quantos grupos aparecem ao mesmo tempo no anel: o de frente, dois de cada lado. */
const VISIBLE_SIDE = 2;

/** Distância em pixels que o dedo precisa percorrer para girar o anel uma posição. */
const DRAG_STEP = 60;

/** Saldo de Spark de exemplo, até o back-end existir. */
const SAMPLE_SPARK = 120;

/** Posição de `index` em relação ao escolhido, entre -n/2 e n/2: o caminho mais curto. */
function offsetOf(index: number, selected: number, n: number): number {
  let d = (index - selected) % n;
  if (d >= n / 2) d -= n;
  if (d < -n / 2) d += n;
  return d;
}

@Component({
  selector: 'app-home',
  imports: [LanguageSelect, RouterLink],
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class Home {
  protected readonly i18n = inject(I18n);

  /** Ordem que a pessoa escolheu. Fixados aparecem primeiro, sem mudar esta ordem. */
  private readonly order = signal<readonly string[]>(SAMPLE_IDS);
  private readonly pinnedIds = signal<ReadonlySet<string>>(new Set());
  private readonly chosenId = signal<string | null>(null);
  /** Ângulo acumulado de cada grupo no anel. Guardado para o giro seguir sempre o caminho mais curto. */
  private readonly spin = signal<Readonly<Record<string, number>>>({});
  /** Modo "Editar ordem": só nele aparecem os botões de fixar e de mover. */
  protected readonly editing = signal(false);
  /** Listagem de todos os grupos, aberta pelo botão à direita. */
  protected readonly listOpen = signal(false);
  protected readonly sparkBalance = SAMPLE_SPARK;
  /** A lista aparece quando estiver aberta ou em modo de editar. */
  protected readonly showList = computed(() => this.listOpen() || this.editing());
  private dragStartX: number | null = null;
  private dragCaptured = false;

  protected readonly groups = computed<Group[]>(() => {
    const samples = this.i18n.text().home.samples;
    const pinned = this.pinnedIds();
    const list = this.order().flatMap((id): Group[] => {
      const index = SAMPLE_IDS.indexOf(id);
      return index >= 0 ? [{ ...samples[index], id }] : [];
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

  /** Posição de cada grupo no anel. Só os mais próximos do escolhido aparecem; os outros ficam atrás do fogo. */
  protected readonly ring = computed<RingItem[]>(() => {
    const list = this.groups();
    const n = list.length;
    const selectedIndex = Math.max(0, list.findIndex((group) => group.id === this.selected()?.id));
    const spin = this.spin();
    return list.map((group, i) => {
      const d = offsetOf(i, selectedIndex, n);
      const angle = spin[group.id] ?? (d * 360) / n;
      const facing = Math.cos((angle * Math.PI) / 180);
      return {
        group,
        angle,
        front: d === 0,
        visible: Math.abs(d) <= VISIBLE_SIDE,
        opacity: 0.35 + (0.65 * (facing + 1)) / 2,
      };
    });
  });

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
    return new Intl.DateTimeFormat(this.i18n.language(), { dateStyle: 'long' }).format(this.toDate(createdAt));
  }

  private toDate(isoDate: string): Date {
    return new Date(`${isoDate}T00:00:00`);
  }

  protected toggleEditing(): void {
    this.editing.update((on) => !on);
  }

  protected toggleList(): void {
    this.listOpen.update((on) => !on);
  }

  protected select(id: string): void {
    this.chosenId.set(id);
    this.settle();
  }

  protected step(delta: number): void {
    const list = this.groups();
    if (list.length === 0) return;
    const index = list.findIndex((group) => group.id === this.selected()?.id);
    this.chosenId.set(list[(index + delta + list.length) % list.length].id);
    this.settle();
  }

  protected togglePin(id: string): void {
    this.pinnedIds.update((pinned) => {
      const next = new Set(pinned);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
    this.settle();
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
    this.settle();
  }

  /**
   * Recalcula o ângulo de cada grupo a partir do ângulo anterior. Assim o giro
   * sempre vai pelo caminho mais curto, sem atravessar o fogo quando um grupo dá a volta.
   */
  private settle(): void {
    const list = this.groups();
    const n = list.length;
    const selectedIndex = Math.max(0, list.findIndex((group) => group.id === this.selected()?.id));
    const before = this.spin();
    const next: Record<string, number> = {};
    list.forEach((group, i) => {
      const target = (offsetOf(i, selectedIndex, n) * 360) / n;
      const start = before[group.id] ?? target;
      const delta = ((((target - start) % 360) + 540) % 360) - 180;
      next[group.id] = start + delta;
    });
    this.spin.set(next);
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
