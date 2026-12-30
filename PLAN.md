# Plano de Projeto (v2): BatePonto

Aplicativo Android nativo, rápido e intuitivo para contagem de pontos em jogos de tabuleiro. O aparelho fica no centro da mesa com a tela voltada para cima, permitindo que cada jogador toque na sua área para pontuar.

---

## 1. Visão Geral e Identidade

- **Nome exibido:** BatePonto
- **Títulos na Google Play Store:**
  - **PT-BR:** `BatePonto: Placar de Mesa`
  - **EN:** `BatePonto: Board Game Score`
- **Identificador do pacote (`applicationId`):** `io.github.henriquebrisola.bateponto`
- **Repositório GitHub:** `https://github.com/henriquebrisola/bateponto`
- **URL do site / GitHub Pages:** `https://henriquebrisola.github.io/bateponto`
- **Stack Técnica:** Kotlin nativo + Jetpack Compose + Material 3
- **Arquitetura:** MVVM com estado reativo (`StateFlow`)
- **Persistência Local:** Jetpack DataStore (Preferences) + `kotlinx.serialization` (JSON) — leve, rápido e suficiente para o estado ativo da partida
- **Idiomas (i18n):** Inglês como padrão (`values/strings.xml`) e Português do Brasil (`values-pt-rBR/strings.xml`)

---

## 2. Requisitos Funcionais

### 2.1. Tela Inicial / Configuração de Partida (Setup)
- **Quantidade de jogadores:** Seleção livre (mínimo `1` jogador, sem limite fixo rígido).
- **Nomes:** Campo opcional para cada jogador.
- **Cores únicas e legíveis:**
  - Atribuição automática de uma cor distinta para cada jogador, com opção de troca manual.
  - **Validação:** Não permitir que dois jogadores utilizem a mesma cor simultaneamente.
  - **Geração dinâmica:** Caso a quantidade de jogadores exceda a paleta padrão, gerar novas cores distintas dinamicamente (variação de matiz HSL/HCT).
  - **Contraste automático:** Calcular automaticamente a luminância do fundo de cada bloco para alternar texto e pontuação entre claro e escuro (garantindo leitura confortável em cores como amarelo, ciano ou verde-limão).
- **Monetização:** Exibir banner do Google AdMob **apenas** nesta tela e em telas de configuração/menu, mantendo a tela de jogo completamente limpa.

### 2.2. Tela Principal de Jogo (Modo Imersivo)
- **Modo Imersivo (Edge-to-Edge):** Ocultar barras de status e navegação (*immersive sticky*, reveláveis com gesto na borda), respeitando o recorte de câmera (*display cutout*) para que rótulos e controles nunca sejam cortados.
- **Grade Dinâmica e Rolagem:**
  - A tela é dividida em blocos clicáveis proporcionais à quantidade de jogadores, adaptando-se automaticamente à orientação Retrato ou Paisagem (ex.: `1` jogador = tela cheia; `2` = metade/metade; `3+` = grade proporcional).
  - **Regra para números ímpares (3, 5, 7…):** Na última linha, o bloco restante expande para ocupar toda a largura disponível (sem espaços vazios).
  - **Rolagem para muitos jogadores:** Cada bloco mantém uma altura mínima confortável de toque (ex.: `~96dp`). Enquanto todos couberem na tela, a grade ocupa 100% da altura sem rolagem; ao ultrapassar a capacidade confortável da tela, a grade passa automaticamente a permitir **rolagem vertical**.
- **Orientação dos textos:** Todos os nomes e pontuações acompanham a orientação natural do aparelho (Retrato ou Paisagem), deixando o grupo escolher a melhor posição na mesa.
- **Interação de Pontuação:**
  - **Toque simples (Click):** Soma `+1` ponto imediatamente com feedback tátil leve (*haptic feedback*).
  - **Multi-touch:** Suporte a toques simultâneos em blocos diferentes (dois ou mais jogadores pontuando ao mesmo tempo).
  - **Toque longo (Long Press):** Abre um modal rápido de edição manual contendo:
    - Botões de atalho rápido logo no topo: `-1` (correção rápida de toque acidental), `-5`, `+5`, `+10`.
    - Campo numérico para digitar um valor exato ou aplicar soma/subtração personalizada.
