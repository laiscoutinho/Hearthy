# Hearthy: regras de negócio

> Extraído do [contexto do projeto](Hearthy_contexto_projeto.md), que é a fonte da verdade. Ao mudar uma decisão, atualize os dois.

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
- Recuperação de senha por código de 6 dígitos no e-mail. Trocar a senha encerra as sessões da conta.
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
