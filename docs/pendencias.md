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
2. Destino da lista de espera (há um `TODO` no código). Coletar e-mail também exige política de privacidade.
3. Domínio e hospedagem.
4. Endereço do site da Coutinho Lab's (preencher em `frontend/src/app/site-links.ts`; aparece como "em breve").
5. Canal de feedback: formulário ou e-mail (mesmo arquivo).
6. Texto final dos termos de uso e da política de privacidade (`/terms` e `/privacy` são provisórias).
7. Idade mínima para usar: não definida no contexto, por isso a página não cita idade.
8. Planos: a landing mostra os limites de grupos do contexto, com os nomes provisórios Grátis, Médio e Máximo e preço pago "a anunciar".
9. O botão "Entrar" é só um aviso de que o acesso ainda não abriu; não há login.
10. O nginx responde 200 também para endereços inexistentes (a tela 404 é do Angular). Rever antes de publicar.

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
