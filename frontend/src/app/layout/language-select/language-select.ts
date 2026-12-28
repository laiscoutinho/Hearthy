import {
  AfterViewInit,
  Component,
  ElementRef,
  HostListener,
  Injector,
  afterNextRender,
  computed,
  inject,
  signal,
  viewChild,
  viewChildren,
} from '@angular/core';

import { I18n } from '../../core/i18n/i18n.service/i18n.service';
import { Language } from '../../core/i18n/translations/translations';
import { Flag } from '../flag/flag';

/** Nomes ficam no próprio idioma, como em qualquer seletor de idioma. */
const options: { code: Language; label: string; flag: 'br' | 'us' | 'es' }[] = [
  { code: 'pt-BR', label: 'Português (Brasil)', flag: 'br' },
  { code: 'en', label: 'English (United States)', flag: 'us' },
  { code: 'es', label: 'Español', flag: 'es' },
];

@Component({
  selector: 'app-language-select',
  imports: [Flag],
  templateUrl: './language-select.html',
  styleUrl: './language-select.css',
  host: { class: 'language-select' },
})
export class LanguageSelect {
  protected readonly i18n = inject(I18n);
  private readonly injector = inject(Injector);
  private readonly host = inject(ElementRef).nativeElement as HTMLElement;

  protected readonly options = options;
  protected readonly open = signal(false);
  protected readonly current = computed(() => options.find((o) => o.code === this.i18n.language())!);

  private readonly trigger = viewChild.required<ElementRef<HTMLButtonElement>>('trigger');
  private readonly items = viewChildren<ElementRef<HTMLLIElement>>('option');

  protected toggle(): void {
    if (this.open()) {
      this.close();
    } else {
      this.show();
    }
  }

  protected show(focusIndex?: number): void {
    this.open.set(true);
    // Só depois de desenhar a lista é que dá para mover o foco para uma opção.
    afterNextRender(
      () => {
        const current = options.findIndex((o) => o.code === this.i18n.language());
        this.focusItem(focusIndex ?? current);
      },
      { injector: this.injector },
    );
  }

  protected close(returnFocus = false): void {
    this.open.set(false);
    if (returnFocus) {
      this.trigger().nativeElement.focus();
    }
  }

  protected select(code: Language): void {
    this.i18n.use(code);
    this.close(true);
  }

  protected onTriggerKey(event: KeyboardEvent): void {
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault();
      this.show(event.key === 'ArrowDown' ? undefined : options.length - 1);
    }
  }

  protected onItemKey(event: KeyboardEvent, index: number): void {
    const last = options.length - 1;
    switch (event.key) {
      case 'ArrowDown':
        event.preventDefault();
        this.focusItem(index === last ? 0 : index + 1);
        break;
      case 'ArrowUp':
        event.preventDefault();
        this.focusItem(index === 0 ? last : index - 1);
        break;
      case 'Home':
        event.preventDefault();
        this.focusItem(0);
        break;
      case 'End':
        event.preventDefault();
        this.focusItem(last);
        break;
      case 'Enter':
      case ' ':
        event.preventDefault();
        this.select(options[index].code);
        break;
      case 'Escape':
        event.preventDefault();
        this.close(true);
        break;
      case 'Tab':
        this.close();
        break;
    }
  }

  /** Clique fora da escolha fecha a lista. */
  @HostListener('document:click', ['$event.target'])
  protected onDocumentClick(target: EventTarget | null): void {
    if (this.open() && target instanceof Node && !this.host.contains(target)) {
      this.close();
    }
  }

  private focusItem(index: number): void {
    this.items()[index]?.nativeElement.focus();
  }
}
