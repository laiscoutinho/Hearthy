# Hearthy: arquitetura

> Extraído do [contexto do projeto](Hearthy_contexto_projeto.md), que é a fonte da verdade. Ao mudar uma decisão, atualize os dois.

## 11. Arquitetura técnica

**Stack**
- Backend: Java com Spring Boot.
- Frontend: Angular, em TypeScript.
- Banco: PostgreSQL.
- Hospedagem: AWS, com aplicação em contêineres Docker (ECS). Imagens no ECR.
- Armazenamento de fotos: protocolo S3, com URL pré-assinada.
- E-mail: SMTP, com o SES como provedor.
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
