# Hearthy: contexto completo do projeto

Este arquivo reúne tudo o que foi decidido sobre o Hearthy até agora. Serve como ponto de partida para continuar o trabalho no Claude Code. Quando houver conflito entre este arquivo e uma decisão mais recente da Laís, vale a decisão mais recente. A seção 17 lista as decisões que foram substituídas, para evitar que alguém retome uma versão antiga por engano.

---

## 1. Visão do produto

- **Nome:** Hearthy. A grafia com "y" foi escolhida depois de descartar Hearth, HeartHub, Hyve, Vesta, Kinora e outros nomes já usados por outros apps.
- **O que é:** plataforma de relacionamento para casais e grupos pequenos, como amigos e amigos à distância.
- **Conceito:** conexão com pessoas que a pessoa já conhece. Não é para descobrir desconhecidos, como no Tinder.
- **Só casal e grupos.** Não funciona com uma pessoa só.
- **Diferencial:** quase tudo acontece dentro de grupos, com interações leves (chat, enquetes, datas, cartas, jogos) e uma economia própria.
- **Gamificação:** sim. Há uma moeda que pode ser ganha e comprada. A intenção é estimular interação, não criar pressão.
- **Referências de design:** Apple, Uber, Duolingo, Telegram e Tinder.
- **Marca:** faz parte do ecossistema da Coutinho Lab's, mas tem identidade própria.
- **Primeiro lançamento:** casal e amigos, com convite por link.
- **Plataforma:** somente web, sem app no primeiro momento.
- **Rejeitado:** a gamificação estilo "fogo" de TikTok.

---

## 2. Nome, marca e identidade visual

**Nomes**
- Produto: Hearthy (mantido).
- Moeda: Spark. O nome é provisório e precisa de checagem de conflito de marca, porque existe o Apache Spark.
- Não traduzir nomes de produto, moeda e itens. Tudo fica em inglês, com português do Brasil também suportado.
- Idioma principal do site: inglês. Português do Brasil é suportado.

**Metáfora visual**
- Lareira, vista de cima. A fogueira é a metáfora da plataforma, onde os grupos se conectam.
- Não usar metáfora de cômodos (rejeitada) nem de planetas e universo (herdada do BondSpace e descartada).
- A moeda pode ter um ícone de foguinho, com nome próprio. O ícone ainda não foi definido.

**Símbolo (logo)**
- Círculos orgânicos com ideia de chama.
- **Aprovado em 26/12/2026:** três círculos (dois laranja e um âmbar) com o nome "hearthy" em Fraunces. Arquivos em [marca/](marca/).

**Paleta**
- Laranja, âmbar, ferrugem, preto e branco.
- Valores aprovados em 26/12/2026: laranja `#FF7A1A`, âmbar `#FFB62E`, ferrugem `#A8420F`, preto `#0B0B0B`, branco `#FFFFFF`.
- Sem rosa, sem neon e sem cores de gênero.
- Cores marcantes, não pastel. Bom contraste.
- Tema claro com gradiente suave e granulação. Personalizável.

**Tipografia**
- Bricolage Grotesque nos títulos (decidido por Laís em 26/12/2026, substituindo Fraunces: sem itálico e sem traço reto e chapado).
- Manrope no texto do sistema.
- Gradientes só com granulação. Gradiente quente-frio na hero: laranja e ferrugem para preto (a paleta não tem cor fria; o preto faz esse papel, a confirmar).

**Estilo**
- Minimalista, clean, moderno e de alto padrão.
- Divertido, mas discreto.
- Cartas com textura de papel.
- Temas e papéis de parede escolhíveis, além das cores.

**Documento de marca:** a Laís quer receber opções de identidade visual para escolher, com sites de referência de design. Ainda não há sistema de design fechado.

