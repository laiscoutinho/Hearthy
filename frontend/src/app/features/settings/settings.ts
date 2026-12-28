import { AfterViewChecked, Component, ElementRef, computed, inject, signal, viewChild, viewChildren } from '@angular/core';
import { RouterLink } from '@angular/router';

import { Account, BACKGROUND_KEYS, BACKGROUNDS, BackgroundKey } from '../../core/account/account';
import { ApiError } from '../../core/api/api';
import {
  NotificationChannel,
  NotificationPreferences,
  getNotificationPreferences,
  saveNotificationPreferences,
} from './notifications/notifications';
import { Toasts } from '../../core/toast/toast';
import { LanguagePreference, SYSTEM_PREFERENCE, I18n } from '../../core/i18n/i18n.service/i18n.service';
import { Language, languages } from '../../core/i18n/translations/translations';
import { PagePath } from '../../layout/page-path/page-path';
import { Flag } from '../../layout/flag/flag';

/**
 * Avisos que o app já envia. Tipos novos entram aqui quando o backend passar a disparar.
 * Obrigatórios não podem ser desligados: o backend recusa com 422.
 */
const SHOWN_TYPES = ['JOIN_REQUEST', 'JOIN_APPROVED', 'DELETION_WARNING', 'ACCOUNT_LOCKED'] as const;
const MANDATORY = new Set<string>(['DELETION_WARNING', 'ACCOUNT_LOCKED']);
const CHANNELS: readonly NotificationChannel[] = ['IN_APP', 'EMAIL'];
/** Nomes dos idiomas ficam no próprio idioma, como em qualquer seletor. */
const LANGUAGE_NAMES: Record<Language, string> = {
  'pt-BR': 'Português (Brasil)',
  en: 'English (United States)',
  es: 'Español',
};

/** Tela de configurações: escolhe, por tipo de aviso e canal, o que a pessoa recebe. Vale para todos os grupos. */
@Component({
  selector: 'app-settings',
  imports: [RouterLink, PagePath, Flag],
  templateUrl: './settings.html',
  styleUrl: './settings.css',
})
export class Settings implements AfterViewChecked {
  protected readonly i18n = inject(I18n);
  /** Dropdown de idioma: aberto ou fechado, e o foco que deve ir para a opção aberta. */
  protected readonly languageOpen = signal(false);
  private readonly languageTrigger = viewChild<ElementRef<HTMLButtonElement>>('languageTrigger');
  private readonly languageOptionEls = viewChildren<ElementRef<HTMLLIElement>>('languageOption');
  private focusOptionOnOpen = false;
  private readonly toasts = inject(Toasts);

  /** Idiomas fixos e, por último, "seguir o dispositivo". */
  protected readonly languageOptions: readonly LanguagePreference[] = [...languages, SYSTEM_PREFERENCE];
  protected readonly types = SHOWN_TYPES;
  protected readonly channels = CHANNELS;
  private readonly account = inject(Account);
  /** Fundos na ordem em que aparecem. */
  protected readonly backgroundKeys = BACKGROUND_KEYS;
  protected readonly backgroundUrl = (key: BackgroundKey): string => BACKGROUNDS[key].url;
  /** Fundo em uso, para marcar a opção certa. */
  protected readonly currentBackground = this.account.backgroundKey;
  protected readonly backgroundBusy = signal(false);
  protected readonly loading = signal(true);
  /** Estado do formulário. Guarda o mapa completo, para o PUT não apagar tipos que a tela não mostra. */
  protected readonly preferences = signal<NotificationPreferences | null>(null);
  protected readonly pending = signal(false);
  protected readonly saved = signal(false);
  /** Falha ao carregar a tela: aparece no lugar do formulário. Erro de gravação vai para toast. */
  protected readonly loadErrorCode = signal<string | null>(null);

  constructor() {
    void this.load();
  }

  private async load(): Promise<void> {
    this.loading.set(true);
    try {
      this.preferences.set(await getNotificationPreferences());
    } catch (error) {
      this.loadErrorCode.set(error instanceof ApiError ? error.code : 'UNKNOWN');
    } finally {
      this.loading.set(false);
    }
  }

  protected languageLabel(option: LanguagePreference): string {
    return option === SYSTEM_PREFERENCE ? this.i18n.text().settings.language.system : LANGUAGE_NAMES[option];
  }

  /** Bandeira de cada idioma. "Seguir o dispositivo" não tem bandeira. */
  protected flagFor(option: LanguagePreference): 'br' | 'us' | 'es' | null {
    if (option === 'pt-BR') return 'br';
    if (option === 'en') return 'us';
    if (option === 'es') return 'es';
    return null;
  }

