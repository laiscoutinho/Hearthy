import { Component, DestroyRef, OnInit, computed, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink } from '@angular/router';
import { filter } from 'rxjs';

import { logout } from '../../features/auth/auth/auth';
import { ShellStatus } from '../../core/shell-status/shell-status';
import { ThemeService } from '../../core/theme/theme';
import { I18n } from '../../core/i18n/i18n.service/i18n.service';
import { ThemeToggle } from '../theme-toggle/theme-toggle';
import { Plan } from '../../core/plan/plan';
import { PlansDialog } from '../plans-dialog/plans-dialog';

/** Mesma ordem de plans.items nos textos: Grátis, Chama e Fogueira. */
const PLAN_KEYS = ['GRATIS', 'CHAMA', 'FOGUEIRA'];

/**
 * Cabeçalho das rotas privadas, o mesmo em todas as telas: novo grupo, tema, spark, loja,
 * notificações e perfil (com menu). Fundo escuro por padrão; no tema claro fica claro.
 */
@Component({
  selector: 'app-private-header',
  imports: [RouterLink, ThemeToggle, PlansDialog],
  templateUrl: './private-header.html',
  styleUrl: './private-header.css',
})
export class PrivateHeader implements OnInit {
  protected readonly i18n = inject(I18n);
  private readonly router = inject(Router);
  protected readonly plan = inject(Plan);
  private readonly destroyRef = inject(DestroyRef);

  /** Popup de planos, aberto pelo botão "Novo grupo" quando o limite já foi usado. */
  protected readonly plansOpen = signal(false);

  /** Mensagem do limite com o nome e o tamanho do plano atual. Dica visível no hover e no foco. */
  protected readonly limitMessage = computed(() => {
    const status = this.plan.status();
    const index = PLAN_KEYS.indexOf(status?.planKey ?? 'GRATIS');
    const name = this.i18n.text().plans.items[index]?.name ?? '';
    const limit = status?.createdLimit ?? 0;
    return this.i18n.format('header.newGroupBlocked', { plan: name, limit });
  });

  ngOnInit(): void {
    void this.plan.load();
    // O limite muda quando a conta cria um grupo: recarrega a cada troca de tela.
    this.router.events
      .pipe(filter((event) => event instanceof NavigationEnd), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => void this.plan.load());
  }

  /** Spark e avisos vêm do estado compartilhado do shell. */
  protected readonly status = inject(ShellStatus);
  /** A tela inicial privada não mostra o alternador de tema; as outras mostram. */
  readonly showTheme = input(true);
  /**
   * Cabeçalho transparente e fixo por cima da tela (como o da landing): usado na tela inicial,
   * onde o fundo da cena aparece por trás dele.
   */
  readonly transparent = input(false);

  private readonly theme = inject(ThemeService);

  /** Tema claro só vale onde há alternador. Na tela inicial o cabeçalho segue escuro. */
  protected readonly light = computed(() => this.showTheme() && this.theme.theme() === 'light');

  protected readonly accountOpen = signal(false);

  protected toggleAccount(): void {
    this.accountOpen.update((on) => !on);
  }

  protected closeAccount(): void {
    this.accountOpen.set(false);
  }

  /** Encerra a sessão no backend antes de voltar para a entrada. Sem isso o cookie continuaria válido. */
  protected async signOut(event: Event): Promise<void> {
    event.preventDefault();
    this.closeAccount();
    try {
      await logout();
    } catch {
      // Mesmo com falha de rede, a tela volta para a entrada; a sessão expira pelo próprio backend.
    }
    await this.router.navigateByUrl('/entrar');
  }
}