**Landing page (decidido em 26/12/2026)**
- Tom comercial e acolhedor: dar vontade de entrar e mostrar o que há dentro.
- Tem dúvidas frequentes, botão de acesso (ainda sem login), página não encontrada, rodapé com termos, privacidade, site da Coutinho Lab’s e feedback, e os planos no final.
- Botões "Entrar" levam à rota `/entrar`. Sem lista de espera e sem aviso de "em espera".
- Telas `/entrar` e `/cadastro`: divididas ao meio (foto de pessoas felizes à esquerda, formulário à direita), ocupam a altura da tela. Ordem: e-mail e senha primeiro, depois o botão Google com o logo oficial. Sem ação ainda. A foto ainda não foi enviada (gradiente como espaço reservado).
- Página 404: fogueira apagando em animação, com texto leve e ações para voltar ao início ou entrar.
- Seletor de idioma: só a bandeira no botão; o nome aparece no menu.
- Idioma inglês usa bandeira dos Estados Unidos (decidido em 26/12/2026).
- Preços: Chama R$ 18,99 e Fogueira R$ 24,99. Período (mensal ou único) não definido; formato em inglês `BRL 18.99` a confirmar.
- Site da Coutinho Lab’s: https://www.coutinholabs.com/.
- Cor fria provisória `#1d4f5c` para a faixa de planos; aguarda aprovação.
- Plano Chama marcado como destaque visual; aguarda confirmação.


---

## 3. Experiência e navegação

**Tela inicial**
- Lareira minimalista, vista de cima.
- Cada grupo é um elemento ao redor da fogueira.
- A câmera fica no centro da fogueira e gira para escolher o grupo. Não há visão de cima.
- Um grupo fica centralizado e destacado por vez. Os outros ficam aos lados. A pessoa arrasta para ver os demais.

**Lista de grupos**
- Um painel com a lista de grupos, para ir direto a um deles.
- Cada pessoa reordena seus grupos.
- Cada pessoa pode fixar um grupo para ele abrir primeiro.

**Onboarding**
- Questionário que define o padrão da plataforma, por exemplo amigos ou casal.
- O padrão pode errar, e muda depois.
- Espaço seguro, não exclusivamente romântico.

**Acessibilidade e performance**
- Ainda não definidos: navegação por teclado, redução de movimento e desempenho no celular, com alternativa em lista.

---

## 4. Grupos

**Termos**
- Espaço e grupo são a mesma coisa.
- O tipo de grupo (casal ou amigos) muda só o padrão do onboarding e a forma de uso dentro do grupo.
- Cada grupo tem um admin, que ativa ou não o calendário. Nem todo recurso precisa ser usado.

**Limites por plano**

| Plano | Criados | Total em que está |
|---|---|---|
| Grátis | 2 | 5 |
| Médio | 8 | 15 |
| Máximo | 20 | 30 |

- "Inclusos" é o total de grupos em que a pessoa está, contando os criados.
- Nomes dos planos a mudar. Conteúdo e preço definidos pelo produto.
- **Downgrade com excesso:** mantém os grupos, mas bloqueia criação e entrada até ficar dentro do limite.

**Papéis**
- O criador só sai se nomear outro admin antes, ou se desfizer o grupo, o que remove todos os membros.
- Só o admin exclui o grupo.
- O admin remove membros, envia convites e ativa o calendário.
- Qualquer membro edita nome, descrição e imagem do grupo.
- Qualquer membro cria enquete e data especial.

**Entrada**
- O admin define a validade do link de convite.
- Todos podem convidar, mas o admin pode restringir.
- Quem abre o link cria um pedido pendente. Não entra direto.
- O admin aprova ou recusa. Se recusar, o link continua válido e a pessoa pode pedir de novo, sem limite.
- O limite do plano é conferido na aprovação, não na criação do pedido.
- Sem limite de convites por pessoa. Convite recusado pode ser reenviado.

**Sucessão do admin**
- Após 15 dias de inatividade do admin, a administração só passa se o grupo teve movimento nesse período.
- Assume quem mais interagiu no período.
- Se o grupo está parado, o admin não muda.

