# Plano do backend

> Escrito para: quem desenvolve o Hearthy e vai implementar o backend.
> Fontes: [Hearthy_contexto_projeto.md](Hearthy_contexto_projeto.md) (fonte da verdade), [arquitetura.md](arquitetura.md), [regras-de-negocio.md](regras-de-negocio.md) e o contrato em [api/openapi.yaml](api/openapi.yaml).

## 1. Princípios

- **Contrato primeiro.** A API segue `docs/api/openapi.yaml`. Quando o código existir, a documentação gerada deve bater com ele. Divergência vira pendência, não ajuste silencioso.
- **Produção desde o início.** Mesmas regras em local e em homologação. Sem atalhos de "depois arrumamos".
- **Módulos com fronteira.** Cada módulo tem `api` (público) e `internal` (privado). O teste `ModuleBoundaryTest` garante isso.
- **Dinheiro e Spark com garantia no banco.** Saldo nunca negativo, reserva nunca acima do saldo e webhooks idempotentes são regras de constraint e transação, não só de código.
- **Segurança desde o início.** XSS (saída escapada, política de conteúdo, nenhum HTML do usuário sem tratamento), SQL injection (só consultas parametrizadas), envio repetido (botão desabilitado no cliente e idempotência no servidor), CSRF nos cookies, limites de requisição.
- **Sem decisão inventada.** O que o contrato não define está listado na seção 7, para confirmação.

## 2. Ambiente local

- **Banco:** PostgreSQL 17 pelo `docker-compose.yml` (serviço `db`, `127.0.0.1:5432`, banco `hearthy`). Aceito por Laís para o desenvolvimento.
- **Migrações:** Flyway. Cada módulo cria as próprias tabelas em `db/migration`. Hoje existe só `V1__inicial.sql`, vazio.
- **Testes de integração:** Testcontainers com PostgreSQL real. Não usar H2.
- **E-mail:** Mailpit (`mail`, SMTP `127.0.0.1:1025`, interface `8025`) para verificação de e-mail e recuperação de senha.
- **Armazenamento de arquivos:** MinIO, local e em homologação, atrás da interface de S3. Decidido em 26/12/2026.
- **Perfil:** `local` (já existe em `application-local.yml`), `homologacao`, e produção com variáveis de ambiente.

## 3. Fases

Cada fase termina com testes passando e um contrato da Swagger que funciona de ponta a ponta. O frontend é ligado fase a fase.

### Fase 0: base
- Build e testes do Gradle (`./gradlew test`) passando. Os testes de arquitetura entram aqui.
- Flyway configurado, Testcontainers, perfis, endpoint `/v1/health` (já existe).
- Padrões transversais: cookies e CSRF, cabeçalhos de segurança (CSP, HSTS, `X-Content-Type-Options`), Problem Details (RFC 9457) com `code` fixo, cabeçalho `Idempotency-Key` (tabela e filtro), paginação por cursor, relógio do servidor injetável para testes de tempo.

### Fase 1: identidade (módulo `identity`)
- Cadastro, verificação de e-mail, entrar, sair, renovar token com rotação, sessões (máximo 5, a sexta encerra a mais antiga), bloqueio após 5 falhas, recuperação de senha.
- Senha com Argon2id. E-mail não revela se a conta existe.
- Limite de requisição por usuário nas rotas autenticadas e por IP em cadastro, entrada e recuperação.
- Sessão por cookie: `hearthy_session` (acesso, curto), `hearthy_refresh` (rotação, caminho `/v1/auth`), `hearthy_csrf` (legível, para o cabeçalho `X-CSRF-Token`). Todos `HttpOnly` exceto o CSRF, `Secure` e `SameSite=Strict`.
- Login com Google: feito agora com o Neon, sem esperar a AWS (ver decisoes.md, 27/12/2026). Vínculo pelo e-mail em minúsculas.
- Tabelas: `users`, `sessions`, `email_tokens`, `login_failures`.

### Fase 2: perfil e arquivos (módulos `profile`, `files`)
- Perfil, visibilidade do saldo (privado por padrão), lista de desejos com visibilidade por item.
- Upload em duas etapas: URL pré-assinada, depois `complete`. Validação de tipo e tamanho (10 MB, JPG/PNG/WebP) e redimensionamento no servidor.
- Tabelas: `profiles`, `wishlist_items`, `files`.

