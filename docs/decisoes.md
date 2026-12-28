# Hearthy: decisões tomadas

> Decisões já respondidas em [pendencias.md](pendencias.md). Quando uma decisão mudar, atualize este arquivo e o contexto do projeto. Os números entre parênteses são os da lista original de pendências, para rastrear a origem.

## Técnicas

- **Backup (Técnicas 1):** tempo de restauração de até 4 horas.
- **Infraestrutura (Técnicas 2):** back-end e front-end em contêineres separados, orquestrados juntos. O banco fica na AWS. Grafana e Prometheus seguem a mesma linha de contêineres.

## Produto

- **Onboarding, primeira pergunta (Produto 5, parcial):** o usuário diz para que quer o app: casal ou amigos.
  - **Casal:** depois do onboarding, o app já cria um grupo pré-configurado para casal, com tom mais carinhoso.
  - **Amigos:** cria um grupo com tom mais neutro, a partir de um template.
  - Haverá um guia por funcionalidade na primeira utilização, mostrando o que é, onde se acessa e para que serve.
  - As demais perguntas do onboarding continuam em aberto (ver `pendencias.md`).
- **Nomes dos planos (Produto 8):** já definidos. Grátis, Chama e Fogueira (ver também Landing 8).
- **Ícone da moeda (Produto 9):** o logo do site, por enquanto.

## Valores

- **Ganho de Spark por ofensiva (Valores 11, parcial):** o registro diário ganha 1 Spark. Ofensivas de 7 dias, 30 dias, 3 meses, 6 meses, 1 ano e assim por diante ganham mais. Os valores exatos continuam em aberto (ver `pendencias.md`).
- **Preços dos planos (Valores 14):** os mesmos da landing, ver Landing 14.

## Jurídicas e de marca

- **Conflito de marca "Spark" (Jurídicas 21):** sem problema. Há o Apache Spark, mas o nome pode ser usado.
- **Checagem de "Hearthy" (Jurídicas 22):** já feita pela proprietária (INPI e lojas de apps).

## Ambiguidades resolvidas

- **1. Referência à seção 17 na introdução do contexto:** ignorar a inconsistência.
- **4. Arquivamento:** a pessoa pode arquivar um grupo quando quiser. Além disso, o grupo é arquivado automaticamente quando a última interação foi há 60 dias.
- **5. Datas especiais:** qualquer membro pode criar uma data especial no calendário do grupo. Fazer algo especial naquela data na aplicação tem custo em Spark.
- **8. Nome:** Hearted é o nome antigo. O nome atual é Hearthy.
- **10. Arquivos do repositório antigo:** descartar. Nada do conceito Hearted será usado.
- **11. Acessibilidade e redução de movimento:** serão construídas e padronizadas em todo o sistema.

## Landing page

- **1. Textos:** a cada construção da página, os textos em português e inglês são revisados por quem desenvolve.
- **2. Lista de espera:** removida. O acesso passa pelo botão "Entrar" (ver também Landing 9).
- **4. Endereço da Coutinho Lab's:** https://www.coutinholabs.com/ (`frontend/src/app/site-links.ts`).
- **5. Canal de feedback:** campos de formulário no próprio site. As mensagens são encaminhadas para o e-mail da proprietária, sem expor o endereço no site.
- **7. Idade mínima:** recomendação de 14 anos. A plataforma não se responsabiliza pelo uso por menores de idade.
- **8. Planos:** nomes Grátis, Chama e Fogueira. Limites de grupos de 2/5, 8/15 e 20/30 confirmados.
- **9. Entrar:** os botões levam à rota `/entrar`, sem ação por enquanto. Login e cadastro serão ligados depois que o back-end estiver pronto, junto com a integração com o banco.
- **10. Página de erro:** a tela 404 deve ser a da plataforma, não a do nginx. Ela mostra informações de diagnóstico para ajudar no suporte.
- **11. Cor fria da marca:** usada apenas em detalhes pequenos, não como cor principal.
- **12. Texto "Quando abre?":** removido. O acesso nunca esteve fechado.
- **13. Bandeiras do seletor de idioma:** bandeira dos Estados Unidos para o inglês (decisão de 26/12/2026).
- **14. Planos e preços:**
  - Cobrança mensal, cancelamento a qualquer momento e reembolso em até 7 dias.
  - Em reais: Chama R$ 18,99 e Fogueira R$ 24,99.
  - Em dólar: US$ 4,99 e US$ 9,99.
