# CifraMaster (nativo)

Versão nativa (Kotlin + Jetpack Compose) do [CifraMaster](https://github.com/oka1da/CifraMaster), hoje feito em Capacitor.

## Baixar o APK

O build é manual: em **Actions → Build debug APK**, clique em **Run workflow** e, quando terminar, baixe o artefato `CifraMaster-debug`.

O APK de debug usa o ID `com.onrender.cifras_app2.twa.nativo`, então instala ao lado do app atual. Para levar seu repertório, use **Exportar JSON** no app atual e, no novo, **menu lateral → Importar backup**.

## Compilar

Requer JDK 21 e Android SDK 37.

```sh
./gradlew testDebugUnitTest assembleDebug
```

## Assinatura

Para o CI assinar sempre com a mesma chave (permitindo atualizar sem desinstalar), crie o secret `CIFRAMASTER_DEBUG_KEYSTORE_BASE64` com o keystore de debug padrão em Base64 (senha `android`, alias `androiddebugkey`).

## Migração

- [x] Importar backup JSON (mesclando por data de alteração)
- [x] Lista, busca e setlists
- [x] Leitor com transposição, fonte e rolagem automática
- [x] Criar e editar músicas e setlists
- [x] Tela inicial com navegação por pílulas, favoritas e últimas tocadas
- [x] Dock flutuante (Afinador e Metrônomo ainda como "Em breve")
- [x] Menu lateral e barras de pesquisa (com voz e buscas recentes)
- [x] Exportar backup
- [x] Fila rápida
- [x] Pílulas personalizadas e menu de adicionar músicas
- [ ] Importar TXT/PDF
- [ ] Login Google e sincronização com o Drive
- [ ] Busca online
- [ ] Afinador e metrônomo
- [ ] Diagramas de acordes e configurações de tema
- [ ] Assinatura de release e troca do app antigo
