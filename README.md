# SongSuite (Android nativo)

Versão nativa (Kotlin + Jetpack Compose) do [CifraMaster](https://github.com/oka1da/CifraMaster), hoje feito em Capacitor.

## Baixar o APK

O build é manual: em **Actions → Build debug APK**, clique em **Run workflow** e, quando terminar, baixe o artefato `CifraMaster-debug`.

O APK usa o ID `com.oka1da.songsuite` em debug e release, então instala ao lado do app antigo. Para levar seu repertório, use **Exportar JSON** no app atual e, no novo, **menu lateral → Importar backup**.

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
- [x] Integração de login Google nativo (Credential Manager + Firebase; requer configuração)
- [x] Backup privado automático no Google Drive (autorização separada; consulte DRIVE_BACKUP_SETUP.md)
- [ ] Sincronização simultânea entre aparelhos
- [ ] Busca online
- [ ] Afinador e metrônomo
- [x] Tema e ordem das pílulas com preferências salvas
- [ ] Diagramas de acordes
- [ ] Assinatura de release e troca do app antigo

## Login Google

Consulte [FIREBASE_SETUP.md](FIREBASE_SETUP.md) para criar o projeto, cadastrar o pacote e os certificados e configurar os secrets do Actions. Sem essa configuração, a build funciona, mas a entrada fica indisponível.

## Conta, preferências e backup

O dock Início abre a página inicial de resumo. A primeira pílula é Todas; a página inicial não é uma pílula. O ícone da conta aparece apenas na página inicial; o menu da conta mostra o status do backup e a restauração. Consulte [DRIVE_BACKUP_SETUP.md](DRIVE_BACKUP_SETUP.md) para ativar a API Drive e validar o consentimento em aparelho.

## Entrada e permissões

Na primeira entrada com Google ou no modo local, o app apresenta os termos de uso e a responsabilidade pelo conteúdo protegido por direitos autorais. Depois, oferece a permissão de microfone para busca por voz. Importação e exportação usam o seletor de arquivos do Android, sem permissão de armazenamento amplo. A área de transferência não tem uma permissão geral no Android; o usuário cola conteúdo quando desejar. Dados criados no modo local ficam separados da conta Google: para transferi-los, exporte o backup local e importe-o após entrar.

## Primeira etapa de paridade com Capacitor

O menu lateral nativo usa páginas animadas para Adicionar ou importar e Backup e restauração. Configurações abre uma tela própria com Tema e Tela inicial. O modo claro segue a paleta principal do app Capacitor; o modo escuro mantém a paleta OLED. Em Tela inicial, Todas e Setlists ficam no começo da barra; as outras pílulas e as personalizadas podem ser reordenadas. A tela Início mostra Meus setlists, Últimas tocadas e Sem setlist; o gesto horizontal leva às pílulas. O botão ou gesto Voltar do Android sobe um nível por vez: submenu → menu → tela anterior → Início. Entre pílulas, um único Voltar leva ao Início, sem percorrer todas as pílulas visitadas.

Ao tocar Início no dock, a barra de pílulas volta ao começo e limpa buscas e grupos abertos. Nas pílulas de Estilo, Afinação, Tom e Artista, tocar em um grupo abre sua lista de músicas em uma tela de detalhe na própria pílula, com botão Voltar para a lista de grupos.

As pílulas têm um controle de ordenação ao lado da contagem. Ao rolar a lista, o controle aparece no topo ao lado da busca, que reduz a largura com animação. A escolha de ordem é salva por pílula e incluída no backup. Tocar Início também restaura a posição de rolagem das pílulas.