- **15. Plano em destaque:** o de maior preço, Fogueira (R$ 24,99 / US$ 9,99). Decidido por Laís em 26/12/2026.
- **16. Cor fria `#1d4f5c`:** aprovada.
- **18. Login e cadastro:** as ações dos botões Google, Entrar e Criar conta ficam para depois que o back-end estiver montado.
- **19. Fotos das telas de entrada e cadastro:** aprovadas. Cadastro usa `frontend/public/img/auth-grupo.jpeg` e entrada usa `frontend/public/img/auth-casal.jpeg`.
- **20. Página 404:** só o botão "Voltar". Se a pessoa estiver logada, volta ao menu logado. Se não, volta à tela inicial. Os textos novos foram aprovados.
- **21. Cadastro e entrada:** checkbox de aceite dos termos no cadastro e tela "Esqueci a senha". O fluxo envolve confirmação por e-mail.
- **22. Seletor de idioma:** mostra só a bandeira. O nome do idioma fica no rótulo acessível e no menu.
- **24. Tela inicial (câmera):** câmera no centro, com o anel levemente inclinado. Aprovado.
- **25. Tela inicial (fogueira):** o grupo atrás da fogueira pode ficar escondido. Cada grupo tem uma madeira embaixo, como se estivesse sendo queimada, e o fogo fica no meio.
- **27. Cabeçalho e rodapé:** rotas privadas, como `/inicio`, não mostram o cabeçalho nem o rodapé do site.
- **34. Idiomas:** português do Brasil é o padrão. Inglês e espanhol são opcionais. Nomes próprios (grupos, pessoas) não são traduzidos. A revisão dos textos é feita por quem desenvolve.
- **35. Dados de exemplo:** os dados de admin e de última atividade são mock por enquanto.
- **36. Imagem padrão do grupo:** círculo em gradiente quente-frio, com coração para casal e ícone de grupo para amigos.
- **37. Revelar o fogo:** o comportamento fica definido na tela inicial (ver abaixo).
- **38. Limite do CSS:** o orçamento de estilo do Angular passou de 8 kB para 10 kB, porque `home.css` tem cerca de 9 kB. Enxugar o CSS fica como alternativa futura.

### Tela inicial: comportamento do fogo

- O fogo fica fixo atrás do grupo central, sempre aceso, mas quase totalmente escondido por ele.
- Só aparece ao girar o anel.
- Os grupos laterais ficam menores que o central. O grupo central fica maior.
- O painel da ficha fica à direita e o painel de ações à esquerda, mais perto do anel.

## Arquitetura e segurança (26/12/2026)

- **Login com Google (revisado em 27/12/2026):** não espera a AWS. Vai ser feito agora, com o banco Neon que já está no ar. Vínculo de contas: o e-mail em minúsculas é o identificador. Cadastro por e-mail e senha e entrada com Google usando o mesmo e-mail caem na mesma conta, sem duplicar. Vínculo automático só quando o Google informa e-mail verificado (`email_verified=true`). Conta local ainda não verificada não é vinculada automaticamente, para impedir que alguém pré-cadastre o e-mail de outra pessoa e tome a conta depois. Pendente para começar: credenciais do cliente OAuth do Google (criadas pela Laís no console do Google) e o domínio de retorno.
- **Página de verificação de e-mail (27/12/2026):** fica. `/verificar-email` continua no fluxo, como a Laís pediu.
- **Provedor de SMTP (27/12/2026):** ainda não escolhido. A recomendação é Brevo (plano gratuito, sem cartão, cerca de 300 e-mails por dia). Escolher quando for criar a conta, com aprovação da Laís. Trocar depois exige só mudar a configuração SMTP.
- **Armazenamento de arquivos:** MinIO, também em local.
- **Sessão por cookie:** sim. Cookies `HttpOnly`, `Secure` e `SameSite=Strict`. O token não fica em `localStorage`. Requisições que alteram dados exigem proteção contra CSRF (cabeçalho `X-CSRF-Token`, conferência de origem). Contrato atualizado em `docs/api/openapi.yaml`.
- **Observabilidade:** faz parte da plataforma, inclusive da área de administração. Detalhes depois.
- **Área de administração:** a tela de entrada comum e um acesso de administrador separado, que leva a uma tela específica. Detalhes depois.
- **Prioridade de segurança:** a proteção contra XSS (sem HTML vindo do usuário sem tratamento, política de conteúdo), contra SQL injection (consultas sempre parametrizadas) e contra envio repetido (botão desabilitado durante o envio e idempotência no servidor) entra desde o início, não depois.
- **Branches:** trabalho só na `main` por enquanto, porque o projeto ainda não está em produção. Criar branch só quando Laís pedir.

