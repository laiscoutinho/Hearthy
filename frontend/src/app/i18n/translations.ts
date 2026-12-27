// Textos em rascunho, aguardando revisão (docs/pendencias.md).
// Nomes de produto e moeda (Hearthy, Spark) não são traduzidos.
const en = {
  pageTitle: 'Hearthy: closer to the people you already know',
  skipLink: 'Skip to content',
  languageLabel: 'Language',
  hero: {
    eyebrow: 'For couples, friends and people far apart',
    title: 'Gather the people you love around one fire',
    lead: 'Hearthy is a private online space for your couple, your friends or your family. Share moments, play together, write letters and keep every memory in one warm place.',
    cta: 'Enter Hearthy',
    secondary: 'See what you will find inside',
    note: 'There will be a free plan. Groups are closed: only people the admin invites and approves get in.',
    imageAlt: 'A campfire seen from above, shaped like the three circles of the Hearthy logo, with people gathered around it',
  },
  feelings: {
    title: 'A place you want to come back to',
    lead: 'This is what Hearthy wants you to feel.',
    items: [
      { title: 'Connection', body: 'Small things shared every day keep you part of each other’s lives.' },
      { title: 'Coziness', body: 'Warm colors, a fire in the middle and no crowd of strangers around.' },
      { title: 'Closeness', body: 'Distance stays on the map. A letter or a message brings you back side by side.' },
      { title: 'Belonging', body: 'Your group has its own place, its own dates and its own stories.' },
    ],
  },
  about: {
    title: 'What is Hearthy',
    body: 'Hearthy is about connecting with people you already know, not about discovering strangers. Couples and small groups share light moments: chat, polls, special dates, letters and games.',
    note: 'Use it to talk, decide things together, remember what matters and surprise someone.',
  },
  inside: {
    title: 'What you will find inside',
    lead: 'Four kinds of things, each one made for a different moment of being close to someone.',
    groups: [
      {
        id: 'talk',
        title: 'Talk',
        lead: 'Conversations that do not get lost among a thousand notifications.',
        items: [
          { icon: 'chat', title: 'Group chat', body: 'Messages and pictures in real time. Edit or delete what you sent.', benefit: 'Everyone stays in the loop, in one place, without losing the thread.' },
          { icon: 'poll', title: 'Polls', body: 'Where to go, what to watch, who cooks. Anyone in the group can ask.', benefit: 'Decisions get made together in minutes, with no endless back-and-forth.' },
        ],
      },
      {
        id: 'remember',
        title: 'Remember',
        lead: 'What matters should not disappear in the middle of the everyday.',
        items: [
          { icon: 'calendar', title: 'Special dates', body: 'Keep anniversaries, trips and the days that matter on the group calendar.', benefit: 'Nobody misses the important date, and everyone sees it coming.' },
          { icon: 'letter', title: 'Letters', body: 'Write one, choose the day it opens, sign it or stay anonymous.', benefit: 'A message that waits for the right moment and is read when it matters.' },
          { icon: 'clock', title: 'Retrospective', body: 'Look back on your month or year together.', benefit: 'You see how much you have shared and feel that closeness again.' },
        ],
      },
      {
        id: 'play',
        title: 'Play',
        lead: 'Staying close also means having fun together.',
        items: [
          { icon: 'game', title: 'Question games', body: 'Guided questions such as “how well do you know this person?”.', benefit: 'Conversations start on their own, and you learn new things about each other.' },
          { icon: 'gift', title: 'Gifts', body: 'Send a surprise, signed or anonymous.', benefit: 'A small gesture that makes someone feel thought of, even from far away.' },
          { icon: 'star', title: 'Wishlist', body: 'Show what you would love to get and choose who can see it.', benefit: 'No more guessing: the people who love you know what to pick.' },
        ],
      },
      {
        id: 'you',
        title: 'You and your Spark',
        lead: 'Your presence shows up in the group, and the currency is yours to use.',
        items: [
          { icon: 'avatar', title: 'Avatar and profile', body: 'Dress your avatar and decorate your profile your way.', benefit: 'Your group sees you as you are, with your own style.' },
          { icon: 'market', title: 'Marketplace', body: 'Sell and buy items using only Spark. No money changes hands between people.', benefit: 'A way to trade among friends without money between people.' },
          { icon: 'spark', title: 'Spark', body: 'The Hearthy currency. Earn it by being active, or buy it. It does not expire.', benefit: 'Being active in your group gives something back.' },
        ],
      },
    ],
  },
  how: {
    title: 'How it works',
    steps: [
      { title: 'Light your fire', body: 'Create a group for you two or for your friends.' },
      { title: 'Call your people', body: 'Send an invite link. The group admin approves who gets in.' },
      { title: 'Stay around it', body: 'Chat, vote, write letters and gather memories.' },
    ],
  },
  audience: {
    title: 'Who it is for',
    items: [
      { title: 'Couples', body: 'A corner for the two of you, away from the noise.' },
      { title: 'Friends', body: 'The old group that wants to stay close and make plans.' },
      { title: 'Long distance', body: 'For people who live far apart and want to feel near.' },
    ],
    note: 'Hearthy is made for couples and groups, so it does not work for one person alone. It runs in the browser.',
  },
  safety: {
    title: 'A safer place to be yourself',
    items: [
      'You only get into a group after its admin approves you.',
      'Your Spark balance and your items are private unless you choose to show them.',
      'You can block people and report users, groups or content.',
      'You can export your data as a ZIP file.',
    ],
  },
  privacy: {
    title: 'Privacy, in plain words',
    stored: 'Photos and letters are encrypted on the server while they are stored.',
    notE2e: 'This is not end-to-end encryption: the server is able to open this content. That is what lets you recover your account by email without losing it.',
    scope: 'It protects your content if the database leaks. It does not protect it from the server itself.',
  },
  faq: {
    title: 'Questions you may have',
    items: [
      { q: 'Is Hearthy a dating app?', a: 'No. You do not meet strangers there. It is a space for people you already know, and it is not only for romance.' },
      { q: 'Is it possible to use it without anyone else?', a: 'No. Hearthy is made for couples and groups.' },
      { q: 'Is it free?', a: 'There will be a free plan and paid plans. Spark, the in-app currency, can be earned or bought.' },
      { q: 'Is there a phone app?', a: 'Not for now. Hearthy runs in the browser.' },
      { q: 'When will it open?', a: 'There is no date yet. It is still being built.' },
      { q: 'Who can get into my group?', a: 'Someone with your invite link can ask to join. Only the group admin lets them in.' },
      { q: 'Are my photos and letters protected?', a: 'They are encrypted on the server while stored. It is not end-to-end encryption, so the server is able to open them.' },
    ],
  },
  plans: {
    title: 'Plans',
    lead: 'Start free and grow as your fire grows.',
    created: 'groups you can create',
    total: 'groups you can be in',
    items: [
      { name: 'Free', tagline: 'To light the first spark', created: 2, total: 5, price: 'No cost' },
      { name: 'Flame', tagline: 'For a group that already gathers often', created: 8, total: 15, price: 'BRL 18.99' },
      { name: 'Bonfire', tagline: 'For big families and large groups', created: 20, total: 30, price: 'BRL 24.99' },
    ],
  },
  closing: {
    title: 'Your people are waiting by the fire',
    body: 'Enter Hearthy and find the group you already have.',
  },
  header: { access: 'Sign in', home: 'Hearthy, home page' },
  auth: {
    imageAlt: 'A happy couple looking at a phone with the Hearthy logo, warm light around them',
    imageAltGroup: 'Happy friends looking at a phone with the Hearthy logo, warm light around them',
    name: 'Name',
    email: 'Email',
    password: 'Password',
    or: 'or',
    google: 'Continue with Google',
    showPassword: 'Show password',
    hidePassword: 'Hide password',
  },
  login: {
    title: 'Sign in to Hearthy',
    lead: 'Welcome back. Use your email or continue with Google.',
    submit: 'Sign in',
    noAccount: 'New here?',
    createLink: 'Create an account',
    back: 'Back to the home page',
  },
  signup: {
    title: 'Create your account',
    lead: 'It takes a minute. Then you can invite the people you love.',
    submit: 'Create account',
    google: 'Sign up with Google',
    haveAccount: 'Already have an account?',
    loginLink: 'Sign in',
    back: 'Back to the home page',
  },
  footer: {
    tagline: 'A warm, private place for the people you love.',
    explore: 'Explore',
    legal: 'Legal',
    more: 'More',
    terms: 'Terms of use',
    privacy: 'Privacy',
    coutinhoLabs: 'Coutinho Lab’s website',
    feedback: 'Send feedback',
    soon: 'coming soon',
    ecosystem: 'Hearthy is part of the Coutinho Lab’s ecosystem.',
  },
  notFound: {
    title: 'This fire went out',
    body: 'The page you were looking for does not exist or has moved. No worries: we can light another fire together.',
    back: 'Back to the home page',
    signIn: 'Sign in to Hearthy',
  },
  terms: {
    title: 'Terms of use',
    pending: 'The terms of use are still being written. When you sign up, you will be asked to confirm that you have read and agree to them. They will cover the LGPD (Brazilian data protection law) and other applicable laws.',
  },
  privacyPage: {
    title: 'Privacy',
    pending: 'The full privacy policy is still being written. This is what has already been decided:',
    export: 'You will be able to export your data as a ZIP file with your information and photos.',
  },
};

