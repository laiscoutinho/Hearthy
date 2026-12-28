import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';

import { ApiError } from '../../../core/api/api';
import { InvitePreview, joinInvite, previewInvite } from '../groups/groups';
import { I18n } from '../../../core/i18n/i18n.service/i18n.service';
import { Translation } from '../../../core/i18n/translations/translations';
import { PagePath } from '../../../layout/page-path/page-path';

type InviteStatus = 'loading' | 'preview' | 'joined' | 'failed';

/** Códigos de erro do convite que têm texto próprio. Os demais usam a mensagem geral de `feedback`. */
const INVITE_MESSAGE_KEYS: Record<string, keyof Translation['invite']> = {
  INVITE_NOT_FOUND: 'notFound',
  INVITE_EXPIRED: 'expired',
  ALREADY_MEMBER: 'alreadyMember',
  INVITE_OTHER_EMAIL: 'wrongEmail',
  GROUP_FULL: 'full',
  GROUP_LIMIT_REACHED: 'limit',
};

/** Erros que impedem a entrada: a tela mostra o aviso e só deixa voltar ao início. */
const BLOCKING_CODES = new Set(['ALREADY_MEMBER', 'INVITE_OTHER_EMAIL', 'GROUP_FULL', 'GROUP_LIMIT_REACHED']);

/** Convite (/convite/:token). Mostra o grupo e deixa a pessoa entrar direto, sem aprovação. */
@Component({
  selector: 'app-invite',
  imports: [RouterLink, PagePath],
  templateUrl: './invite.html',
  styleUrl: '../../../shared/auth-form/auth-form.css',
})
export class Invite implements OnInit {
  protected readonly i18n = inject(I18n);
  private readonly route = inject(ActivatedRoute);

  private token = '';
  protected readonly status = signal<InviteStatus>('loading');
  protected readonly preview = signal<InvitePreview | null>(null);
  /** Código do erro que encerra a tela (status `failed`). */
  protected readonly errorCode = signal<string | null>(null);
  /** Código do erro da entrada. A tela continua no convite, mostrando o aviso. */
  protected readonly actionCode = signal<string | null>(null);
  /** Sem sessão: a tela oferece entrar, porque o convite exige conta com e-mail verificado. */
  protected readonly needsSignIn = signal(false);
  protected readonly pending = signal(false);
  protected readonly blocked = computed(() => {
    const code = this.actionCode();
    return code !== null && BLOCKING_CODES.has(code);
  });
  protected readonly expiresText = computed(() => {
    const preview = this.preview();
    if (!preview) return '';
    const date = new Intl.DateTimeFormat(this.i18n.language(), {
      dateStyle: 'long',
      timeStyle: 'short',
    }).format(new Date(preview.expiresAt));
    return this.i18n.format('invite.expires', { date });
  });

  ngOnInit(): void {
    this.token = this.route.snapshot.paramMap.get('token') ?? '';
    void this.loadPreview();
  }

  protected kindText(kind: InvitePreview['kind']): string {
    const t = this.i18n.text().home;
    return kind === 'COUPLE' ? t.kindCouple : t.kindFriends;
  }

  /** Texto do erro, no idioma atual. */
  protected messageFor(code: string): string {
    const t = this.i18n.text();
    const key = INVITE_MESSAGE_KEYS[code];
    if (key) return t.invite[key];
    return (t.feedback as Record<string, string>)[code] ?? t.feedback.UNKNOWN;
  }

  protected async join(): Promise<void> {
    if (this.pending()) return;
    this.pending.set(true);
    this.actionCode.set(null);
    try {
      await joinInvite(this.token);
      this.status.set('joined');
    } catch (error) {
      const code = this.codeOf(error);
      if (code === 'INVITE_NOT_FOUND' || code === 'INVITE_EXPIRED') {
        this.fail(error);
      } else {
        this.needsSignIn.set(this.isUnauthorized(error));
        this.actionCode.set(code);
      }
    } finally {
      this.pending.set(false);
    }
  }

  private async loadPreview(): Promise<void> {
    this.status.set('loading');
    this.errorCode.set(null);
    try {
      this.preview.set(await previewInvite(this.token));
      this.status.set('preview');
    } catch (error) {
      this.fail(error);
    }
  }

  private fail(error: unknown): void {
    this.needsSignIn.set(this.isUnauthorized(error));
    this.errorCode.set(this.codeOf(error));
    this.status.set('failed');
  }

  private codeOf(error: unknown): string {
    return error instanceof ApiError ? error.code : 'UNKNOWN';
  }

  private isUnauthorized(error: unknown): boolean {
    return error instanceof ApiError && error.status === 401;
  }
}