**Arquivamento**
- Sem interação de ninguém por 60 dias: o grupo é arquivado para todos.
- Arquivar é pessoal. A pessoa para de receber notificação, o grupo sai da tela principal e continua acessível por um caminho próprio.
- Arquivar não faz a pessoa sair do grupo, e o grupo continua contando nos limites.
- A pessoa pode desarquivar a qualquer momento.
- Cada pessoa define se, quando alguém interage, o grupo que ela arquivou desarquiva sozinho.
- Entrar só para ler o grupo arquivado não conta como interação.
- Reação não conta como interação.

**Exclusão**
- Mais 120 dias arquivado, sem interação de ninguém: o grupo é excluído para todos. Total de 180 dias desde a última interação.
- Admin pode excluir a qualquer momento, ativo ou arquivado. Exclusão pelo admin remove o grupo da contagem de todos.
- Antes da exclusão automática, há aviso com contagem regressiva, por e-mail e na plataforma.
- Interação de qualquer membro reinicia a contagem.
- Após a exclusão, o conteúdo fica disponível para exportação por 30 dias e depois é apagado.
- Último membro que sai: o grupo é excluído na hora.
- Membro que sai ou é removido: o conteúdo que enviou fica preservado.

**Interação (define ofensiva, sucessão e arquivamento)**
- Conta: mensagem, voto, criação de enquete e de data especial.
- Não conta: reação e leitura.
- O histórico de interações é guardado por 90 dias.

---

## 5. Interações dentro do grupo

**Chat**
- Histórico guardado por 5 anos.
- Mensagem pode ser apagada, e ela some para todos.
- Mensagem editada fica marcada como editada.
- Imagens são aceitas.
- Tempo real por WebSocket.

**Enquetes**
- Qualquer membro cria.
- Quem cria define o prazo, pode encerrar antes, define quantas opções podem ser marcadas e as demais configurações.
- Quem vota pode mudar o voto.
- Comportamento de referência: WhatsApp.

**Datas especiais**
- Qualquer membro cria, desde que o admin tenha ativado o calendário.
- Exemplos: Dia dos Namorados e Natal.
- O modelo deixa espaço para comemorações em datas especiais.

**Árvore de Natal com fotos:** fora da primeira versão. A ideia original era cada pessoa enviar fotos, com uma bolinha mostrando três fotos por vez, mais fotos pagas com Spark, e exportação de imagem para redes sociais.

**Cartas**
- Enviadas para uma pessoa com quem há grupo em comum.
- Podem ser agendadas para abrir numa data, escolhida por quem escreve.
- Podem ser anônimas. Quem recebe uma carta anônima não pode responder.
- Começam com texto livre.
- Depois entram perguntas guiadas em formato de jogo, por exemplo "quanto você conhece essa pessoa". A Laís quer colocar mais jogos desse tipo.
- Em jogo, a resposta é enviada a outra pessoa. O fluxo exato ainda é pendente.
- Custo fixo em Spark. Cartas mais elaboradas são mais caras. Valores definidos pelo produto.
- Textura de papel no visual.

---

## 6. Economia (Spark)

**Princípios**
- Spark é da pessoa, não do grupo. Pode ser ganha e gasta em qualquer grupo.
- Não expira.
- Não há limite de acúmulo, de gasto, nem diário de ganho, compra ou uso.
- Admin não pode dar nem tirar Spark.
- Saldo é privado por padrão. A pessoa pode expô-lo no perfil.
- Spark existe só dentro da plataforma.

**Ganho**
- Por atividade diária, como a ofensiva. Quem está ativo no sistema ganha.
- Interação que conta: ação de conteúdo (mensagem, voto, enquete ou data especial).
- Valores definidos pelo produto.

**Gastos**
- Cartas, datas especiais, retrospectiva, itens e outras funções.
- Valores definidos pelo produto.

**Compra de Spark**
- Pagamento com dinheiro real, em dólar ou real, pelo provedor de pagamento. O checkout é do provedor. A plataforma não guarda cartão.
- A loja também vende Spark.
- Pacotes definidos pelo produto.
- Assinaturas: dinheiro real vai para os planos. Preço e plano são visíveis ao usuário.