### Identidade (decidido em 26/12/2026, sem aguardar revisão)

- **Sessão:** tokens aleatórios opacos, não JWT. Só o hash SHA-256 fica no banco. Acesso em `hearthy_session` por 15 minutos. Renovação em `hearthy_refresh` por 30 dias de inatividade, caminho `/v1/auth`, com rotação a cada uso. Reuso de um refresh antigo encerra a sessão.
- **Limite de sessões:** 5 ativas. A sexta encerra a mais antiga.
- **Bloqueio:** 5 falhas de entrada geram 423 `ACCOUNT_LOCKED` por 15 minutos. O contador zera ao bloquear e ao entrar com sucesso.
- **Enumeração (decisão da Laís):** entrada com e-mail sem conta retorna 404 `ACCOUNT_NOT_FOUND` ("Não encontramos uma conta com este e-mail"), e cadastro com e-mail já usado retorna 409 `EMAIL_TAKEN` ("Este e-mail já tem uma conta. Entre ou recupere sua senha."). Ela pediu esses avisos. Quem tenta o e-mail de outra pessoa descobre que a conta existe. Os limites de requisição por IP e por e-mail limitam essa busca. Senha errada continua 401 `INVALID_CREDENTIALS`, sem revelar nada. Um verificador Argon2 fictício iguala o tempo de resposta quando a conta não existe.
- **E-mail não verificado:** com a senha certa, retorna 403 `EMAIL_NOT_VERIFIED`. A senha já foi provada, então a mensagem não vaza nada novo.
- **Recuperação de senha:** `POST /v1/auth/forgot-password` responde sempre 202 e só envia o código se houver conta (sem revelar, ao contrário do login e do cadastro). `POST /v1/auth/reset-password` usa o mesmo mecanismo de código (6 dígitos, 30 minutos, 5 tentativas, uso único, pedido novo invalida o anterior). Ao trocar a senha: encerra todas as sessões da conta e marca o e-mail como verificado, porque quem recebeu o código provou o acesso à caixa. Limites: 20/h por IP e 3/h por e-mail no pedido; 30/15 min por IP e 10/15 min por e-mail na troca.
- **Cadastro e reenvio:** cadastro novo responde 202 e corpo vazio, e o código sai por e-mail. Cadastro com e-mail já usado responde 409 `EMAIL_TAKEN` (ver Enumeração). O reenvio responde sempre 202. O e-mail só sai quando faz sentido. Código de 6 dígitos válido por 30 minutos (antes era link de 24 horas). Reenvio invalida os códigos anteriores. Confirmação exige e-mail + código; 5 códigos errados inutilizam o código atual. Motivo: o usuário confirma digitando na própria tela, sem depender de abrir link. Falha de SMTP é registrada no log e não aparece na resposta.
- **E-mail:** espaços não são aceitos (400). O endereço é guardado em minúsculas.
- **Senha:** de 6 a 64 caracteres, com letra, número, caractere especial e sem sequência de 3 números ou letras seguidas (ex.: 123, abc). Login aceita qualquer senha até 128 para não travar contas antigas. Validação na tela mostra checklist ao vivo. Argon2id com m=19456 KiB, t=2, p=1.
- **Cookies:** `Secure` vale também em local. Navegadores aceitam `Secure` em `localhost`. Controlado por `hearthy.web.cookie-secure`.
- **CSRF:** duplo envio com `hearthy_csrf` (legível pelo JS) e o cabeçalho `X-CSRF-Token`, mais verificação de `Origin` contra a lista `hearthy.web.allowed-origins`.
- **Relógio:** todo tempo vem do bean `Clock`, para os testes controlarem o tempo.
- **Configuração de módulo:** `IdentityConfig` fica dentro de `identity/internal` porque o record de propriedades é pacote-privado, e a regra de fronteira proíbe acesso de fora ao `internal`.
- **Migração:** `V2__identidade.sql`. A `V1` continua vazia.
- **Códigos de erro novos:** `INVALID_CREDENTIALS`, `EMAIL_NOT_VERIFIED`, `CODE_INVALID`, `SESSION_INVALID`, `UNAUTHENTICATED`, `CSRF_INVALID`, `ORIGIN_NOT_ALLOWED`, `VALIDATION_FAILED`, `MALFORMED_REQUEST`. `ACCOUNT_LOCKED` já estava no contrato.
- **Limites de requisição:** janela fixa em memória (`RateLimiter`). Cadastro 20/h por IP. Entrada 30/15 min por IP e 10/15 min por e-mail. Reenvio 20/h por IP e 3/h por e-mail. Erro `RATE_LIMITED` com 429.
- **Adiados:** área de administração e observabilidade (documentados, sem detalhes). Login com Google não está mais adiado (ver acima).

