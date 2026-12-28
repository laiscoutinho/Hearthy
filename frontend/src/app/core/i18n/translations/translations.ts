// Textos em rascunho, aguardando revisão (docs/pendencias.md).
// Nomes de produto e moeda (Hearthy, Spark) não são traduzidos.
// Cada idioma é um arquivo JSON em ./locales. Para acrescentar um idioma:
// crie o arquivo, importe-o aqui e inclua o código em `languages`.
import en from '../locales/en.json';
import es from '../locales/es.json';
import ptBR from '../locales/pt-BR.json';

export type Translation = typeof en;

export const locales = {
  en,
  'pt-BR': ptBR,
  es,
} satisfies Record<string, Translation>;

export type Language = keyof typeof locales;

export const languages = Object.keys(locales) as Language[];
