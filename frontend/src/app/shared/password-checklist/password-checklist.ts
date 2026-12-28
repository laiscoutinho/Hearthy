import { Component, computed, inject, input } from '@angular/core';

import { I18n } from '../../core/i18n/i18n.service/i18n.service';
import { PASSWORD_RULES, PasswordRule, passwordRules, unmetPasswordRules } from '../../core/password/password-rules';

const RULE_KEYS: Record<PasswordRule, string> = {
  length: 'ruleLength',
  letter: 'ruleLetter',
  digit: 'ruleDigit',
  special: 'ruleSpecial',
  sequence: 'ruleSequence',
};

/**
 * Checklist das regras da senha. Atualiza enquanto a pessoa digita: cada regra cumprida ganha a marca,
 * e o resumo diz quantas ainda faltam.
 */
@Component({
  selector: 'app-password-checklist',
  templateUrl: './password-checklist.html',
  styleUrl: './password-checklist.css',
})
export class PasswordChecklist {
  protected readonly i18n = inject(I18n);

  /** Senha digitada no campo. */
  readonly password = input.required<string>();

  protected readonly met = computed(() => passwordRules(this.password()));
  protected readonly missing = computed(() => unmetPasswordRules(this.password()).length);
  protected readonly rules = PASSWORD_RULES;

  protected label(rule: PasswordRule): string {
    return (this.i18n.text().auth as Record<string, string>)[RULE_KEYS[rule]];
  }
}
