import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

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
  imports: [RouterLink, PagePath],
  templateUrl: './settings.html',
  styleUrl: './settings.css',
})
export class Settings {
  protected readonly i18n = inject(I18n);
  private readonly toasts = inject(Toasts);

  /** Idiomas fixos e, por último, "seguir o dispositivo". */
  protected readonly languageOptions: readonly LanguagePreference[] = [...languages, SYSTEM_PREFERENCE];
  protected readonly types = SHOWN_TYPES;
  protected readonly channels = CHANNELS;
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

  /** Troca na hora: o cookie guarda a escolha e a tela inteira muda de idioma. */
  protected chooseLanguage(option: LanguagePreference): void {
    this.i18n.choose(option);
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
