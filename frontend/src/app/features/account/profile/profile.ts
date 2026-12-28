import { Component, inject, signal } from '@angular/core';

import { ApiError, apiRequest } from '../../../core/api/api';
import { I18n } from '../../../core/i18n/i18n.service/i18n.service';
import { PagePath } from '../../../layout/page-path/page-path';

interface Me {
  displayName: string;
  email: string;
  emailVerified: boolean;
  createdAt: string;
}

/** Perfil da própria pessoa: lê `GET /v1/me`. Rota privada. */
@Component({
  selector: 'app-profile',
  imports: [PagePath],
  templateUrl: './profile.html',
  styleUrl: './profile.css',
})
export class Profile {
  protected readonly i18n = inject(I18n);

  protected readonly me = signal<Me | null>(null);
  protected readonly loading = signal(true);
  protected readonly errorCode = signal<string | null>(null);

  constructor() {
    void this.load();
  }

  protected async load(): Promise<void> {
    this.loading.set(true);
    this.errorCode.set(null);
    try {
      this.me.set((await (await apiRequest('GET', '/me')).json()) as Me);
    } catch (error) {
      this.errorCode.set(error instanceof ApiError ? error.code : 'UNKNOWN');
    } finally {
      this.loading.set(false);
    }
  }

  protected memberSince(createdAt: string): string {
    return new Intl.DateTimeFormat(this.i18n.language(), { dateStyle: 'long' }).format(new Date(createdAt));
  }

  protected initial(name: string): string {
    return name.trim().charAt(0).toUpperCase() || '?';
  }
}
