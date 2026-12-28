import { EnvironmentProviders, isDevMode } from '@angular/core';
import { provideTransloco } from '@jsverse/transloco';

import { LocalesLoader } from '../locales.loader/locales.loader';
import { DEFAULT_LANGUAGE, readStoredLanguage } from '../i18n.service/i18n.service';
import { languages } from '../translations/translations';

/** Configura o Transloco com os idiomas de `translations.ts`. Usado pelo app e pelos testes. */
export function provideI18n(): EnvironmentProviders[] {
  return provideTransloco({
    config: {
      availableLangs: languages,
      defaultLang: readStoredLanguage(),
      fallbackLang: DEFAULT_LANGUAGE,
      prodMode: !isDevMode(),
    },
    loader: LocalesLoader,
  });
}