### Fase 3: onboarding, grupos e convites (módulos `groups`, `membership`, `plans`)
- Onboarding: pergunta de casal ou amigos, criação do primeiro grupo a partir do template.
- Grupos: criação conferida contra o limite de grupos criados do plano. Papéis: admin e membro, com as permissões das regras de negócio.
- Convite por link. Pedido de entrada pendente, aprovado ou recusado pelo admin. Limite do plano conferido na aprovação.
- Sucessão após 15 dias de inatividade do admin, só se houve atividade. Último membro que sai exclui o grupo.
- Arquivamento pessoal (60 dias sem interação) e exclusão (120 dias depois do arquivamento, 180 dias no total). Avisos em 30, 7 e 1 dia.
- Contagem de interação: mensagem, voto, criação de enquete e de data especial. Reação e leitura não contam. Histórico de interações por 90 dias.
- Tabelas: `groups`, `group_memberships`, `group_invites`, `group_interactions`, `plan_subscriptions`.

### Fase 4: conteúdo do grupo (módulos `chat`, `polls`, `calendar`, `letters`)
- Chat com histórico de 5 anos, apagar para todos, marca de editado, imagens. Tempo real por WebSocket STOMP, um tópico por grupo (`/topic/groups/{groupId}`).
- Enquetes com voto que pode mudar enquanto aberta.
- Datas especiais, ativadas pelo admin.
- Cartas: escolha de destinatário com grupo em comum, abertura agendada, anônimas sem resposta. Conteúdo cifrado no servidor (envelope, KMS).
- Tabelas: `messages`, `polls`, `poll_options`, `poll_votes`, `special_dates`, `letters`, `letter_answers`.

### Fase 5: economia (módulos `wallet`, `store`, `gifts`, `marketplace`)
- Ledger de Spark: sequencial, nunca negativo, reserva nunca acima do saldo.
- Compra por checkout do provedor. Crédito só no webhook confirmado. Estorno em até 7 dias, só se não houve gasto desde a compra, checado antes de pedir o estorno.
- Loja: itens de uso (várias unidades) e roupas do avatar (uma vez). Inventário.
- Presentes: débito ao enviar, aceite ou recusa, Spark devolvido se recusado.
- Marketplace: unidade sai do inventário ao anunciar. Ofertas reservam Spark e são liberadas ao cancelar ou recusar. Vendedor aprova cada venda. Cooldown de 24 horas por item e vendedor. Taxa paga pelo vendedor.
- Operações que movem Spark ou dinheiro exigem `Idempotency-Key`, guardada com o resultado.
- Tabelas: `spark_accounts`, `spark_ledger`, `items`, `inventory_units`, `worn_items`, `spark_packs`, `purchases`, `gifts`, `marketplace_bounds`, `listings`, `offers`, `offer_cooldowns`, `sales`.

### Fase 6: notificações, moderação e jobs
- Outbox e worker para e-mail e notificação em tempo real. Preferências por tipo e canal.
- Denúncias, bloqueios, banimento por CPF guardado só como HMAC.
- Exportação LGPD (ZIP com JSON e fotos), disponível 30 dias depois da exclusão.
- Jobs agendados com trava (`job_locks`): arquivamento, exclusão, avisos, sucessão, expiração de convites e de exportações.
- Backup diário com retenção de 7 dias, e logs de acesso por 6 meses. Esses dois itens são de infraestrutura, fora do código.
- Tabelas: `notification_preferences`, `outbox`, `notifications`, `reports`, `blocks`, `banned_cpfs`, `audit_log`, `job_locks`.

### Fase 7: área de administração e observabilidade
- Dois acessos: a entrada comum de usuários e uma entrada de administrador separada, que leva a uma tela específica. Detalhes a definir (pendência registrada).
- Observabilidade: métricas, logs estruturados e rastreamento, visíveis no painel de administração. O que monitorar e onde aparece a definir (pendência registrada).
- Os acessos de administrador usam sessão separada e exigem autenticação mais forte. A forma exata fica para definir.

## 4. Ligação com o frontend

Em paralelo, no frontend:
- **Onboarding (visual):** pergunta de casal ou amigos. Liga ao `/v1/me/onboarding` na fase 3.
- **Perfil:** liga ao `/v1/profiles` e `/v1/me/profile` na fase 2.
- **Entrar no grupo:** tela do convite (`/convite/:token`), ligada a `GET` e `POST /v1/invites/{token}` desde a fase 3.
- **Templates do novo grupo:** liga ao `/v1/group-templates` e `/v1/groups` na fase 3.
- **Login e cadastro:** as telas já existem. Ligam na fase 1 (decisão já registrada: "Entrar" e "Criar conta" ficam para o backend).