### Grupos e notificações (26/12/2026, decidido sem aguardar revisão)

- Identidade expõe `AuthenticatedUser`, `@Authenticated` e `UserDirectory` em `identity.api`. Grupos e notificações não importam `identity.internal`.
- Token de convite guardado puro (32 bytes, base64url). Ele só permite pedir entrada; o administrador ainda aprova. Link: `frontendUrl + "/convite/" + token`. Validade padrão de 168 h; `inviteLinkTtlHours` nulo significa sem validade.
- Prévia do convite e pedido exigem sessão autenticada com e-mail verificado.
- Exclusão de grupo é lógica (`deleted_at`) e responde 202. Purga definitiva fica pendente.
- Limite do plano Grátis (2 criados, 5 no total) é constante até existir o módulo de assinatura. Conferido na criação e na aprovação; a linha do solicitante é travada com `FOR UPDATE`.
- Quem cria só sai com outro administrador presente (`CREATOR_MUST_TRANSFER_ADMIN`). Último membro que sai apaga o grupo. Administrador único que não é o criador sai e o membro mais antigo vira administrador.
- `PUT /admin` concede administração sem rebaixar quem concede. Vários administradores são permitidos.
- Lista de membros e de pedidos não é paginada por enquanto (`nextCursor` nulo).
- Campos sem módulo correspondente ficam em valor neutro: `pinned` e `archived` falsos, `unreadCount` 0, `lastInteractionAt` nulo, `myOrder` nulo. `imageFileId` é ignorado até existir o módulo de arquivos.
- Notificações: padrão `IN_APP` ligado e `EMAIL` desligado. `DELETION_WARNING` e `ACCOUNT_LOCKED` são obrigatórios nos dois canais. As preferências são globais por tipo (valem para todos os grupos) e só são gravadas quando diferem do padrão. `PUT` substitui tudo; `GET` devolve o valor efetivo de todos os tipos.
- E-mail sai de forma síncrona na transação. Falha só é registrada em log, sem desfazer a ação.
- Texto das notificações só em pt-BR por enquanto.
- Tempo real (WebSocket) e push ficam para depois.

### Frontend de grupos (27/12/2026, decidido sem aguardar revisão)