**Devolução**
- Em até 7 dias, se a pessoa não usou o Spark.
- Só é aceita se o saldo cobre o pacote e não houve nenhum gasto desde a compra. Gasto inclui presente, oferta reservada, item, carta e ofensiva.
- Se algo foi gasto, a devolução é negada. O saldo nunca fica negativo.
- A checagem é feita antes de pedir o estorno ao provedor.
- Checar com advogado: direito de arrependimento em compra de bem digital.

**Confirmação**
- Pagamento confirmado por webhook do provedor. Credita o Spark no ledger.
- Estorno por webhook. Debita o Spark no ledger.

---

## 7. Itens, inventário, presentes e marketplace

**Tipos de item**
- Uso: pode comprar vários do mesmo item. Cada compra dá um uso, gasto ao usar e que não volta, mesmo se a pessoa sair do grupo. Pode ser usado em qualquer grupo.
- Roupa do avatar: comprada uma vez só. A pessoa tem várias roupas e escolhe o que vestir. O avatar sempre mostra a roupa que está vestindo.

**Avatar e perfil**
- Avatar e foto de perfil aparecem para todos.
- A pessoa pode decorar o perfil. Quem entra no perfil vê o que ela escolheu mostrar.

**Inventário**
- Privado por padrão.
- A pessoa escolhe quais itens mostrar publicamente no perfil.
- O saldo também é privado.

**Status de unidade:** disponível, anunciada, consumida, presente pendente.
- Anunciada: não pode ser usada, vestida nem presenteada.
- Consumida: item de uso já gasto. Não volta.

**Presentes**
- Spark pode ser usada para comprar presente para outra pessoa, como uma peça de avatar.
- A pessoa que recebe pode aceitar ou recusar.
- Recusado: o Spark volta para quem enviou.
- O remetente pode aparecer ou ficar anônimo.

**Marketplace**
- Seção "à venda" no perfil de quem vende. Qualquer pessoa pode comprar acessando esse perfil.
- Qualquer item pode ser vendido, inclusive itens de uso, desde que esteja disponível.
- Compra sempre em Spark. Nunca dinheiro entre usuários. Dinheiro real só entre usuário e plataforma.
- O vendedor escolhe o preço dentro de uma faixa de mínimo e máximo definida pela plataforma para o item.
- Ao anunciar, a unidade sai do inventário e não pode ser usada. Roupa vestida sai do avatar automaticamente.
- Cancelar o anúncio devolve a unidade ao estoque e cancela as ofertas pendentes, liberando o Spark reservado.
- **Oferta:** o comprador pode oferecer acima do preço anunciado, até o total de Spark que tem. O valor fica reservado ao fazer a oferta.
- Oferta não expira. A pessoa vê as próprias ofertas de forma privada no perfil e pode cancelá-las.
- **Aprovação:** o vendedor aprova cada venda.
- **Recusa:** o comprador só pode fazer nova oferta pelo mesmo item e com o mesmo vendedor após 24 horas.
- **Taxa:** paga pelo vendedor. Percentual definido pelo produto.
- Venda concluída: o item sai de vez do inventário de quem vendeu, que perde o acesso.
- Sem contato direto entre as pessoas.

---

## 8. Lista de desejos e retrospectiva

**Lista de desejos**
- Fica no perfil da pessoa.
- Cada item tem link (opcional), foto, descrição e preço. Há campo para preencher à mão.
- A pessoa escolhe quem vê: um grupo específico, todos ou ninguém.
- A pessoa configura o que quer receber.
- A compra é independente da plataforma. Itens podem ser da plataforma ou links externos.
- A plataforma não responde por compra externa nem pelas informações inseridas no link.

**Retrospectiva**
- Só com volume mínimo de uso: 1 mês ou um número mínimo de interações.
- É por grupo e por perfil.
- Mensal e anual. Custo em Spark definido pelo produto.

---

## 9. Conta, privacidade, moderação e termos

**Conta**
- Login por e-mail e senha, ou por Google.
- E-mail verificado antes de usar a conta.
- Sem verificação em duas etapas.
- Recuperação de senha por link ou código no e-mail.
- Ao excluir a conta, ela fica arquivada. Se a pessoa era admin, a administração passa para outra.