  protected toggleLanguage(): void {
    if (this.languageOpen()) {
      this.closeLanguage();
      return;
    }
    this.focusOptionOnOpen = true;
    this.languageOpen.set(true);
  }

  protected closeLanguage(): void {
    if (!this.languageOpen()) return;
    this.languageOpen.set(false);
    this.languageTrigger()?.nativeElement.focus();
  }

  /** Fecha quando o foco sai do dropdown inteiro (clique fora ou Tab para fora). */
  protected onLanguageFocusOut(event: FocusEvent): void {
    const next = event.relatedTarget as Node | null;
    const picker = event.currentTarget as HTMLElement;
    if (next && picker.contains(next)) return;
    this.languageOpen.set(false);
  }

  /** Setas movem o foco entre as opções. Foco vai para a opção atual ao abrir. */
  protected onLanguageKey(event: KeyboardEvent): void {
    const options = this.languageOptionEls().map((ref) => ref.nativeElement);
    const index = options.indexOf(document.activeElement as HTMLLIElement);
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault();
      const step = event.key === 'ArrowDown' ? 1 : -1;
      const next = (Math.max(index, 0) + step + options.length) % options.length;
      options[next].focus();
    } else if (event.key === 'Escape') {
      event.preventDefault();
      this.closeLanguage();
    }
  }

  ngAfterViewChecked(): void {
    if (this.focusOptionOnOpen && this.languageOpen()) {
      this.focusOptionOnOpen = false;
      const options = this.languageOptionEls().map((ref) => ref.nativeElement);
      const current = options.find((el) => el.getAttribute('aria-selected') === 'true') ?? options[0];
      current?.focus();
    }
  }

  /** Troca na hora: o cookie guarda a escolha e a tela inteira muda de idioma. */
  protected chooseLanguage(option: LanguagePreference): void {
    this.i18n.choose(option);
    this.languageOpen.set(false);
    this.languageTrigger()?.nativeElement.focus();
  }

  protected backgroundName(key: BackgroundKey): string {
    return (this.i18n.text().settings.background.names as Record<string, string>)[key] ?? key;
  }

  /** Troca o fundo e grava na conta. Escolher o que já está em uso não faz nada. */
  protected async chooseBackground(key: BackgroundKey): Promise<void> {
    if (this.backgroundBusy() || key === this.currentBackground()) return;
    this.backgroundBusy.set(true);
    try {
      await this.account.chooseBackground(key);
      this.toasts.show(this.i18n.text().settings.background.saved, 'info');
    } catch (error) {
      this.toasts.show(this.message(error instanceof ApiError ? error.code : 'UNKNOWN'));
    } finally {
      this.backgroundBusy.set(false);
    }
  }

  /**
   * Planos mostrados com os limites e preços da landing. A conta ainda está sempre no Grátis, e
   * escolher outro plano não muda nada: a cobrança não está ligada.
   */
  protected readonly plans = computed(() => this.i18n.text().plans.items);

  protected choosePlan(): void {
    this.toasts.show(this.i18n.text().settings.plans.notConnected, 'info');
  }

  protected isOn(type: string, channel: NotificationChannel): boolean {
    return this.preferences()?.[type]?.[channel] ?? false;
  }

  protected toggle(type: string, channel: NotificationChannel, on: boolean): void {
    this.saved.set(false);
    this.preferences.update((current) => {
      if (!current) return current;
      return { ...current, [type]: { ...current[type], [channel]: on } };
    });
  }

  protected isMandatory(type: string): boolean {
    return MANDATORY.has(type);
  }

  protected typeLabel(type: string): string {
    return (this.i18n.text().settings.types as Record<string, string>)[type] ?? type;
  }

  protected channelLabel(channel: NotificationChannel): string {
    return channel === 'IN_APP' ? this.i18n.text().settings.channelApp : this.i18n.text().settings.channelEmail;
  }

  protected async save(event: Event): Promise<void> {
    event.preventDefault();
    const current = this.preferences();
    // Bloqueia reenvio enquanto a gravação anterior não terminou.
    if (this.pending() || !current) return;

    this.pending.set(true);
    this.saved.set(false);
    try {
      this.preferences.set(await saveNotificationPreferences(current));
      this.saved.set(true);
    } catch (error) {
      this.toasts.show(this.message(error instanceof ApiError ? error.code : 'UNKNOWN'));
    } finally {
      this.pending.set(false);
    }
  }

  /** Texto para um código de erro. Código sem tradução cai na mensagem genérica. */
  protected message(code: string): string {
    const feedback = this.i18n.text().feedback as Record<string, string>;
    return feedback[code] ?? feedback['UNKNOWN'];
  }
}
