import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { describe, expect, it } from 'vitest';

import { provideI18n } from '../../core/i18n/i18n.providers/i18n.providers';
import { PagePath } from './page-path';

describe('PagePath', () => {
  function render(back: string | null) {
    TestBed.configureTestingModule({ imports: [PagePath], providers: [provideI18n(), provideRouter([])] });
    const fixture = TestBed.createComponent(PagePath);
    fixture.componentRef.setInput('crumbs', [
      { label: 'Início', link: '/inicio' },
      { label: 'Configurações' },
    ]);
    fixture.componentRef.setInput('back', back);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('mostra o caminho com a tela atual marcada', () => {
    const el = render(null);
    const items = el.querySelectorAll('li');

    expect(items).toHaveLength(2);
    expect(items[0].querySelector('a')?.getAttribute('href')).toBe('/inicio');
    expect(items[1].querySelector('[aria-current="page"]')?.textContent).toContain('Configurações');
  });

  it('sem back não mostra o botão de voltar', () => {
    expect(render(null).querySelector('a.back')).toBeNull();
  });

  it('com back mostra o botão de voltar só com ícone e rótulo acessível', () => {
    const back = render('/inicio').querySelector<HTMLAnchorElement>('a.back');

    expect(back).not.toBeNull();
    expect(back?.querySelector('svg')).not.toBeNull();
    expect(back?.textContent?.trim()).toBe('');
    expect(back?.getAttribute('aria-label')).toBeTruthy();
    expect(back?.getAttribute('data-tip')).toBe(back?.getAttribute('aria-label'));
  });
});