**Privacidade e criptografia**
- Fotos e cartas são cifradas no servidor, em repouso. Não é ponta a ponta.
- A decisão foi essa para permitir recuperação de conta por e-mail sem perda de conteúdo.
- O servidor consegue abrir o conteúdo. Isso protege contra vazamento do banco, não contra o próprio servidor.
- Exportação de dados (LGPD): ZIP com JSON e as fotos.

**Moderação**
- Denúncia de usuário, grupo ou conteúdo. A Laís analisa as denúncias.
- Bloqueio entre usuários.
- Banimento por CPF: o CPF é guardado apenas como HMAC. A pessoa pode criar outra conta, mas o CPF continua bloqueado.

**Termos de uso**
- No cadastro, uma caixa marcada declara que a pessoa leu e concorda com os termos.
- Os termos incluem LGPD e demais leis aplicáveis.

---

## 10. Notificações

- Canais: dentro do app, em tempo real, e por e-mail.
- Push no navegador fica para depois. Notificação no iPhone não é prioridade.
- Cada pessoa liga ou desliga por tipo e por canal.
- Avisos de arquivamento e exclusão em 30, 7 e 1 dia, com contagem regressiva.
- Aviso de exclusão por e-mail e na plataforma.

---

## 11. Arquitetura técnica

**Stack**
- Backend: Java com Spring Boot.
- Frontend: Angular, em TypeScript.
- Banco: PostgreSQL.
- Hospedagem: AWS, com aplicação em contêineres Docker (ECS). Imagens no ECR.
- Armazenamento de fotos: protocolo S3, com URL pré-assinada.
- E-mail: SMTP. Provedor ainda não escolhido (a previsão inicial era o SES; a recomendação atual é o Brevo, ver decisoes.md, 27/12/2026).
- Fila: PostgreSQL, com padrão outbox e worker. SQS só se a fila crescer.
- Cache: Redis só quando houver gargalo medido.
- Observabilidade: OpenTelemetry, Prometheus e Grafana.
- Repositório do frontend: laiscoutinho/hearted.

**Estilo**
- Monólito modular. Um deploy, módulos com fronteiras claras.
- Sem microsserviços, Kafka, GraphQL ou CQRS agora.

**Organização**
- Um projeto Gradle, com pacotes por módulo.
- Cada módulo tem `api` (público) e `internal` (privado).
- Teste automatizado impede que um módulo importe o `internal` de outro.

**Módulos**

| Módulo | Responsabilidade | Depende de |
|---|---|---|
| identity | cadastro, login, Google, sessão, recuperação | nada |
| profile | perfil público, avatar, lista de desejos | identity |
| groups | grupos, papéis, limites, sucessão, arquivamento, exclusão | identity |
| membership | convites, pedidos de entrada, remoção | groups, plans |
| chat | mensagens em tempo real | membership |
| polls | enquetes e votos | membership |
| calendar | datas especiais | membership |
| letters | cartas, agendamento, jogos | membership |
| wallet | ledger de Spark, ofensiva, compras | identity |
| store | catálogo, inventário, roupas, uso de itens | wallet |
| gifts | presentes | store, wallet |
| marketplace | anúncios, ofertas, vendas | store, wallet |
| notifications | preferências, caixa de entrada, envio | nenhum (escuta eventos) |
| moderation | denúncias, bloqueios, banimento | leitura pela API |
| files | upload e armazenamento | identity |

**Protocolos**
- REST com prefixo `/v1`.
- Erros no formato Problem Details (RFC 9457), com código fixo em inglês. Exemplos: `GROUP_LIMIT_REACHED`, `INSUFFICIENT_SPARK`, `OFFER_COOLDOWN_ACTIVE`, `ITEM_NOT_AVAILABLE`, `INVITE_EXPIRED`, `ACCOUNT_LOCKED`.
- Idempotência: operações que movem Spark ou dinheiro exigem `Idempotency-Key`. O cliente gera um UUID por ação.
- Paginação por cursor.
- Tempo real por WebSocket com STOMP, com um tópico por grupo.
- Entre módulos: chamada pela interface pública, ou evento pelo outbox. Consumidores são idempotentes.
- Webhook de pagamento: valida assinatura e é idempotente pelo ID do provedor.
- Horário sempre do servidor.
- Documentação da API gerada do código (OpenAPI).
- Limites de requisição: por usuário nas rotas autenticadas; por IP em cadastro, login e recuperação de senha.

