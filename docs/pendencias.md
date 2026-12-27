# Hearthy: pendências

> Extraído do [contexto do projeto](Hearthy_contexto_projeto.md), que é a fonte da verdade. Ao mudar uma decisão, atualize os dois.
>
> Itens já decididos estão em [decisoes.md](decisoes.md). Aqui ficam só os que faltam. Os números são os da lista original, para manter a rastreabilidade.

## 13. Pendências

**Técnicas**
3. Eventos que notificam por padrão.
4. Acessibilidade e desempenho do carrossel da fogueira. Laís pediu sugestões do assistente.

**Produto**
5. Perguntas do onboarding além de "casal ou amigos" (a primeira pergunta já está decidida, ver `decisoes.md`) e o que cada resposta define.
6. Fluxo completo das perguntas em jogo nas cartas.
7. Retrospectiva: formato final e número mínimo de interações.
10. Papel de parede e temas: quantidade e critérios.

**Valores (definidos pelo produto)**
11. Valores exatos de Spark por ofensiva (o princípio já está decidido: diário dá 1, marcos dão mais).
12. Custo das cartas, das datas especiais, da retrospectiva e dos itens.
13. Pacotes de Spark e preços em dólar e em real.
15. Taxa do marketplace e faixa de preço por item.
16. Prazo de compra depois de oferta aceita: não definido.

**Jurídicas e de marca**
17. Base legal do CPF no banimento (LGPD).
18. Direito de arrependimento em compra de bem digital (CDC).
19. Prazo de retenção de logs (Marco Civil da Internet).
20. Termos de uso e política de privacidade: texto final. Laís pediu que eu escreva a versão inicial, com o conteúdo básico e necessário, a ser revisada.
23. Provedor de pagamento: escolha do site externo. O código depende só do webhook. Laís adiou essa decisão.

**Adiadas por decisão de Laís (26/12/2026)**
- Login com Google: depois do banco hospedado na AWS. Precisa das credenciais do Google e do domínio de retorno.
- Área de administração: como é a tela de entrada de administrador, o que ela mostra e quem tem acesso.
- Observabilidade: o que monitorar, onde aparece na plataforma e no painel de administração.

---

## Pendências do backend (grupos e notificações)

- E-mail de notificação é enviado dentro da transação e falha só vira log. Próximo passo: outbox ou envio depois do commit.
- `Retry-After` ainda não é enviado nas respostas 429.
- Paginação de membros e de pedidos de entrada.
- Convites guardados em texto puro. Avaliar hash com busca por prefixo se o vazamento do banco virar preocupação.
- Purga definitiva de grupos apagados (120 dias após arquivar) e avisos de arquivamento (30/7/1 dias).
- `unreadCount`, `lastInteractionAt`, `pinned`, `archived`, `myOrder`: endpoints de arquivar, fixar e ordenar ainda não existem.
- Endpoint de calendário (`PUT /calendar`) e `PATCH /settings` com `membersCanInvite` já existem; o módulo de calendário ainda não.
- Notificações só em pt-BR. Precisam de i18n no backend ou chave de texto.
- Dados de exemplo (seed) no banco, perfil `local`, ainda não criados.
- Frontend: a tela de configurações (`/configuracoes`) liga `GET`/`PUT /v1/me/notification-preferences`. A tela inicial (`/inicio`) carrega `GET /v1/groups` em todas as páginas, e a tela de convite (`/convite/:token`) usa a prévia e o pedido. Não há mais grupos de exemplo no código.
- Frontend, sem endpoint ainda: fixar e ordenar grupos ficam só nesta visita (somem ao recarregar). O Spark mostra 0. A ficha não mostra pessoas nem o admin, porque a API ainda não devolve esses dados.
- Convite sem sessão: a tela pede para entrar, mas não volta ao convite depois do login. Falta um parâmetro de retorno na entrada.
- Telas de convite e tela inicial não foram conferidas no navegador (só testes e build). Com a API fora, a tela inicial mostra o estado de erro.
- Tela de configurações ainda não foi conferida no navegador (só testes e build).
- Aviso de depreciação do javac em `NotificationsService` não foi analisado.

## Pendências do backend (identidade)

Decididas por mim e registradas em `decisoes.md`. Laís pode mudar depois.

