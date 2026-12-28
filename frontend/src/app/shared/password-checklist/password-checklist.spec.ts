import { ComponentFixture, TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it } from 'vitest';

import { provideI18n } from '../../core/i18n/i18n.providers/i18n.providers';
import { PasswordChecklist } from './password-checklist';

describe('PasswordChecklist', () => {
  let fixture: ComponentFixture<PasswordChecklist>;
  let page: HTMLElement;

  const items = () => Array.from(page.querySelectorAll<HTMLLIElement>('li'));

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideI18n()] });
    fixture = TestBed.createComponent(PasswordChecklist);
    fixture.componentRef.setInput('password', '');
    await fixture.whenStable();
    page = fixture.nativeElement;
  });

  it('mostra as cinco regras; com senha vazia só a de sequência já vale (não há sequência a quebrar)', () => {
    expect(items()).toHaveLength(5);
    expect(items().map((item) => item.classList.contains('is-met'))).toEqual([false, false, false, false, true]);
    expect(page.querySelector('[role="status"]')?.textContent).toContain('4');
  });

  it('marca cada regra que a senha já cumpre e atualiza o resumo', async () => {
    fixture.componentRef.setInput('password', 'a1!b2c');
    await fixture.whenStable();

    expect(items().every((item) => item.classList.contains('is-met'))).toBe(true);
    expect(page.querySelector('[role="status"]')?.textContent).toContain('meets all the rules');
  });

  it('conta só as regras que faltam', async () => {
    fixture.componentRef.setInput('password', 'abcdef');
    await fixture.whenStable();

    expect(items().map((item) => item.classList.contains('is-met'))).toEqual([true, true, false, false, false]);
    expect(page.querySelector('[role="status"]')?.textContent).toContain('3');
  });
});