export type Translation = typeof en;

const ptBR: Translation = {
  pageTitle: 'Hearthy: mais perto de quem você já conhece',
  skipLink: 'Pular para o conteúdo',
  languageLabel: 'Idioma',
  hero: {
    eyebrow: 'Para casais, amigos e quem está longe',
    title: 'Reúna quem você ama em volta de uma mesma fogueira',
    lead: 'O Hearthy é um espaço online e privado para o seu casal, seus amigos ou sua família. Dividam momentos, brinquem juntos, escrevam cartas e guardem cada lembrança num lugar aconchegante.',
    cta: 'Entrar no Hearthy',
    secondary: 'Ver o que vai ter dentro',
    note: 'Vai ter um plano grátis. Os grupos são fechados: só entra quem o admin convida e aprova.',
    imageAlt: 'Uma fogueira vista de cima, com o formato das três bolhas da logo do Hearthy, e pessoas reunidas ao redor',
  },
  feelings: {
    title: 'Um lugar para onde dá vontade de voltar',
    lead: 'É isto que o Hearthy quer fazer você sentir.',
    items: [
      { title: 'Conexão', body: 'Pequenas coisas divididas todo dia mantêm uma pessoa na vida da outra.' },
      { title: 'Aconchego', body: 'Cores quentes, uma fogueira no meio e nenhuma multidão de desconhecidos.' },
      { title: 'Aproximação', body: 'A distância fica no mapa. Uma carta ou uma mensagem põe vocês lado a lado.' },
      { title: 'Pertencimento', body: 'Seu grupo tem um lugar só dele, com as datas e as histórias de vocês.' },
    ],
  },
  about: {
    title: 'O que é o Hearthy',
    body: 'O Hearthy é sobre se conectar com quem você já conhece, não sobre descobrir desconhecidos. Casais e grupos pequenos dividem momentos leves: chat, enquetes, datas especiais, cartas e jogos.',
    note: 'Serve para conversar, decidir as coisas juntos, lembrar do que importa e surpreender alguém.',
  },
  inside: {
    title: 'O que vai ter lá dentro',
    lead: 'Quatro tipos de coisa, cada uma feita para um momento diferente de estar perto de alguém.',
    groups: [
      {
        id: 'talk',
        title: 'Conversar',
        lead: 'Conversas que não se perdem entre mil notificações.',
        items: [
          { icon: 'chat', title: 'Chat do grupo', body: 'Mensagens e imagens em tempo real. Dá para editar ou apagar o que você mandou.', benefit: 'Todo mundo fica por dentro, num lugar só, sem perder o fio da conversa.' },
          { icon: 'poll', title: 'Enquetes', body: 'Onde ir, o que assistir, quem cozinha. Qualquer pessoa do grupo pode perguntar.', benefit: 'As decisões saem juntos em minutos, sem ficar indo e vindo de mensagem.' },
        ],
      },
      {
        id: 'remember',
        title: 'Lembrar',
        lead: 'O que importa não pode sumir no meio do dia a dia.',
        items: [
          { icon: 'calendar', title: 'Datas especiais', body: 'Guarde aniversários, viagens e os dias que importam no calendário do grupo.', benefit: 'Ninguém esquece a data importante, e todo mundo vê ela chegando.' },
          { icon: 'letter', title: 'Cartas', body: 'Escreva, escolha o dia em que ela abre, assine ou fique no anonimato.', benefit: 'Uma mensagem que espera o momento certo e é lida quando importa.' },
          { icon: 'clock', title: 'Retrospectiva', body: 'Reveja o mês ou o ano de vocês.', benefit: 'Você vê quanto já compartilharam e sente de novo aquela proximidade.' },
        ],
      },
      {
        id: 'play',
        title: 'Brincar',
        lead: 'Ficar perto também é se divertir juntos.',
        items: [
          { icon: 'game', title: 'Jogos de perguntas', body: 'Perguntas guiadas como “quanto você conhece essa pessoa?”.', benefit: 'As conversas começam sozinhas, e vocês descobrem coisas novas um do outro.' },
          { icon: 'gift', title: 'Presentes', body: 'Mande uma surpresa, assinada ou anônima.', benefit: 'Um gesto pequeno que faz alguém se sentir lembrado, mesmo de longe.' },
          { icon: 'star', title: 'Lista de desejos', body: 'Mostre o que você adoraria ganhar e escolha quem pode ver.', benefit: 'Chega de chutar: quem te ama sabe o que escolher.' },
        ],
      },
      {
        id: 'you',
        title: 'Você e seu Spark',
        lead: 'Sua presença aparece no grupo, e a moeda é sua para usar.',
        items: [
          { icon: 'avatar', title: 'Avatar e perfil', body: 'Vista seu avatar e decore seu perfil do seu jeito.', benefit: 'Seu grupo te vê do seu jeito, com o seu estilo.' },
          { icon: 'market', title: 'Marketplace', body: 'Venda e compre itens só com Spark. Nada de dinheiro entre pessoas.', benefit: 'Uma forma de trocar entre amigos sem dinheiro passando de mão em mão.' },
          { icon: 'spark', title: 'Spark', body: 'A moeda do Hearthy. Você ganha estando ativo ou compra. Ela não expira.', benefit: 'Participar do grupo devolve algo para você.' },
        ],
      },
    ],
  },
  how: {
    title: 'Como funciona',
    steps: [
      { title: 'Acenda sua fogueira', body: 'Crie um grupo para vocês dois ou para os amigos.' },
      { title: 'Chame sua gente', body: 'Mande um link de convite. O admin do grupo aprova quem entra.' },
      { title: 'Fiquem por perto', body: 'Conversem, votem, escrevam cartas e juntem lembranças.' },
    ],
  },
  audience: {
    title: 'Para quem é',
    items: [
      { title: 'Casais', body: 'Um cantinho para vocês dois, longe do barulho.' },
      { title: 'Amigos', body: 'A turma de sempre que quer continuar junta e fazer planos.' },
      { title: 'Longa distância', body: 'Para quem mora longe e quer se sentir perto.' },
    ],
    note: 'O Hearthy é feito para casais e grupos, então não funciona para uma pessoa sozinha. Funciona no navegador.',
  },
  safety: {
    title: 'Um lugar mais seguro para ser você',
    items: [
      'Você só entra num grupo depois que o admin aprova.',
      'Seu saldo de Spark e seus itens são privados, a não ser que você queira mostrar.',
      'Dá para bloquear pessoas e denunciar usuários, grupos ou conteúdos.',
      'Você pode exportar seus dados em um arquivo ZIP.',
    ],
  },
  privacy: {
    title: 'Privacidade, sem rodeios',
    stored: 'Fotos e cartas são cifradas no servidor enquanto ficam armazenadas.',
    notE2e: 'Não é criptografia ponta a ponta: o servidor consegue abrir esse conteúdo. É isso que permite recuperar a conta por e-mail sem perder nada.',
    scope: 'Isso protege o conteúdo se o banco de dados vazar. Não protege do próprio servidor.',
  },
  faq: {
    title: 'Dúvidas que você pode ter',
    items: [
      { q: 'O Hearthy é um app de namoro?', a: 'Não. Ali não se conhece desconhecido. É um espaço para quem você já conhece, e não é só para romance.' },
      { q: 'Dá para usar sem mais ninguém?', a: 'Não. O Hearthy é feito para casais e grupos.' },
      { q: 'É de graça?', a: 'Vai ter um plano grátis e planos pagos. O Spark, a moeda da plataforma, pode ser ganho ou comprado.' },
      { q: 'Tem aplicativo de celular?', a: 'Por enquanto não. O Hearthy funciona no navegador.' },
      { q: 'Quando abre?', a: 'Ainda não há data. Está sendo construído.' },
      { q: 'Quem consegue entrar no meu grupo?', a: 'Quem tiver o link de convite pode pedir para entrar. Só o admin do grupo libera.' },
      { q: 'Minhas fotos e cartas ficam protegidas?', a: 'Elas são cifradas no servidor enquanto ficam guardadas. Não é criptografia ponta a ponta, então o servidor consegue abrir.' },
    ],
  },
  plans: {
    title: 'Planos',
    lead: 'Comece de graça e cresça junto com a sua fogueira.',
    created: 'grupos que você pode criar',
    total: 'grupos em que você pode estar',
    items: [
      { name: 'Grátis', tagline: 'Para acender a primeira faísca', created: 2, total: 5, price: 'Sem custo' },
      { name: 'Chama', tagline: 'Para um grupo que já se reúne com frequência', created: 8, total: 15, price: 'R$ 18,99' },
      { name: 'Fogueira', tagline: 'Para famílias grandes e grupos numerosos', created: 20, total: 30, price: 'R$ 24,99' },
    ],
  },
  closing: {
    title: 'Sua gente já está esperando ao redor do fogo',
    body: 'Entre no Hearthy e encontre o grupo que vocês já têm.',
  },
  header: { access: 'Entrar', home: 'Hearthy, página inicial' },
  auth: {
    imageAlt: 'Um casal feliz olhando para o celular com a logo do Hearthy, com luz quente ao redor',
    imageAltGroup: 'Amigos felizes olhando para o celular com a logo do Hearthy, com luz quente ao redor',
    name: 'Nome',
    email: 'E-mail',
    password: 'Senha',
    or: 'ou',
    google: 'Continuar com Google',
    showPassword: 'Mostrar senha',
    hidePassword: 'Ocultar senha',
  },
  login: {
    title: 'Entrar no Hearthy',
    lead: 'Que bom ver você de novo. Entre com seu e-mail ou continue com o Google.',
    submit: 'Entrar',
    noAccount: 'Ainda não tem conta?',
    createLink: 'Criar conta',
    back: 'Voltar ao início',
  },
  signup: {
    title: 'Crie sua conta',
    lead: 'Leva um minuto. Depois você convida as pessoas que ama.',
    submit: 'Criar conta',
    google: 'Cadastrar com Google',
    haveAccount: 'Já tem conta?',
    loginLink: 'Entrar',
    back: 'Voltar ao início',
  },
  footer: {
    tagline: 'Um lugar acolhedor e privado para quem você ama.',
    explore: 'Explore',
    legal: 'Legal',
    more: 'Mais',
    terms: 'Termos de uso',
    privacy: 'Privacidade',
    coutinhoLabs: 'Site da Coutinho Lab’s',
    feedback: 'Enviar feedback',
    soon: 'em breve',
    ecosystem: 'Hearthy faz parte do ecossistema da Coutinho Lab’s.',
  },
  notFound: {
    title: 'Essa fogueira apagou',
    body: 'A página que você procurava não existe ou mudou de lugar. Tudo bem: a gente acende outra fogueira juntos.',
    back: 'Voltar ao início',
    signIn: 'Entrar no Hearthy',
  },
  terms: {
    title: 'Termos de uso',
    pending: 'Os termos de uso ainda estão sendo escritos. No cadastro, você vai confirmar que leu e concorda com eles. Eles vão tratar da LGPD e das demais leis aplicáveis.',
  },
  privacyPage: {
    title: 'Privacidade',
    pending: 'A política de privacidade completa ainda está sendo escrita. Isto é o que já foi decidido:',
    export: 'Você vai poder exportar seus dados em um arquivo ZIP com suas informações e fotos.',
  },
};

export const translations = { en, 'pt-BR': ptBR };

export type Language = keyof typeof translations;
