import { Component, input } from '@angular/core';

let nextId = 0;

/** Bandeiras em SVG, desenhadas à mão para não depender de imagens externas. */
@Component({
  selector: 'app-flag',
  template: `
    @if (code() === 'es') {
      <svg viewBox="0 0 60 42" preserveAspectRatio="xMidYMid slice" aria-hidden="true" focusable="false">
        <rect width="60" height="42" fill="#AA151B" />
        <rect y="10.5" width="60" height="21" fill="#F1BF00" />
      </svg>
    } @else if (code() === 'br') {
      <svg viewBox="0 0 60 42" preserveAspectRatio="xMidYMid slice" aria-hidden="true" focusable="false">
        <rect width="60" height="42" fill="#009C3B" />
        <path d="M30 5 55 21 30 37 5 21Z" fill="#FFDF00" />
        <circle cx="30" cy="21" r="9" fill="#002776" />
      </svg>
    } @else {
      <svg viewBox="0 0 60 42" preserveAspectRatio="xMidYMid slice" aria-hidden="true" focusable="false">
        <defs>
          <pattern [attr.id]="uid + '-stars'" width="4.4" height="3.9" patternUnits="userSpaceOnUse">
            <circle cx="2.2" cy="1.95" r="0.7" fill="#FFFFFF" />
          </pattern>
        </defs>
        <rect width="60" height="42" fill="#FFFFFF" />
        <g fill="#B22234">
          <rect y="0" width="60" height="3.23" />
          <rect y="6.46" width="60" height="3.23" />
          <rect y="12.92" width="60" height="3.23" />
          <rect y="19.38" width="60" height="3.23" />
          <rect y="25.85" width="60" height="3.23" />
          <rect y="32.31" width="60" height="3.23" />
          <rect y="38.77" width="60" height="3.23" />
        </g>
        <rect width="26" height="22.6" fill="#3C3B6E" />
        <rect width="26" height="22.6" [attr.fill]="'url(#' + uid + '-stars)'" />
      </svg>
    }
  `,
  host: { class: 'flag', 'aria-hidden': 'true' },
  styles: [
    `:host { display: inline-block; flex: none; width: 1.5rem; height: 1.5rem; overflow: hidden;
      border-radius: 50%; box-shadow: 0 0 0 1px rgb(11 11 11 / 15%); }
    svg { display: block; width: 100%; height: 100%; }`,
  ],
})
export class Flag {
  readonly code = input.required<'br' | 'us' | 'es'>();
  protected readonly uid = `flag-${nextId++}`;
}
