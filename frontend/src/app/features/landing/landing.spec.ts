import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { provideI18n } from '../../core/i18n/i18n.providers/i18n.providers';
import { Landing } from './landing';

describe('Landing', () => {
  let fixture: ComponentFixture<Landing>;
  let page: HTMLElement;

  const query = <T extends Element = HTMLElement>(selector: string) => page.querySelector<T>(selector)!;

  beforeEach(async () => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideI18n(), provideRouter([])] });
    fixture = TestBed.createComponent(Landing);
    await fixture.whenStable();
    page = fixture.nativeElement;
  });

  it('começa em inglês', () => {
    expect(query('h1').textContent).toContain('Gather the people you love');
    expect(document.documentElement.lang).toBe('en');
  });

  it('não tem formulário de lista de espera', () => {
    expect(page.querySelector('form')).toBeNull();
    expect(page.querySelector('#waitlist')).toBeNull();
  });

  it('organiza o que vai ter dentro em quatro grupos', () => {
    expect(page.querySelectorAll('#inside .group')).toHaveLength(4);
  });

  it('dá nomes temáticos aos planos', () => {
    const names = [...page.querySelectorAll('.plan h3')].map((h) => h.textContent?.trim());
    expect(names).toEqual(['Free', 'Flame', 'Bonfire']);
  });

  it('o botão de entrar leva para a página de entrada', () => {
    expect(query<HTMLAnchorElement>('.hero .button').getAttribute('href')).toContain('/entrar');
  });

  it('mostra o plano recomendado em destaque', () => {
    expect(page.querySelectorAll('.plan.featured')).toHaveLength(1);
    expect(page.querySelector('.plan.featured h3')?.textContent?.trim()).toBe('Flame');
  });
});
