import { Component, inject, signal } from '@angular/core';

import { Account } from '../../../core/account/account';
import { ApiError } from '../../../core/api/api';
import { I18n } from '../../../core/i18n/i18n.service/i18n.service';
import { Toasts } from '../../../core/toast/toast';
import { PagePath } from '../../../layout/page-path/page-path';

/** Nome: de 2 a 60 caracteres, como o backend aceita. */
const NAME_MIN = 2;
const NAME_MAX = 60;
/** Foto: os mesmos tipos e limite que o backend aceita (2 MB). Checa aqui antes de enviar. */
const AVATAR_TYPES = ['image/jpeg', 'image/png', 'image/webp'];
const AVATAR_MAX_BYTES = 2 * 1024 * 1024;

/** Perfil da própria pessoa: nome editável, foto e dados da conta. Mesmo modelo de página das configurações. */
@Component({
  selector: 'app-profile',
  imports: [PagePath],
  templateUrl: './profile.html',
  styleUrl: './profile.css',
})
export class Profile {
  protected readonly i18n = inject(I18n);
  private readonly account = inject(Account);
  private readonly toasts = inject(Toasts);

  protected readonly me = this.account.info;
  protected readonly avatarUrl = this.account.avatarUrl;
  protected readonly nameMin = NAME_MIN;
  protected readonly nameMax = NAME_MAX;
  protected readonly loading = signal(true);
  protected readonly errorCode = signal<string | null>(null);

  /** Valor do campo de nome. Começa com o nome salvo e muda ao digitar. */
  protected readonly name = signal('');
  protected readonly nameError = signal<string | null>(null);
  protected readonly nameSaving = signal(false);
  protected readonly nameSaved = signal(false);
  protected readonly photoBusy = signal(false);

  constructor() {
    void this.load();
  }

  protected async load(): Promise<void> {
    this.loading.set(true);
    this.errorCode.set(null);
    try {
      const info = await this.account.load();
      this.name.set(info.displayName);
    } catch (error) {
      this.errorCode.set(error instanceof ApiError ? error.code : 'UNKNOWN');
    } finally {
      this.loading.set(false);
    }
  }

  protected onName(event: Event): void {
    this.name.set((event.target as HTMLInputElement).value);
    this.nameSaved.set(false);
    this.nameError.set(null);
  }

  protected async saveName(event: Event): Promise<void> {
    event.preventDefault();
    if (this.nameSaving()) return;
    const value = this.name().trim();
    if (value.length < NAME_MIN || value.length > NAME_MAX) {
      this.nameError.set(this.i18n.text().profile.nameInvalid);
      return;
    }
    this.nameSaving.set(true);
    try {
      await this.account.rename(value);
      this.name.set(value);
      this.nameSaved.set(true);
    } catch (error) {
      this.toasts.show(this.message(error instanceof ApiError ? error.code : 'UNKNOWN'));
    } finally {
      this.nameSaving.set(false);
    }
  }

  /** Escolheu um arquivo: confere tipo e tamanho antes de enviar. */
  protected async onPhoto(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    // Limpa o campo para escolher o mesmo arquivo de novo depois de um erro.
    input.value = '';
    if (!file || this.photoBusy()) return;
    const t = this.i18n.text().profile;
    if (!AVATAR_TYPES.includes(file.type)) {
      this.toasts.show(t.photoTypeInvalid);
      return;
    }
    if (file.size > AVATAR_MAX_BYTES) {
      this.toasts.show(t.photoTooLarge);
      return;
    }
    this.photoBusy.set(true);
    try {
      await this.account.uploadAvatar(file);
      this.toasts.show(t.photoSaved, 'info');
    } catch (error) {
      this.toasts.show(this.message(error instanceof ApiError ? error.code : 'UNKNOWN'));
    } finally {
      this.photoBusy.set(false);
    }
  }

  protected async removePhoto(): Promise<void> {
    if (this.photoBusy()) return;
    this.photoBusy.set(true);
    try {
      await this.account.removeAvatar();
      this.toasts.show(this.i18n.text().profile.photoRemoved, 'info');
    } catch (error) {
      this.toasts.show(this.message(error instanceof ApiError ? error.code : 'UNKNOWN'));
    } finally {
      this.photoBusy.set(false);
    }
  }

  protected memberSince(createdAt: string): string {
    return new Intl.DateTimeFormat(this.i18n.language(), { dateStyle: 'long' }).format(new Date(createdAt));
  }

  protected initial(name: string): string {
    return name.trim().charAt(0).toUpperCase() || '?';
  }

  /** Texto para um código de erro. Código sem tradução cai na mensagem genérica. */
  private message(code: string): string {
    const feedback = this.i18n.text().feedback as Record<string, string>;
    return feedback[code] ?? feedback['UNKNOWN'];
  }
}
