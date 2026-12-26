import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { Landing } from './landing';

describe('Landing', () => {
  let fixture: ComponentFixture<Landing>;
  let page: HTMLElement;

  const query = <T extends Element = HTMLElement>(selector: string) => page.querySelector<T>(selector)!;

  async function submit(email: string) {
    query<HTMLInputElement>('#email').value = email;
    query<HTMLButtonElement>('form button').click();
    await fixture.whenStable();
  }

  beforeEach(async () => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    fixture = TestBed.createComponent(Landing);
    await fixture.whenStable();
    page = fixture.nativeElement;
  });

  it('começa em inglês', () => {
    expect(query('h1').textContent).toContain('already know');
    expect(document.documentElement.lang).toBe('en');
  });

  it('recusa e-mail inválido', async () => {
    await submit('sem-arroba');

    expect(query('#waitlist-message').textContent).toContain('valid email');
    expect(query('#email').getAttribute('aria-invalid')).toBe('true');
  });

  it('avisa que o e-mail não foi salvo, porque a lista não tem destino', async () => {
    await submit('pessoa@example.com');

    expect(query('#waitlist-message').textContent).toContain('was not saved or sent');
  });
});