## 5. Verificações por fase

- Testes de unidade no domínio, sem Spring e sem banco.
- Testes de integração com PostgreSQL real (Testcontainers).
- `ModuleBoundaryTest` passando em toda fase.
- Contrato: cada rota da fase deve ter teste que confere o status e o `code` de erro da Swagger.

## 6. Ordem de execução

1. Fase 0 (base, com o build já verde).
2. Fase 1 em paralelo com o visual do onboarding e do perfil.
3. Fases 2 e 3, com o frontend ligado conforme cada uma.
4. Fases 4 e 5.
5. Fase 6.

## 7. Pontos para confirmar (não decididos)

Reunidos para uma decisão só. Laís pediu que o assistente pergunte em lote.

**Infraestrutura e acesso**
- Credenciais do Google (cliente OAuth) e domínio de retorno: a Laís cria no console do Google. Pendente para o login com Google.
- Hospedagem do banco na AWS: qual serviço (ex.: RDS) e quando migrar.
- Provedor de pagamento (pendência 23). O código depende só do webhook, então pode ser ligado depois.

**Propostas minhas no contrato, que o produto ainda não confirmou**
- Enums de notificação (`Notification.type`), de denúncia (`ReportInput.reason`, `targetType`) e de tipos de upload (`purpose`).
- Tipos de movimento do ledger (`LedgerEntry.kind`). Os nomes são propostos. Laís deve validar.
- Formato do estado de exportação (`ExportJob`) e de fotos de desejo.
- Premissa: sessão por cookie (decidido em 26/12/2026). Confirmar apenas a lista de cookies e os prazos de sessão.
- Premissa: custo em Spark sempre vem do servidor (`cost`), porque os valores são pendência 11, 12 e 13.

**Pendências já registradas**
- Pendência 2 (módulo `membership` depende de `plans`): não existe na lista de módulos. Resolver junto com a fase 3.
- Pendência 6 (prazo de compra depois de oferta aceita): o contrato diz que o valor reservado é consumido ao aceitar, então o prazo pode não ser necessário.
- Pendência 16 (mesma regra). Pendência 15 (taxa do marketplace e faixa de preço por item) bloqueia a fase 5.

## 8. Estado atual

- Backend: `Spring Boot 4.2.1`, Gradle, Java 21, PostgreSQL 17 com Flyway. Módulos com `package-info.java`. `V1` vazia, `V2__identidade.sql` com `users`, `sessions` e `email_tokens`.
- Fase 0 (base): parcial. Prontos: cabeçalhos de segurança, CSRF por duplo envio e `Origin`, Problem Details com `code` fixo, relógio injetável, Testcontainers. Faltam: `Idempotency-Key` e paginação por cursor.
- Fase 1 (identidade): parcial. Prontos: cadastro, verificação, reenvio, entrar com bloqueio, sair, renovação com rotação e detecção de reuso, máximo de 5 sessões, `/v1/me`. Limite de requisição (429) feito. Recuperação de senha por código também pronta, com endpoints e telas. Frontend ligado: entrar, cadastro, `/verificar-email` e `/recuperar-senha`, com botão desabilitado durante o envio. Falta: Google (adiado).
- Fase 3 (grupos): parcial. Prontos: criar, listar com cursor, detalhe, editar, excluir (lógico), sair, administradores, configurações, membros, convites com link, pedidos de entrada (aprovar e recusar) e limite do plano Grátis. Frontend ligado: tela inicial (`GET /v1/groups`, todas as páginas) e tela de convite (prévia e pedido). Faltam: arquivar, fixar, ordenar, calendário e paginação de membros.
- Notificações: parcial. Prontos: caixa de entrada com cursor, lida e todas lidas, preferências por tipo e canal (globais) e e-mail. Ligados: pedido de entrada e aprovação. Faltam: avisos de arquivamento e exclusão, mensagens, cartas e enquetes.
- Swagger (`docs/api/openapi.yaml`): escrita a partir do contrato. Ainda não validada pelo backend, porque o código não existe.
- Build e testes do backend: `./gradlew test` passou com 59 testes (unitários, integração com PostgreSQL real via Testcontainers e testes de fronteira de módulo).