- **Regras de Pontuação:**
  - Toda partida começa em `0`.
  - Pontuações **podem ficar negativas**.
- **Tela sempre acesa:** Manter `FLAG_KEEP_SCREEN_ON` ativo enquanto a tela de jogo estiver visível.

### 2.3. Lógica de Identificação por Iniciais Inteligentes *(Proposta Detalhada)*
Cada bloco exibe o identificador mais curto e inequívoco possível do jogador, seguindo as regras abaixo:

1. **Normalização prévia:** Remove espaços nas extremidades (`trim`) e colapsa múltiplos espaços internos em um único espaço.
2. **Jogadores sem nome:** Recebem automaticamente `P1`, `P2`, … (em EN) ou `J1`, `J2`, … (em PT-BR), numerados conforme sua ordem entre os jogadores sem nome.
3. **Comparação justa e segura:**
   - A comparação ignora maiúsculas/minúsculas e acentos (`Álex` e `Alex` são tratados como colisão de prefixo), preservando a grafia original na exibição.
   - O fatiamento usa **grapheme clusters** (`BreakIterator` no Android / `Intl.Segmenter` no protótipo web), garantindo que emojis ou letras com acento composto nunca sejam quebrados ao meio.
4. **Menor prefixo único:** Compara cada nome com os demais nomes ativos para encontrar o menor prefixo exclusivo:
   - `Laila` e `Henrique` → `L` e `H`
   - `Laila`, `Lucas` e `Henrique` → `La`, `Lu` e `H`
5. **Caso especial — um nome é prefixo exato de outro** (ex.: `Ana` e `Ana Clara`, ou `Lu` e `Lucas`):
   - O nome mais curto é exibido completo (`Ana` / `Lu`).
   - O nome mais longo avança até o primeiro caractere diferenciador não-espaço (`Ana C` / `Luc`). Se houver `Ana Clara` e `Ana Carolina`, continua diferenciando (`Ana Cl` e `Ana Ca`).
6. **Caso especial — nomes idênticos** (ex.: `Ana` e `Ana`, ou `Ana` e `ana`):
   - Em vez de gerar rótulos duplicados ou travar, exibe o nome (ou prefixo único frente aos demais jogadores) seguido de índice sequencial: `Ana 1` e `Ana 2`.
   - Exemplo combinado (`Ana`, `Ana`, `Arthur`, `Henrique`) → `Ana 1`, `Ana 2`, `Ar`, `H`.
7. **Proteção visual na UI:** Exibição em linha única (`maxLines = 1`) com redução automática de fonte (*auto-size*) e reticências (`Ellipsis`) como salvaguarda para prefixos muito longos.

### 2.4. Reorganização da Mesa (Drag and Drop)
- Permite reordenar os blocos na grade via **arrastar e soltar** para espelhar a posição física dos jogadores ao redor da mesa.
- Ativada exclusivamente por um modo dedicado no menu flutuante (evitando arrastos acidentais durante toques rápidos na partida), com indicação visual clara de que o modo de edição de posições está ativo e botão de "Concluir".
- Implementação em Compose com `Layout` customizado / `Column` + `Row` proporcionais (em vez de `LazyVerticalGrid`) para controle preciso da altura cheia, da expansão da última linha ímpar e da transição para rolagem.

### 2.5. Menu Flutuante e Gestão de Estado
- **Posicionamento do FAB:** Em vez de um botão fixo no canto inferior direito (que cobriria o bloco de um jogador), usar um **botão flutuante discreto centralizado na interseção dos blocos**; em layouts onde o centro cai dentro de um bloco (1 jogador ou grade com bloco central único), ancorar discretamente na borda superior central com margem segura do *cutout*.
- **Ações do menu:**
  1. **Reorganizar mesa** (ativa/desativa modo drag and drop).
  2. **Editar jogadores** (adicionar/remover jogadores, editar nomes e cores **sem perder as pontuações** dos jogadores mantidos).
  3. **Recomeçar contagem** (zera todas as pontuações para `0`, mantendo jogadores, posições e cores — com confirmação).
  4. **Nova partida / Redefinir jogadores** (retorna ao setup limpo — com confirmação).
  5. **Política de Privacidade** (abre a página hospedada no GitHub Pages) e **Preferências de Privacidade / Anúncios** (exibida automaticamente quando exigida pelo UMP SDK).