- A tela inicial carrega todos os grupos de `GET /v1/groups`, seguindo o cursor de 50 em 50. Não há exemplo no código; sem grupos, a tela mostra um texto de estado vazio.
- Fixar e ordenar grupos ficam só na visita, até o backend ter os endpoints. Não é salvo no navegador.
- Spark mostra 0 até existir saldo no backend.
- O convite exige sessão, porque o backend exige e-mail verificado. Sem sessão, a tela pede para entrar. Não há retorno ao convite depois do login (ver pendências).
- Erros do convite com texto próprio: `INVITE_NOT_FOUND`, `INVITE_EXPIRED`, `JOIN_REQUEST_PENDING` e `ALREADY_MEMBER`. Os demais códigos usam as mensagens gerais de `feedback`.

## Conta: fundo, ordem, nome e foto (28/12/2026, decidido por Laís)

- **Armazenamento:** tudo fica no banco de dados (Postgres: Neon em produção, local em desenvolvimento). Não há armazenamento de arquivos externo. Foto: até 2 MB, JPEG, PNG ou WebP, guardada como bytes em `user_avatars`.
- **Por conta:** fundo da tela inicial (`PRAIA`, `CASA`, `FLORESTA`; padrão `PRAIA`), nome, foto e ordem dos grupos (`user_group_order`). Valem até a pessoa mudar de novo, em qualquer aparelho.
- **Onde se muda:** o fundo e os planos ficam em Configurações; nome e foto ficam em Meu perfil.
- **Fundos:** `CASA` usa `quarto-360.jpeg` e gira como a praia; `FLORESTA` usa `camping-01.jpeg` e não gira.
- **Planos:** mostram o atual (Grátis) e os outros três com limites e preços da landing. Escolher um plano pago não muda nada e não cobra: mostra "pagamento ainda não conectado".

## Acesso, onboarding e tela inicial (27/12/2026, decidido sem aguardar revisão)

- **Matriz de acesso.** Pública: landing, convite, verificação de e-mail, termos, privacidade e 404. Só visitante: entrar e cadastro (quem já tem sessão vai para `/inicio`). Privada: `/inicio`, `/bem-vindo`, `/perfil` e `/configuracoes` (sem sessão vai para `/entrar`). `/inicio` também exige o onboarding concluído; senão vai para `/bem-vindo`. Os guards estão em `frontend/src/app/core/session.guard.ts`.
- **Armazenamento.** Nada no `localStorage`. O idioma fica no cookie `hearthy_lang` (um ano, `SameSite=Lax`). A sessão continua em cookies HttpOnly.
- **Onboarding.** Três passos: apresentação das funções, finalidade (casal ou amigos) e nome do primeiro grupo. Cada passo pode ser pulado; pular encerra o onboarding sem criar grupo. Os modelos são "Nosso cantinho" (casal, calendário ligado por padrão) e "Turma" (amigos). `calendarEnabledByDefault` é só informativo até existir o módulo de calendário. Quem já concluiu vê só o formulário de criar grupo.
- **Menu da conta.** O ícone de perfil abre: Meu perfil, Configurações, Idioma (troca de idioma no próprio menu) e Sair. Todos com ícone à esquerda.
- **Tela inicial.** Em telas largas, o fogo e o anel ficam à esquerda (32% da largura). As ações viram ícones encostados na base, embaixo do fogo. A ficha do grupo continua à direita. No celular, o painel de ações fica abaixo do topo, centralizado.
- **Estado sem grupos.** Texto de boas-vindas com convite a criar o primeiro grupo, e a dica de como receber um convite (link).

## Cabeçalho, tema e páginas legais

