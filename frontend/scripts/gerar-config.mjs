// Gera src/app/core/config/app-config.ts a partir das variáveis FRONT_* do .env da raiz.
// Ordem de leitura: variáveis de ambiente do processo (Docker, hospedagem) e, por último, o .env da raiz.
// Só as variáveis [FRONT] entram aqui. O arquivo gerado é ignorado pelo git.
import { readFileSync, existsSync, mkdirSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const envFile = resolve(here, '../../.env');
const output = resolve(here, '../src/app/core/config/app-config.ts');

function readEnvFile(path) {
  if (!existsSync(path)) return {};
  const values = {};
  for (const raw of readFileSync(path, 'utf8').split('\n')) {
    const line = raw.trim();
    if (!line || line.startsWith('#')) continue;
    const eq = line.indexOf('=');
    if (eq < 0) continue;
    values[line.slice(0, eq).trim()] = line.slice(eq + 1).trim();
  }
  return values;
}

const fromFile = readEnvFile(envFile);
const read = (name, required = true) => {
  const value = process.env[name] ?? fromFile[name] ?? '';
  if (required && value === '') {
    throw new Error(`Variável ${name} não definida. Coloque no .env da raiz ou no ambiente de build.`);
  }
  return value;
};

const port = read('FRONT_API_LOCAL_PORT');
if (!/^\d+$/.test(port)) throw new Error('FRONT_API_LOCAL_PORT precisa ser um número.');

const config = {
  apiLocalPort: Number(port),
  apiProdUrl: read('FRONT_API_PROD_URL'),
  linkCoutinhoLabs: read('FRONT_LINK_COUTINHOLABS', false),
  linkFeedback: read('FRONT_LINK_FEEDBACK', false),
};

mkdirSync(dirname(output), { recursive: true });
writeFileSync(
  output,
  `// Gerado por scripts/gerar-config.mjs. Não editar: altere as variáveis FRONT_* no .env da raiz.
export const appConfig = ${JSON.stringify(config, null, 2)} as const;
`,
);
console.log(`Configuração do frontend gerada em ${output}`);