**Autenticação e sessão**
- Senha com Argon2id.
- Bloqueio temporário após 5 falhas de login.
- Token de acesso curto, com renovação. A renovação rotaciona o token a cada uso.
- Até 5 sessões simultâneas. Ao abrir a sexta, a mais antiga é encerrada.
- Renovação automática; a sessão encerra após um período parado.
- Cadastro e recuperação não revelam se um e-mail existe.

**Banco de dados**
- Convenções: UUID ordenado por tempo (exceto o ledger, que usa sequencial), `timestamptz` em UTC, Spark em inteiros.
- Exclusão lógica só onde a retenção exige, com job que apaga depois.
- Tabelas de alta escrita (interações e mensagens) com particionamento por tempo.
- Principais tabelas: `users`, `sessions`, `email_tokens`, `login_failures`, `profiles`, `wishlist_items`, `groups`, `plan_subscriptions`, `group_memberships`, `group_invites`, `group_interactions`, `messages`, `polls`, `poll_options`, `poll_votes`, `special_dates`, `letters`, `letter_answers`, `spark_accounts`, `spark_ledger`, `items`, `inventory_units`, `worn_items`, `spark_packs`, `purchases`, `gifts`, `marketplace_bounds`, `listings`, `offers`, `offer_cooldowns`, `sales`, `notification_preferences`, `outbox`, `notifications`, `reports`, `blocks`, `banned_cpfs`, `audit_log`, `files`, `job_locks`.
- Restrições: saldo nunca negativo, reserva nunca maior que o saldo, uma membresia pendente ou ativa por par, uma oferta pendente por comprador e anúncio, uma unidade anunciada por vez.

**Criptografia**
- Envelope encryption: chave por registro ou por grupo, cifrada por chave mestra no KMS da AWS.
- Cada registro guarda o ID da chave.

**Fotos e arquivos**
- Até 10 MB, em JPG, PNG ou WebP.
- Upload por URL pré-assinada. O servidor valida e redimensiona.

**Operação**
- Docker: build de duas etapas para o Spring. Angular como arquivos estáticos.
- Ambiente local: docker-compose com aplicação, PostgreSQL e servidor de e-mail de teste.
- Homologação separada, na AWS.
- Deploy contínuo após os testes passarem.
- Backup diário, guardado por 7 dias.
- Logs de acesso guardados por 6 meses.
- Versionamento da API em `/v1`.

**Testes obrigatórios**
- Domínio, com regras isoladas.
- Integração com banco real em Docker.
- Fronteiras entre módulos, por teste automatizado.

---

## 12. Fora da primeira versão

- Spotify: sai da primeira versão.
- Árvore de Natal com fotos.
- App nativo.
- Push no navegador e notificação no iPhone.
- Redis e Kafka, até haver gargalo medido.
- Verificação em duas etapas.

---

## 13. Pendências

**Técnicas**
1. Tempo de restauração do backup. Sugestão: até 4 horas.
2. Hospedagem do Grafana e do Prometheus: serviço gerenciado ou contêineres.
3. Eventos que notificam por padrão.
4. Acessibilidade e desempenho do carrossel da fogueira.

**Produto**
5. Perguntas do onboarding e o que cada resposta define.
6. Fluxo completo das perguntas em jogo nas cartas.
7. Retrospectiva: formato final e número mínimo de interações.
8. Nomes finais dos planos e conteúdo de cada um.
9. Ícone da moeda.
10. Papel de parede e temas: quantidade e critérios.

**Valores (definidos pelo produto)**
11. Ganho de Spark por ofensiva.
12. Custo das cartas, das datas especiais, da retrospectiva e dos itens.
13. Pacotes de Spark e preços em dólar e em real.
14. Preços dos planos.
15. Taxa do marketplace e faixa de preço por item.
16. Prazo de compra depois de oferta aceita: não definido.

