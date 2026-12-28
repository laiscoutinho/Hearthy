import { appConfig } from '../config/app-config';

// Vêm do .env (FRONT_LINK_*). Vazio aparece como "em breve" no rodapé.
export const siteLinks = {
  coutinhoLabs: appConfig.linkCoutinhoLabs,
  /** URL de formulário ou "mailto:..." */
  feedback: appConfig.linkFeedback,
};
