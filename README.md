# BatePonto

Aplicativo Android nativo (Kotlin + Jetpack Compose + Material 3) para contagem rápida de pontos em jogos de tabuleiro.

- **Package / `applicationId`:** `io.github.henriquebrisola.bateponto`
- **Google Play (PT-BR):** `BatePonto: Placar de Mesa`
- **Google Play (EN):** `BatePonto: Board Game Score`
- **Site & Política de Privacidade:** https://henriquebrisola.github.io/bateponto

## Principais Recursos

- **Tela cheia em modo imersivo** com `FLAG_KEEP_SCREEN_ON` e adaptação automática a Retrato/Paisagem.
- **Grade dinâmica proporcional:** última linha ímpar expande 100% da largura e ativa rolagem vertical automaticamente para grupos grandes.
- **Toque `+1` com multi-touch simultâneo** e feedback tátil leve; **toque longo** abre modal rápido com `-1`, `-5`, `+5`, `+10` e entrada manual (suporta pontuações negativas).
- **Iniciais Inteligentes:** menor prefixo único com suporte a acentos, espaços, prefixos exatos (`Ana` / `Ana C`), nomes idênticos (`Ana 1` / `Ana 2`), emojis e fallback localizado (`J1` / `P1`).
- **Reorganização da mesa (Drag & Drop)** em modo dedicado para espelhar os lugares ao redor da mesa.
- **Cores únicas e contraste automático** calculado por luminância relativa (W3C).
- **Persistência local automática** via Jetpack DataStore + `kotlinx.serialization` (JSON).
- **Google AdMob + UMP SDK:** banner exibido apenas nas telas de configuração/edição (zero anúncios na tela de jogo).

## Desenvolvimento Local

```bash
# Rodar testes unitários
./gradlew testDebugUnitTest

# Gerar APK de debug (usa IDs de teste oficiais do AdMob)
./gradlew assembleDebug

# Gerar App Bundle de release (unsigned sem keystore configurado)
./gradlew bundleRelease
```

Consulte também:
- [PLAN.md](PLAN.md) — Plano técnico e funcional consolidado
- [PLAY_STORE_CHECKLIST.md](PLAY_STORE_CHECKLIST.md) — Passo a passo para GitHub Pages, AdMob e Google Play Console
