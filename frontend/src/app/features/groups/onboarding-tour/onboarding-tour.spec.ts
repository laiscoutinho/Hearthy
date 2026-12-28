import { ComponentFixture, TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';

import { provideI18n } from '../../../core/i18n/i18n.providers/i18n.providers';
import { OnboardingTour, TourStep } from './onboarding-tour';

const STEPS: TourStep[] = [
  { key: 'welcome', target: null },
  { key: 'newGroup', target: 'new-group' },
  { key: 'done', target: null },
];

describe('OnboardingTour', () => {
  let fixture: ComponentFixture<OnboardingTour>;
  let page: HTMLElement;

  const button = (label: string) =>
    [...page.querySelectorAll<HTMLButtonElement>('button')].find((el) => el.textContent?.trim() === label)!;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideI18n()] });
    const anchor = document.createElement('a');
    anchor.setAttribute('data-tour', 'new-group');
    // O ambiente de teste não rola a página; o componente só precisa que a chamada não falhe.
    anchor.scrollIntoView = () => {};
    document.body.appendChild(anchor);
    fixture = TestBed.createComponent(OnboardingTour);
    fixture.componentRef.setInput('steps', STEPS);
    fixture.detectChanges();
    page = fixture.nativeElement;
  });

  afterEach(() => {
    document.querySelectorAll('[data-tour]').forEach((el) => el.remove());
  });

  it('começa no primeiro passo, sem alvo: a tela inteira fica escurecida', () => {
    expect(page.querySelector('h2')?.textContent).toContain('Welcome to Hearthy');
    expect(page.querySelector('.spot')).toBeNull();
    expect(page.querySelector('.veil.is-full')).not.toBeNull();
  });

  it('avança, volta e mostra o alvo do passo com o destaque', () => {
    button('Next').click();
    fixture.detectChanges();

    expect(page.querySelector('h2')?.textContent).toContain('New group');
    expect(page.querySelector('.spot')).not.toBeNull();
    expect(button('Back')).toBeDefined();

    button('Back').click();
    fixture.detectChanges();
    expect(page.querySelector('h2')?.textContent).toContain('Welcome to Hearthy');
  });

  it('no último passo o botão vira Finish e emite finished', () => {
    let finished = 0;
    fixture.componentInstance.finished.subscribe(() => finished++);
    button('Next').click();
    button('Next').click();
    fixture.detectChanges();

    expect(button('Finish')).toBeDefined();
    button('Finish').click();
    expect(finished).toBe(1);
  });

  it('pular e o X emitem dismissed', () => {
    let dismissed = 0;
    fixture.componentInstance.dismissed.subscribe(() => dismissed++);

    button('Skip').click();
    page.querySelector<HTMLButtonElement>('button[aria-label="Close"]')!.click();

    expect(dismissed).toBe(2);
  });
});
