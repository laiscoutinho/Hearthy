import { Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';

import { ApiError } from '../../../core/api/api';
import { GroupKind, createGroup } from '../groups/groups';
import {
  GroupTemplate,
  OnboardingPurpose,
  answerOnboarding,
  completeOnboarding,
  getOnboarding,
  listTemplates,
} from '../onboarding-state/onboarding-state';
import { Toasts } from '../../../core/toast/toast';
import { I18n } from '../../../core/i18n/i18n.service/i18n.service';
import { PagePath } from '../../../layout/page-path/page-path';

/**
 * Criar grupo. No primeiro acesso ele é o primeiro grupo e conclui o onboarding; depois,
 * "Novo grupo" usa a mesma tela para criar outros. O passo a passo de verdade fica na tela inicial.
 */
@Component({
  selector: 'app-onboarding',
  imports: [PagePath],
  templateUrl: './onboarding.html',
  styleUrl: './onboarding.css',
})
export class Onboarding {
  protected readonly i18n = inject(I18n);
  private readonly router = inject(Router);
  private readonly toasts = inject(Toasts);

  protected readonly loading = signal(true);
  protected readonly pending = signal(false);
  /** Já concluiu o primeiro acesso: a tela só cria grupo, sem pular o onboarding. */
  protected readonly completed = signal(false);
  /** Tipo do grupo: "Nós dois" (casal) ou "Amigos e família". Sem escolha, o botão fica desligado. */
  protected readonly purpose = signal<OnboardingPurpose | null>(null);
  protected readonly name = signal('');
  private readonly templates = signal<readonly GroupTemplate[]>([]);

  constructor() {
    void this.load();
  }

  private async load(): Promise<void> {
    try {
      const [state, templates] = await Promise.all([getOnboarding(), listTemplates()]);
      this.templates.set(templates);
      this.completed.set(state.completed);
      this.purpose.set(state.purpose);
      this.name.set(this.defaultName(state.purpose ?? 'FRIENDS'));
    } catch (error) {
      this.toasts.show(this.messageFor(error));
    } finally {
      this.loading.set(false);
    }
  }

  /** Nome sugerido: o do modelo do tipo escolhido. Pode ser trocado à vontade. */
  private defaultName(kind: OnboardingPurpose): string {
    return this.templates().find((template) => template.kind === kind)?.name ?? '';
  }

  protected choosePurpose(kind: OnboardingPurpose): void {
    this.purpose.set(kind);
    this.name.set(this.defaultName(kind));
  }

  /** Cria o grupo. No primeiro acesso, grava a escolha e conclui o onboarding junto. */
  protected async submit(event: Event): Promise<void> {
    event.preventDefault();
    const kind = this.purpose();
    if (!kind || this.pending()) return;
    const groupName = this.name().trim() || this.defaultName(kind);

    this.pending.set(true);
    try {
      if (this.completed()) {
        await createGroup({ name: groupName, kind: kind as GroupKind, visibility: 'CLOSED' });
      } else {
        await answerOnboarding(kind);
        await completeOnboarding({ createFirstGroup: true, groupName });
      }
      await this.router.navigateByUrl('/inicio');
    } catch (error) {
      this.toasts.show(this.messageFor(error));
    } finally {
      this.pending.set(false);
    }
  }

  /** Pular o primeiro grupo: conclui o onboarding sem criar nada e volta para a tela inicial. */
  protected async skip(): Promise<void> {
    this.pending.set(true);
    try {
      await completeOnboarding({ createFirstGroup: false });
      await this.router.navigateByUrl('/inicio');
    } catch (error) {
      this.toasts.show(this.messageFor(error));
    } finally {
      this.pending.set(false);
    }
  }

  protected back(): void {
    void this.router.navigateByUrl('/inicio');
  }

  private messageFor(error: unknown): string {
    const code = error instanceof ApiError ? error.code : 'UNKNOWN';
    const feedback = this.i18n.text().feedback as Record<string, string>;
    return feedback[code] ?? feedback['UNKNOWN'];
  }
}