**Jurídicas e de marca**
17. Base legal do CPF no banimento (LGPD).
18. Direito de arrependimento em compra de bem digital (CDC).
19. Prazo de retenção de logs (Marco Civil da Internet).
20. Termos de uso e política de privacidade: texto final.
21. Conflito de marca de "Spark" (há o Apache Spark).
22. Checagem de "Hearthy" no INPI e nas lojas de apps.
23. Provedor de pagamento: escolha do site externo. O código depende só do webhook.

---

## 14. Origem e documentos

- **BondSpace Requisitos v3.0 (março 2026):** primeiro conceito, com planetas, Stardust, Orbit, Cosmic Shop, cartas com entrega agendada e Hotmart como pagamento. A Laís disse que nem tudo precisa ser verdade. Do BondSpace ficaram as cartas agendadas, a ideia de moeda, a lógica de loja e a recompensa por interação. Planetas, Stardust e Orbit foram descartados.
- **Documento no Claude Docs:** "Hearthy: documentação do sistema". Está desatualizado e não reflete as decisões desta conversa.
- **Arquivos gerados nesta conversa:** `Hearted_regras_de_negocio.md` (regras de negócio) e `Hearthy_decisoes_tecnicas.md` (decisões técnicas). Este arquivo consolida os dois.

---

## 15. Riscos e regras que não podem ser quebradas

- Saldo de Spark nunca negativo.
- Toda operação que move Spark ou dinheiro exige chave de idempotência.
- Webhook repetido não gera crédito duplicado.
- Oferta: valor reservado ao criar, liberado ao cancelar ou recusar, consumido ao aceitar.
- Item anunciado não pode ser usado, vestido nem presenteado.
- Carta anônima não revela o remetente.
- Conta banida: o CPF continua bloqueado, mesmo com conta nova.
- Exclusão de grupo: 30 dias de exportação antes da remoção definitiva.
- Downgrade: nada é apagado. Só bloqueia criação e entrada.

---

## 16. Decisões substituídas (não usar)

- **Cômodos** (metáfora de espaço): substituído pela fogueira.
- **Planetas, Stardust, Orbit e Cosmic Shop:** vieram do BondSpace e foram descartados.
- **Criptografia ponta a ponta:** substituída por criptografia no servidor, em repouso.
- **Senha como chave de criptografia e chave de recuperação obrigatória:** descartadas.
- **Arquivamento após 90 dias sem atividade:** substituído por 60 dias para arquivar e mais 120 para excluir.
- **Limites diários de ganho de Spark:** a Laís disse que não há limite diário. A proteção contra abuso vem da regra de ofensiva, não de um teto diário.
- **Sem gamificação:** revertido. Há gamificação com moeda.
- **Hotmart como pagamento:** a escolha do provedor é do site externo, e a plataforma só depende do webhook.
- **AWS apenas com CloudWatch:** substituído por Grafana e Prometheus.
- **SQS como fila:** substituído por fila no PostgreSQL no início.
- **Entrada direta pelo link:** substituída por pedido e aprovação do admin.
- **Chave de recuperação opcional:** substituída por recuperação de conta por link ou código no e-mail.

---

## 17. Como trabalhar com a Laís

- Responder em português.
- Quando há decisões a tomar, reunir todas as perguntas numa única rodada, em vez de dividir.
- Ela prefere decisões objetivas, com recomendação clara.
- Não inventar informação. Quando algo não foi decidido, marcar como pendente.
- Ela se importa com independência de provedor e com não criar complexidade desnecessária.
- Antes de codificar, fechar regra, modelo e contrato. Ela pediu explicitamente pensar em tudo antes do código.
- Registrar decisões novas no arquivo de memória do projeto (`/areas/hearted.md`) e neste arquivo.

---

## 18. Escopo fora deste projeto

- Não misturar com projetos pessoais, de faculdade, de estágio ou de pesquisa que a Laís também tem. Este arquivo trata só do Hearthy.
