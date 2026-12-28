import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { beforeEach, describe, expect, it } from 'vitest';

import { provideI18n } from '../../core/i18n/i18n.providers/i18n.providers';
import { ThemeService } from '../../core/theme/theme';
import { ShellStatus } from '../../core/shell-status/shell-status';
import { Plan } from '../../core/plan/plan';
import { PrivateHeader } from './private-header';

describe('PrivateHeader', () => {
  beforeEach(() => {
    document.documentElement.removeAttribute('data-theme');
    TestBed.configureTestingModule({ imports: [PrivateHeader], providers: [provideI18n(), provideRouter([])] });
  });

  function render(inputs: { showTheme?: boolean; sparkBalance?: number } = {}) {
    if (inputs.sparkBalance !== undefined) TestBed.inject(ShellStatus).sparkBalance.set(inputs.sparkBalance);
    const fixture = TestBed.createComponent(PrivateHeader);
    if (inputs.showTheme !== undefined) fixture.componentRef.setInput('showTheme', inputs.showTheme);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('mostra novo grupo, spark, loja, notificações e perfil, nessa ordem', () => {
    const el = render();
    const controls = Array.from(el.querySelectorAll<HTMLElement>('.actions > .button, .actions > button, .actions > .account > button'));
    const tips = controls.map((control) => control.getAttribute('data-tip') ?? control.textContent?.trim());

    expect(controls).toHaveLength(5);
    expect(controls[0].getAttribute('href')).toBe('/bem-vindo');
    expect(controls[1].classList).toContain('spark');
    expect(controls[2].getAttribute('data-tip')).toBeTruthy();
    expect(controls[3].getAttribute('data-tip')).toBeTruthy();
    expect(controls[4].getAttribute('data-tip')).toBeTruthy();
    expect(tips).toHaveLength(5);
  });

  it('o spark mostra o saldo no rótulo acessível', () => {
    const el = render({ sparkBalance: 7 });
    expect(el.querySelector('.spark span')?.textContent?.trim()).toBe('7');
  });

  it('fica escuro por padrão e claro só quando o tema claro está escolhido', () => {
    const el = render();
    expect(el.querySelector('.private-header')?.classList).not.toContain('is-light');

    TestBed.inject(ThemeService).set('light');
    const lightEl = render();
    expect(lightEl.querySelector('.private-header')?.classList).toContain('is-light');
  });

  it('sem alternador (tela inicial), o cabeçalho segue escuro mesmo com tema claro', () => {
    TestBed.inject(ThemeService).set('light');
    const el = render({ showTheme: false });

    expect(el.querySelector('.private-header')?.classList).not.toContain('is-light');
    expect(el.querySelector('app-theme-toggle')).toBeNull();
  });

  it('com o limite do plano usado, o botão de novo grupo abre os planos em vez de criar', () => {
    const fixture = TestBed.createComponent(PrivateHeader);
    fixture.detectChanges();
    TestBed.inject(Plan).status.set({ planKey: 'GRATIS', createdGroups: 2, createdLimit: 2, totalGroups: 2, totalLimit: 5 });
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;

    const button = el.querySelector<HTMLButtonElement>('.new-group button');
    expect(el.querySelector('a[href="/bem-vindo"]')).toBeNull();
    expect(button?.getAttribute('aria-disabled')).toBe('true');
    expect(el.querySelector('#new-group-limit')?.textContent).toContain('2');

    button?.click();
    fixture.detectChanges();
    expect(el.querySelector('app-plans-dialog [role="dialog"]')).not.toBeNull();
  });

  it('abaixo do limite, o botão de novo grupo segue para a criação', () => {
    const fixture = TestBed.createComponent(PrivateHeader);
    fixture.detectChanges();
    TestBed.inject(Plan).status.set({ planKey: 'GRATIS', createdGroups: 1, createdLimit: 2, totalGroups: 1, totalLimit: 5 });
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).querySelector('a[href="/bem-vindo"]')).not.toBeNull();
  });
});
