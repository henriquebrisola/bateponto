# Checklist Prático de Publicação — BatePonto

Guia passo a passo para ativar o site no GitHub Pages, configurar os IDs reais do Google AdMob, gerar o `.aab` assinado e publicar o **BatePonto** na Google Play Store.

---

## 1. Ativar o GitHub Pages (Site + Política de Privacidade)

1. Acesse o repositório no GitHub: `https://github.com/henriquebrisola/bateponto`.
2. Vá em **Settings → Pages**.
3. Em **Build and deployment**:
   - **Source:** `Deploy from a branch`
   - **Branch:** `main` · **Folder:** `/docs`
   - Clique em **Save**.
4. Aguarde ~1–2 minutos e verifique se ambas as URLs abrem normalmente:
   - Landing Page: `https://henriquebrisola.github.io/bateponto/`
   - Política de Privacidade: `https://henriquebrisola.github.io/bateponto/privacy.html`

> **Nota sobre `app-ads.txt`:** Como `https://henriquebrisola.github.io/app-ads.txt` já está ativo na raiz do seu domínio para outro aplicativo, **não é necessário criar um novo arquivo**. Basta informar `https://henriquebrisola.github.io/bateponto` como site do desenvolvedor na Play Console para que o AdMob valide o arquivo automaticamente.

---

## 2. Configurar o Google AdMob (Produção + UMP)