- **Rotas públicas.** Só a landing, entrar, cadastro, termos, privacidade e o 404 usam o cabeçalho público. Termos e privacidade ficaram públicos (antes eram privados), para o link do login funcionar antes do cadastro.
- **Cabeçalho privado.** Ordem fixa: novo grupo, spark, loja, notificações, perfil (com menu) e tema. Vale em todas as rotas privadas, inclusive configurações. Todo ícone tem `data-tip` com o nome.
- **Tema.** Escuro é o padrão. A escolha fica em cookie (`hearthy_theme`), não em localStorage. O cabeçalho privado é escuro por padrão e claro só quando o tema claro está escolhido. A tela inicial fica sempre escura e não mostra o alternador.
- **Trilha e voltar.** Cada tela mostra o caminho ("Início > Configurações"). O voltar é só ícone, à esquerda. Botões de salvar e avançar ficam à direita, agrupados.
- **Rodapé privado.** Pequeno: nome, link para a Coutinho Labs, termos e privacidade.
- **Aceite dos termos.** Login e cadastro têm uma caixa para aceitar os termos, com link para lê-los. O aceite é só no navegador por enquanto (ver pendências).
- **Estado sem grupos na tela inicial.** Sem o fogo, mensagem centralizada e botão "Criar primeiro grupo" em destaque. A barra inferior só aparece com 1 ou mais grupos.
- **Princípios de design.** Não encontrei no repositório uma lista de "7 princípios do design". Usei como base clareza, hierarquia, consistência, retorno ao usuário, contraste e acessibilidade, caminho/navegação e foco no centro da tela. Se a lista existir em outro lugar, ela deve substituir esta.
- **Aviso de cookies (LGPD).** Aparece na primeira visita, em qualquer tela, com dois botões: "Só os necessários" e "Aceitar todos". A escolha fica no cookie `hearthy_cookies` (um ano). Decidido por mim; o texto precisa de revisão jurídica junto com os termos. Na página de privacidade há um botão para mudar a escolha.
- **Métricas de uso (analytics próprio, 27/12/2026, decidido por mim).** Só com "Aceitar todos". Guarda na nossa tabela `analytics_events` (migração V9) páginas visitadas e cliques (`data-track` ou tag e classes do controle), com posição em porcentagem e tamanho da tela. Não guarda IP, usuário, cookie, texto digitado nem valor de campo; rotas com identificadores viram `:id`. Escolhi isso no lugar de Clarity ou Hotjar para não criar conta em serviço externo nem enviar dados para fora. Para ver onde clicam: `SELECT target, count(*) FROM analytics_events WHERE path = '/inicio' AND kind = 'click' GROUP BY target ORDER BY 2 DESC;`. Precisa de revisão jurídica junto com a política de privacidade.
- **Largura do conteúdo.** O conteúdo ocupa o maior valor entre 68rem e 60% da janela, nunca mais de 80%. Decidido por mim, a partir do pedido de 60 a 80%. Laís pode ajustar os limites em `styles.css`.
- **Validação do login.** O formulário não usa a validação nativa do navegador. Campo vazio ou e-mail sem formato (`nome@exemplo.com`) aparecem em toast, sem enviar.
- **Erro de gravação nas configurações** aparece em toast. Falha ao carregar a tela continua no lugar do formulário, porque bloqueia a tela inteira.

## Contradições com o repositório antigo

O código e a documentação do conceito Hearted foram removidos. Eles estão no histórico do git.

| Tema | Repositório antigo | Contexto atual |
|---|---|---|
| Nome | Hearted | Hearthy |
| Público | Só casais, um casal por pessoa | Casais e grupos pequenos, vários grupos por pessoa |
| Funções | Desafios diários com penalidade, humor diário, feed, listas do casal | Chat, enquetes, datas, cartas, loja e marketplace |
| Ranking | Ranking público de casais | Não existe |
| Pontos | Pontos do casal, transferíveis entre parceiros | Spark da pessoa, sem transferência direta |
| Spotify | Playlists do casal | Fora da primeira versão |
| Frontend | React, Vite e Tailwind | Angular |
| Backend | Maven e MySQL (o README dizia PostgreSQL) | Gradle e PostgreSQL |
| Dados | Tabelas `couples` e IDs inteiros | Grupos e UUID ordenado por tempo |
| Sessão | Spring Security e JWT, sem detalhes | Token curto com rotação (seção 11) |
| Criptografia (documento de regras) | Ponta a ponta | No servidor, em repouso |
| Arquivamento (BondSpace e rascunhos) | 30 ou 90 dias | 60 dias, mais 120 para excluir |
| Ganho (BondSpace) | Limite diário, bônus de login, reação conta | Sem limite diário, reação não conta |
| Metáfora (BondSpace) | Planetas e universo | Lareira |
| Idioma padrão (BondSpace) | Português | Inglês |