- **Persistência automática:** Salvar todo o estado (jogadores, nomes, cores, pontuações e ordem na grade) imediatamente após cada alteração. Ao fechar e reabrir o app, retomar exatamente do ponto em que parou.

---

## 3. Fases de Execução e Entregáveis

### Fase 1: Conceito Visual, Ícone e Protótipo Interativo
1. **Conceitos Visuais (2 a 3 propostas):** Gerar mockups estáticos com estilos distintos (ex.: Minimalista Flat, Contraste Alto / Neon Dark, Tabuleiro / Cartas Táteis), exibindo a tela de Setup e a tela de Jogo com 4 jogadores.
2. **Ícone Oficial:** Após aprovação do estilo escolhido, criar o ícone oficial do **BatePonto** alinhado à identidade visual — gerando camadas de *Adaptive Icon* do Android (foreground, background e monochrome) e versão `512x512 px` para a Google Play Store.
3. **Protótipo Interativo (HTML/CSS/JS):** Protótipo responsivo (Retrato e Paisagem) para validar em tempo real:
   - Grade dinâmica (incluindo ímpares expandidos e rolagem com muitos jogadores)
   - Contraste automático de cores
   - Toque simples (`+1`), *Long Press* (com `-1`, `-5`, `+5`, `+10` e entrada manual) e *Drag and Drop*
   - Algoritmo completo de **Iniciais Inteligentes** (incluindo casos de borda)

### Fase 2: Desenvolvimento Android (Kotlin + Jetpack Compose)
1. Estruturar o projeto Android **BatePonto** (`io.github.henriquebrisola.bateponto`), suporte bilíngue (EN / PT-BR) e ícone adaptativo oficial.
2. Implementar a camada de domínio + **testes unitários** cobrindo:
   - Algoritmo de iniciais inteligentes (colisões, prefixos exatos, duplicados, acentos, emojis e nomes vazios)
   - Unicidade de cores, geração dinâmica e cálculo de contraste
   - Regras de pontuação e edição de jogadores preservando placares
3. Implementar persistência local com DataStore + `kotlinx.serialization` (JSON).
4. Construir as telas de Setup, Jogo (modo imersivo, grade proporcional + rolagem, multi-touch, drag and drop, haptic feedback, keep screen on, FAB centralizado/seguro) e Modal de Edição de Pontos.
5. Integrar **Google AdMob** (usando IDs de teste durante o desenvolvimento, exibindo banner apenas nas telas de Setup/configurações) e **Google UMP SDK** para consentimento de privacidade/anúncios.

### Fase 3: Web, Privacidade e Publicação
1. **Landing Page + Política de Privacidade (GitHub Pages):**
   - Publicar página responsiva e bilíngue (PT-BR / EN) no repositório `henriquebrisola/bateponto` (`https://henriquebrisola.github.io/bateponto`), contendo seção/página dedicada à **Política de Privacidade** (declarando armazenamento exclusivamente local dos dados da partida e coleta de dados pelo SDK do Google AdMob).
   - *Nota:* O arquivo `https://henriquebrisola.github.io/app-ads.txt` já está configurado na raiz do domínio para outro app e será reutilizado automaticamente (etapa dispensada).
2. **Checklist de Publicação (AdMob + Google Play Console):**
   - Criação do app e do bloco Banner no **Google AdMob** e substituição dos IDs de teste pelos IDs de produção no build de release.
   - Configuração da ficha na **Google Play Console**:
     - Site do desenvolvedor apontando para `https://henriquebrisola.github.io/bateponto` (garantindo vínculo com o `app-ads.txt` da raiz).
     - Títulos localizados (`BatePonto: Placar de Mesa` / `BatePonto: Board Game Score`), descrição, capturas de tela e ícone `512x512`.
     - Público-alvo configurado fora de público infantil (< 13 anos / Families Policy).
     - Declaração de Segurança de Dados (*Data Safety*) e permissão `AD_ID` compatíveis com o Google AdMob.
     - Geração do `.aab` assinado (release), envio para revisão (e nota de teste fechado de 12 testadores por 14 dias caso a conta seja pessoal recente).