1. Acesse o [Google AdMob](https://apps.admob.com/) → **Apps → Adicionar app**:
   - Plataforma: **Android**
   - Já listado na loja? Marque **Não** inicialmente (depois de publicado na Play Store, vincule o app ao registro da loja).
   - Nome do app: `BatePonto`
   - Copie o **ID do aplicativo** gerado (formato `ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY`).
2. Crie o bloco de anúncio Banner:
   - Dentro do app `BatePonto` → **Blocos de anúncios → Adicionar bloco de anúncios → Banner**.
   - Nome sugerido: `Setup Adaptive Banner`.
   - Copie o **ID do bloco de anúncios** gerado (formato `ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ`).
3. Configure o consentimento europeu (UMP / GDPR):
   - No menu lateral do AdMob → **Privacidade e mensagens → Regulamentos europeus** → certifique-se de incluir o app `BatePonto` na mensagem de consentimento existente (ou crie uma nova). O app já integra o Google UMP SDK (`ConsentManager.kt`).
4. Insira os IDs de produção no seu ambiente local **sem versionar no Git** — adicione ao arquivo `local.properties` (que já está no `.gitignore`):
   ```properties
   ADMOB_APP_ID=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
   ADMOB_BANNER_AD_UNIT_ID=ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ
   ```
   *(Builds `debug` continuam usando automaticamente os IDs oficiais de teste do Google AdMob.)*

---

## 3. Assinar e Gerar o Android App Bundle (`.aab`)

1. **Keystore de upload** (se ainda não tiver uma para o BatePonto):
   ```bash
   keytool -genkey -v -keystore bateponto-upload.jks \
     -keyalg RSA -keysize 2048 -validity 10000 -alias bateponto
   ```
   Guarde o `.jks` e as senhas em local seguro (nunca suba no Git).
2. No **Android Studio** (`Build → Generate Signed App Bundle / APK → Android App Bundle → release`) **ou** via CLI após configurar `signingConfigs` em `app/build.gradle.kts`:
   ```bash
   ./gradlew bundleRelease
   ```
3. O arquivo final será gerado em:
   `app/build/outputs/bundle/release/app-release.aab`

---

## 4. Configurar e Enviar no Google Play Console

### 4.1. Criar o App e Ficha Principal da Loja
- **Pacote (`applicationId`):** `com.bateponto.app`
- **Idioma padrão:** Inglês (`en-US`) com tradução para Português do Brasil (`pt-BR`):
  - **PT-BR — Nome do app:** `BatePonto: Placar de Mesa`
  - **EN — App name:** `BatePonto: Board Game Score`
- **Ícone da loja (`512×512 px`):** faça upload de `store-assets/bateponto-icon-512.png`.
- **Gráfico de recursos (`1024×500 px`) e capturas de tela:** capture telas em Retrato (Setup + Jogo 4 jogadores) e Paisagem em emulador ou aparelho real.
- **Site do desenvolvedor (Store Settings):** `https://henriquebrisola.github.io/bateponto`

### 4.2. Conteúdo do App (Políticas Obrigatórias)
- **Política de Privacidade:** `https://henriquebrisola.github.io/bateponto/privacy.html`
- **Anúncios:** Marque **Sim, meu app contém anúncios**.
- **Acesso ao app:** Todo o conteúdo está acessível sem login.
- **Público-alvo e conteúdo:** Selecione **13+ / 16+ / 18+** (não selecione menores de 13 anos para não acionar restrições da *Families Policy* com anúncios padrão do AdMob).
- **Classificação indicativa (IARC):** Preencha o questionário (resultado esperado: Livre / Everyone).
- **ID de publicidade (`AD_ID`):** Declare **Sim** e selecione **Publicidade ou marketing** + **Análise / prevenção de fraudes** (usado pelo Google AdMob).
- **Segurança de Dados (Data Safety):**
  - Coleta ou compartilha dados? **Sim** (em função do SDK do Google AdMob; os dados da partida em si ficam apenas localmente no aparelho).
  - Declare os tipos padrão do Google Mobile Ads SDK:
    - *Localização aproximada* (coletada/compartilhada para publicidade e análise)
    - *Atividade no app* (interações no app / diagnósticos de anúncios)
    - *Informações e desempenho do app* (registros de falhas e diagnósticos)
    - *IDs de dispositivo ou outros IDs* (Advertising ID para publicidade/marketing)
  - Todos criptografados em trânsito (`HTTPS`).

### 4.3. Configurar Produto Único "Remover Anúncios (Vitalício)" (R$ 99,00)
1. Após fazer upload do `.aab` com a permissão `com.android.vending.BILLING` (`versionCode >= 2`), acesse na Google Play Console: **Monetizar com o Google Play → Produtos → Produtos únicos**.
2. Clique em **Criar produto único** e preencha exatamente:
   - **ID do produto:** `remove_ads` *(exatamente esse ID — usado em `BillingConfig.REMOVE_ADS_PRODUCT_ID`)*
   - **ID da opção de compra:** `lifetime` *(tipo: Compra / Buy — usado em `BillingConfig.REMOVE_ADS_PURCHASE_OPTION_ID`, com fallback automático para a primeira oferta ativa)*
   - **Nome:** `Remover anúncios (Vitalício)` (PT-BR) / `Remove Ads (Lifetime)` (EN)
   - **Descrição:** `Remova permanentemente o banner de anúncios da tela de configuração do BatePonto com um pagamento único.` (PT-BR) / `Permanently remove the setup screen banner ad in BatePonto with a single one-time purchase.` (EN)
   - **Preço:** `R$ 99,00` (BRL — a Play Console converte automaticamente para os demais países)
3. Clique em **Salvar** e depois em **Ativar**.
4. *(Opcional, para testar sem cobrança real)*: em **Configurações → Teste de licença**, adicione seu e-mail do Google como testador de licença para testar a compra gratuita no aparelho.
5. *(Futuro)*: quando adicionar o plano mensal (`R$ 9,99/mês`), ele será criado em **Assinaturas** (`ProductType.SUBS`) sem interferir no `remove_ads` vitalício.

### 4.4. Envio da Versão
1. Faça upload de `app-release.aab` em **Teste interno** primeiro para validar o app em um aparelho real (confirmando banner de produção, modo imersivo, toque `+1`, toque longo e drag-and-drop).
2. *(Se sua conta Play Console for pessoal criada após nov/2023 e ainda sujeita ao requisito de novos apps)*: promova para **Teste fechado** com **12 testadores inscritos por 14 dias contínuos** antes de liberar Produção.
3. Envie para **Produção** e acompanhe a revisão. Assim que o app aparecer na Play Store, volte ao **Google AdMob → Configurações do app** e vincule-o à listagem da Google Play!