- Limites de requisição (429) feitos, em memória e por janela fixa: cadastro 20 por hora por IP; entrada 30 por 15 minutos por IP e 10 por 15 minutos por e-mail; reenvio 20 por hora por IP e 3 por hora por e-mail. Pendente: o contador é local, então com várias instâncias precisa de Redis ou do banco. O cabeçalho `Retry-After` também ainda não é enviado.
- Atrás de proxy, o IP vem de `getRemoteAddr()`. Falta configurar o encaminhamento de cabeçalhos (`server.forward-headers-strategy`) antes da homologação.
- Frontend: a tela de entrada, o cadastro e `/verificar-email` já usam a API. A tela inicial também, desde a fase 3 (ver acima).
- Endereço do backend está fixo em `frontend/src/app/core/api.ts` (`http://localhost:8080/v1`). Em homologação precisa virar configuração de build.
- Recuperação de senha: não está no contrato. Decidi adiar até a fase de perfil, para não criar fluxo sem tela.
- `Account.locale` e `Account.isAdmin`: não preenchidos ainda. `isAdmin` depende da área de administração, adiada.
- Login com Google: adiado até o banco estar na AWS, como decidido.
- Cabeçalho `Idempotency-Key` e paginação por cursor: ainda não existem no código. Entram antes da fase 3 (grupos).

## Ambiguidades no contexto

Registradas sem resolver.

2. O módulo `membership` depende de `plans`, que não existe na lista de módulos. Laís quer resolver junto.
3. A seção 9 cifra "fotos e cartas". O documento técnico antigo cifrava todo o conteúdo (chat, enquetes e datas também). Vale o contexto, mas convém confirmar.
6. Pendência 16 (prazo de compra depois de oferta aceita): a seção 15 diz que o valor reservado é consumido ao aceitar, o que dispensaria o prazo.
7. A tabela de módulos não diz a que módulo pertencem `plan_subscriptions`, `group_interactions` e outras tabelas da seção 11.
9. As seções 10, 12 e 15 não entraram nos arquivos divididos. Estão só no contexto.

---

## Pendências da landing page

3. Domínio e hospedagem. Laís vai ver depois.
6. Texto final dos termos de uso e da política de privacidade (`/terms` e `/privacy` são provisórias). Laís pediu que eu escreva a versão inicial, com o conteúdo necessário, e a atualize com regularidade. Revisão jurídica final continua pendente.
17. Imagens das funcionalidades: os cartões usam um espaço reservado (gradiente com ícone). Os prints do site entram depois, no lugar do bloco, com `<img>`. Laís disse "por enquanto pode ser assim", mas quer rever depois.
23. Tela inicial: estado vazio, para quando não há grupos. Os grupos de exemplo ficam por enquanto.
26. Tela inicial: abrir o grupo ainda não tem ação (o painel só seleciona e mostra os dados). Fixar e reordenar também não são salvos.
28. Ações do painel da direita na tela inicial: "Novo grupo", "Cartas" e "Loja" são sugestão, sem ação. Confirmar quais ficam e o destino de cada um.
29. Notificações: o sino mostra o total de notificações (soma dos grupos, hoje de exemplo), mas ainda não tem lista. O conteúdo depende do back-end.
30. Ficha do grupo (painel da esquerda) e ações (painel da direita): notificações, data de criação, pessoas e fixados vêm dos grupos de exemplo. Confirmar se entra outra informação, como saldo de Spark ou próximas datas especiais.
31. Anel da tela inicial: com seis grupos, dois de cada lado ficam sobrepostos na projeção (sobretudo no celular). Na versão atual do celular, a ficha cobre o centro do anel. Confirmar se aceita ou se o anel deve ser mais aberto.
32. Ícone do grupo na ficha da tela inicial: hoje mostra a inicial do nome em círculo colorido, porque ainda não existe upload de imagem do grupo. Confirmar se o grupo terá foto própria, e de onde ela vem (upload, avatar padrão ou inicial).
33. Cabeçalho da tela inicial: Spark (120) é valor de exemplo. "Entrar no grupo", perfil, loja, "Novo grupo" e "Cartas" ainda não têm ação. Confirmar o texto de "Entrar no grupo" (entrar, participar ou outro) e o que cada um faz.
