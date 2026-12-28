import { Injectable } from '@angular/core';
import { Translation as TranslocoData, TranslocoLoader } from '@jsverse/transloco';
import { Observable, of } from 'rxjs';

import { Language, locales } from '../translations/translations';

/** Os idiomas já vêm no bundle, então a troca é imediata e não espera a rede. */
@Injectable({ providedIn: 'root' })
export class LocalesLoader implements TranslocoLoader {
  getTranslation(lang: string): Observable<TranslocoData> {
    return of((locales[lang as Language] ?? locales.en) as TranslocoData);
  }
}
