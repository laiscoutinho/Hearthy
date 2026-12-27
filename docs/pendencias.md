# Hearthy: pendências

> Extraído do [contexto do projeto](Hearthy_contexto_projeto.md), que é a fonte da verdade. Ao mudar uma decisão, atualize os dois.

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

## Ambiguidades no contexto

Registradas sem resolver.

1. A introdução do contexto diz que a seção 17 lista as decisões substituídas, mas é a seção 16.
2. O módulo `membership` depende de `plans`, que não existe na lista de módulos.
3. A seção 9 cifra "fotos e cartas". O documento técnico antigo cifrava todo o conteúdo (chat, enquetes e datas também). Vale o contexto, mas convém confirmar.
4. Arquivamento: a seção 4 diz que após 60 dias o grupo é arquivado "para todos" e também que arquivar é pessoal.
5. Datas especiais: a seção 5 diz que qualquer membro cria, e a seção 6 as lista entre os gastos de Spark. Não está claro se criar tem custo.
6. Pendência 16 (prazo de compra depois de oferta aceita): a seção 15 diz que o valor reservado é consumido ao aceitar, o que dispensaria o prazo.
7. A tabela de módulos não diz a que módulo pertencem `plan_subscriptions`, `group_interactions` e outras tabelas da seção 11.
8. A seção 11 chama `laiscoutinho/hearted` de repositório do frontend, mas ele também recebeu o backend.
9. As seções 10, 12 e 15 não entraram nos arquivos divididos. Estão só no contexto.
10. A seção 17 cita o arquivo de memória `/areas/hearted.md`, que não existe neste repositório.
11. A seção 3 deixa acessibilidade e redução de movimento como "ainda não definidos". A landing já as respeita, mas a regra para o produto continua em aberto.

---

## Pendências da landing page

