import { Component, computed, inject, input, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { logout } from '../../features/auth/auth/auth';
import { ShellStatus } from '../../core/shell-status/shell-status';
import { ThemeService } from '../../core/theme/theme';
import { I18n } from '../../core/i18n/i18n.service/i18n.service';
import { ThemeToggle } from '../theme-toggle/theme-toggle';

/**
 * Cabeçalho das rotas privadas, o mesmo em todas as telas: novo grupo, tema, spark, loja,
 * notificações e perfil (com menu). Fundo escuro por padrão; no tema claro fica claro.
 */
@Component({
  selector: 'app-private-header',
  imports: [RouterLink, ThemeToggle],
  templateUrl: './private-header.html',
  styleUrl: './private-header.css',
})
export class PrivateHeader {
  protected readonly i18n = inject(I18n);
  private readonly router = inject(Router);

  /** Spark e avisos vêm do estado compartilhado do shell. */
  protected readonly status = inject(ShellStatus);
  /** A tela inicial privada não mostra o alternador de tema; as outras mostram. */
  readonly showTheme = input(true);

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
