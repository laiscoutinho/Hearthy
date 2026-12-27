import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';

import { ApiError } from '../core/api';
import { verifyEmail } from '../core/auth';
import { I18n } from '../i18n/i18n.service';

type VerifyState = 'pending' | 'done' | 'failed';

/** Tela do link enviado por e-mail (/verificar-email?token=...). Confirma uma única vez. */
@Component({
  selector: 'app-verify-email',
  imports: [RouterLink],
  templateUrl: './verify-email.html',
  styleUrl: './auth.css',
})
export class VerifyEmail implements OnInit {
  protected readonly i18n = inject(I18n);
  private readonly route = inject(ActivatedRoute);

  protected readonly state = signal<VerifyState>('pending');
  protected readonly errorCode = signal<string | null>(null);

  ngOnInit(): void {
    const token = this.route.snapshot.queryParamMap.get('token') ?? '';
    if (!token) {
      this.state.set('failed');
      this.errorCode.set('TOKEN_INVALID');
      return;
    }
    verifyEmail(token)
      .then(() => this.state.set('done'))
      .catch((error: unknown) => {
        this.errorCode.set(error instanceof ApiError ? error.code : 'UNKNOWN');
        this.state.set('failed');
      });
  }
}