1. Revisar os textos em inglês e em português (são rascunho).
2. Lista de espera removida a pedido de Laís (26/12/2026): o acesso passa pelo botão "Entrar". Não há destino de e-mail.
3. Domínio e hospedagem.
4. Endereço da Coutinho Lab's: preenchido com https://www.coutinholabs.com/ (`frontend/src/app/site-links.ts`).
5. Canal de feedback: formulário ou e-mail (mesmo arquivo).
6. Texto final dos termos de uso e da política de privacidade (`/terms` e `/privacy` são provisórias).
7. Idade mínima para usar: não definida no contexto, por isso a página não cita idade.
8. Planos: nomes provisórios Grátis, Chama e Fogueira (no lugar de Médio e Máximo, a pedido de Laís). Os limites de grupos (2/5, 8/15, 20/30) também são provisórios.
9. Entrar: os botões levam à rota `/entrar`, que mostra as opções Google e e-mail, ainda sem ação. Login e cadastro não estão ligados (sem autenticação no frontend nem no backend nesta etapa).
11. Paleta sem cor fria: a cor fria provisória (item 16) entra no gradiente da faixa de planos. Confirmar se entra na marca.
12. Acesso: o FAQ diz "Quando abre? Ainda não há data", o que conflita com "já deixei disponível". Confirmar o texto.
13. Bandeiras do seletor de idioma: resolvido em 26/12/2026, bandeira dos Estados Unidos para o inglês (decisão de Laís).
10. O nginx responde 200 também para endereços inexistentes (a tela 404 é do Angular). Rever antes de publicar.
14. Preço do plano Chama: R$ 18,99 e da Fogueira: R$ 24,99 (decisão de Laís). Falta definir se é mensal ou pagamento único, e confirmar o formato em inglês (`BRL 18.99`, hoje na página).
15. Plano em destaque: o Chama está marcado como recomendado (visual). Confirmar se é essa a escolha.
16. Cor fria da marca: `#1d4f5c` (azul-petróleo), usada no gradiente da faixa de planos. É provisória, aguarda aprovação.
17. Imagens das funcionalidades: os cartões têm um espaço reservado (gradiente com ícone). Os prints do site entram depois, substituindo o bloco pelo `<img>`.
18. Fluxo de login: as telas `/entrar` e `/cadastro` estão montadas, mas não fazem nada ao enviar. Falta a ação dos botões Google e Entrar/Criar conta e a escolha do provedor de autenticação.
19. Fotos do painel das telas de entrada e cadastro. Cadastro (grupo, fogueira à noite): salva em `frontend/public/img/auth-grupo.jpg`, aprovada por Laís. Entrar (casal de mulheres na cama, celular virado para elas): pendente. A primeira versão não deu certo porque elas não olhavam para a tela; falta nova geração com outro enquadramento, e o arquivo deve ser `frontend/public/img/auth-casal.jpg`.
20. Textos novos da página 404 e das telas de entrada e cadastro (ex.: "Tudo bem: a gente acende outra fogueira juntos", "Que bom ver você de novo"). Confirmar ou trocar.
21. Pontos a decidir nas telas de entrada e cadastro: "Esqueci a senha" e checkbox de aceite dos termos no cadastro. Hoje nenhum deles existe. O mostrar/ocultar senha já está pronto.
22. Seletor de idioma: o botão mostra só a bandeira; o nome do idioma fica no rótulo acessível e no menu. Confirmar.
23. Tela inicial (`/inicio`, visual, sem autenticação): os grupos são exemplos fixos em `frontend/src/app/i18n/locales/*.json` ("Nós dois", "Turma da faculdade", "Primos", "Clube do livro"). Confirmar se os nomes ficam ou se a tela começa vazia.
24. Tela inicial: o contexto diz "lareira vista de cima" e, logo abaixo, "não há visão de cima". Implementei a câmera no centro, com o anel levemente inclinado. Confirmar.
25. Tela inicial: o grupo que fica atrás da fogueira pode ficar escondido pelo fogo. Confirmar se a lareira deve ficar menor ou mais baixa.
26. Tela inicial: abrir o grupo ainda não tem ação (o painel só seleciona e mostra os dados). Fixar e reordenar também não são salvos.
27. Cabeçalho depois do login: a tela inicial (`/inicio`) não mostra mais o cabeçalho nem o rodapé do site, porque é rota privada. Falta definir o cabeçalho do app logado (perfil, sair) quando a autenticação existir.
28. Ações do painel da direita na tela inicial: "Novo grupo", "Cartas" e "Loja" são sugestão, sem ação. Confirmar quais ficam e o destino de cada um.
29. Notificações: o sino mostra o total de notificações (soma dos grupos, hoje de exemplo), mas ainda não tem lista. O conteúdo depende do back-end.
30. Ficha do grupo (painel da esquerda) e ações (painel da direita): notificações, data de criação, pessoas e fixados vêm dos grupos de exemplo. Confirmar se entra outra informação, como saldo de Spark ou próximas datas especiais.
31. Anel da tela inicial: com seis grupos, dois de cada lado ficam sobrepostos na projeção (sobretudo no celular). Confirmar se aceita ou se o anel deve ser mais aberto.
32. Ícone do grupo na ficha da tela inicial: hoje mostra a inicial do nome em círculo colorido, porque ainda não existe upload de imagem do grupo. Confirmar se o grupo terá foto própria, e de onde ela vem (upload, avatar padrão ou inicial).
33. Cabeçalho da tela inicial: Spark (120) é valor de exemplo. "Sair", "Entrar no grupo", perfil, loja, "Novo grupo" e "Cartas" ainda não têm ação. Confirmar o texto de "Entrar no grupo" (entrar, participar ou outro) e o que cada um faz.
34. Idiomas: a interface tem inglês (padrão), português do Brasil e espanhol. O espanhol foi escrito sem revisão nativa; pedir revisão antes de publicar. Os textos ficam em `frontend/src/app/i18n/locales/` (en, pt-BR, es).
35. Dados de exemplo da ficha: quem é admin de cada grupo e quando cada pessoa esteve ativa ("hoje", "ontem", "há N dias") são valores fixos de exemplo. Depende do back-end (papel de admin e último acesso).
36. Imagem padrão do grupo: a inicial do nome ainda aparece; a troca por outro visual não foi aplicada. Proposta: círculo em gradiente quente-frio com um ícone (coração para casal, ícone de grupo para amigos). Confirmar antes de aplicar.
37. Revelar o fogo: ao arrastar a lareira, o fogo aparece por cima do anel (em repouso fica em 16% de opacidade). Confirmar a intensidade e se deve aparecer também ao usar o teclado ou só com o ponteiro.
38. Limite do CSS da tela inicial: o orçamento de estilo por componente do Angular passou de 8 kB para 10 kB em `frontend/angular.json`, porque `home.css` tem cerca de 9 kB. Alternativa: enxugar o CSS.

---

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
