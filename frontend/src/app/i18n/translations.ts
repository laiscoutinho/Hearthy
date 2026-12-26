// Textos em rascunho, aguardando revisão (docs/pendencias.md).
// Nomes de produto e moeda (Hearthy, Spark) não são traduzidos.
const en = {
  pageTitle: 'Hearthy: closer to the people you already know',
  skipLink: 'Skip to content',
  languageLabel: 'Language',
  hero: {
    eyebrow: 'For couples, friends and long-distance hearts',
    title: 'A fire for the people you already know',
    lead: 'Come closer. Hearthy is a warm web space to share moments, play and keep memories with the people you love, near or far.',
    cta: 'Join the waitlist',
    secondary: 'See what’s inside',
    note: 'Still being built. There is a free plan in the making.',
    imageAlt: 'A campfire seen from above, with groups gathered around it',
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
    lead: 'Hearthy is still being built. This is what is planned.',
    items: [
      { icon: 'chat', title: 'Group chat', body: 'Messages and pictures, in real time. You can edit or delete what you sent.' },
      { icon: 'poll', title: 'Polls', body: 'Where to go, what to watch, who cooks. Anyone in the group can ask.' },
      { icon: 'calendar', title: 'Special dates', body: 'Keep the days that matter on the group calendar.' },
      { icon: 'letter', title: 'Letters', body: 'Write one, pick the day it opens, sign it or stay anonymous.' },
      { icon: 'game', title: 'Question games', body: 'Guided questions such as “how well do you know this person?”.' },
      { icon: 'avatar', title: 'Avatar and profile', body: 'Dress your avatar and decorate your profile your way.' },
      { icon: 'gift', title: 'Gifts', body: 'Send a surprise. It can be signed or anonymous.' },
      { icon: 'market', title: 'Marketplace', body: 'Sell and buy items using Spark only. No money between people.' },
      { icon: 'star', title: 'Wishlist', body: 'Show what you would love to get, and choose who can see it.' },
      { icon: 'clock', title: 'Retrospective', body: 'Look back on your month or year together.' },
      { icon: 'spark', title: 'Spark', body: 'The currency of Hearthy. Earn it by being active or buy it. It does not expire.' },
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
  waitlist: {
    title: 'Join the waitlist',
    body: 'Hearthy is still being built.',
    label: 'Your email',
    button: 'Join the waitlist',
    invalid: 'Enter a valid email address.',
    closed: 'The waitlist is not open yet, so your email was not saved or sent. Please come back soon.',
  },
  faq: {
    title: 'Questions you may have',
    items: [
      { q: 'Is Hearthy a dating app?', a: 'No. You do not meet strangers there. It is a space for people you already know, and it is not only for romance.' },
      { q: 'Can I use it by myself?', a: 'No. Hearthy is made for couples and groups.' },
      { q: 'Is it free?', a: 'There will be a free plan and paid plans. Spark, the in-app currency, can be earned or bought.' },
      { q: 'Is there a phone app?', a: 'Not for now. Hearthy runs in the browser.' },
      { q: 'When will it open?', a: 'There is no date yet. It is still being built.' },
      { q: 'Who can get into my group?', a: 'Someone with your invite link can ask to join. Only the group admin lets them in.' },
      { q: 'Are my photos and letters protected?', a: 'They are encrypted on the server while stored. It is not end-to-end encryption, so the server is able to open them.' },
    ],
  },
  plans: {
    title: 'Plans',
    lead: 'Start free. Plan names and paid prices are not final yet.',
    created: 'groups you can create',
    total: 'groups you can be in',
    soon: 'Price to be announced',
    items: [
      { name: 'Free', created: 2, total: 5, price: 'No cost' },
      { name: 'Medium', created: 8, total: 15, price: '' },
      { name: 'Max', created: 20, total: 30, price: '' },
    ],
    cta: 'Join the waitlist',
  },
  header: { access: 'Sign in', home: 'Hearthy, home page' },
  access: {
    title: 'The doors are not open yet',
    body: 'Hearthy is still being built, so there is no sign in for now. Soon this button will take you to your groups.',
    waitlist: 'See the waitlist',
    close: 'Close',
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
    body: 'The page you were looking for does not exist or has moved.',
    back: 'Back to the home page',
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
    eyebrow: 'Para casais, amigos e quem ama de longe',
    title: 'Uma fogueira para quem você já conhece',
    lead: 'Chega mais perto. O Hearthy é um espaço acolhedor na web para dividir momentos, brincar e guardar lembranças com quem você ama, perto ou longe.',
    cta: 'Entrar na lista de espera',
    secondary: 'Ver o que vai ter dentro',
    note: 'Ainda em construção. Vai ter um plano grátis.',
    imageAlt: 'Uma fogueira vista de cima, com grupos reunidos ao redor',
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
    lead: 'O Hearthy ainda está sendo construído. Isto é o que está planejado.',
    items: [
      { icon: 'chat', title: 'Chat do grupo', body: 'Mensagens e imagens, em tempo real. Dá para editar ou apagar o que você mandou.' },
      { icon: 'poll', title: 'Enquetes', body: 'Onde ir, o que assistir, quem cozinha. Qualquer pessoa do grupo pergunta.' },
      { icon: 'calendar', title: 'Datas especiais', body: 'Guarde no calendário do grupo os dias que importam.' },
      { icon: 'letter', title: 'Cartas', body: 'Escreva, escolha o dia em que ela abre, assine ou fique no anonimato.' },
      { icon: 'game', title: 'Jogos de perguntas', body: 'Perguntas guiadas como “quanto você conhece essa pessoa?”.' },
      { icon: 'avatar', title: 'Avatar e perfil', body: 'Vista seu avatar e decore seu perfil do seu jeito.' },
      { icon: 'gift', title: 'Presentes', body: 'Mande uma surpresa, assinada ou anônima.' },
      { icon: 'market', title: 'Marketplace', body: 'Venda e compre itens só com Spark. Nada de dinheiro entre pessoas.' },
      { icon: 'star', title: 'Lista de desejos', body: 'Mostre o que você adoraria ganhar e escolha quem pode ver.' },
      { icon: 'clock', title: 'Retrospectiva', body: 'Reveja o mês ou o ano de vocês.' },
      { icon: 'spark', title: 'Spark', body: 'A moeda do Hearthy. Você ganha estando ativo ou compra. Ela não expira.' },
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
  waitlist: {
    title: 'Lista de espera',
    body: 'O Hearthy ainda está sendo construído.',
    label: 'Seu e-mail',
    button: 'Entrar na lista de espera',
    invalid: 'Digite um e-mail válido.',
    closed: 'A lista de espera ainda não está aberta, então seu e-mail não foi salvo nem enviado. Volte em breve.',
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
    lead: 'Comece de graça. Os nomes dos planos e os preços pagos ainda não são finais.',
    created: 'grupos que você pode criar',
    total: 'grupos em que você pode estar',
    soon: 'Preço a anunciar',
    items: [
      { name: 'Grátis', created: 2, total: 5, price: 'Sem custo' },
      { name: 'Médio', created: 8, total: 15, price: '' },
      { name: 'Máximo', created: 20, total: 30, price: '' },
    ],
    cta: 'Entrar na lista de espera',
  },
  header: { access: 'Entrar', home: 'Hearthy, página inicial' },
  access: {
    title: 'As portas ainda não abriram',
    body: 'O Hearthy ainda está sendo construído, então por enquanto não há login. Em breve este botão vai te levar aos seus grupos.',
    waitlist: 'Ver a lista de espera',
    close: 'Fechar',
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
    body: 'A página que você procurava não existe ou mudou de lugar.',
    back: 'Voltar ao início',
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
