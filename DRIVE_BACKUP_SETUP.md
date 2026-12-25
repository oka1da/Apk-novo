# Backup privado do SongSuite no Google Drive

## Configuração do Google Cloud

No projeto Firebase/Cloud **songsuite-17fed** (691487799549), ative **Google Drive API** na biblioteca de APIs. O login existente continua usando o mesmo cliente Web e os clientes Android com os certificados cadastrados. Não são necessárias URLs novas, client secret, refresh token manual ou conta de serviço.

A nova permissão é `https://www.googleapis.com/auth/drive.appdata`. Se a tela de consentimento estiver em teste, mantenha os usuários de teste cadastrados. Revise a descrição e os escopos na Google Auth Platform antes de distribuir ao público.

## Comportamento no app

- Início é a tela padrão e pode ser reaberto pelo dock, sem adicionar uma pílula Início. Na barra, a conta Google fica ao lado da lupa.
- Em Sua conta (avatar ou Configurações), o usuário ativa o backup e autoriza o Drive pelo fluxo nativo Google. O login Firebase sozinho não concede acesso ao Drive.
- O app usa exclusivamente `appDataFolder`, a pasta privada do próprio app na conta Google escolhida. Não lista nem modifica documentos pessoais fora dessa pasta.
- Cada gravação da biblioteca incrementa uma revisão e agenda trabalho persistente. Cifras, setlists, exclusões, favoritas, últimas tocadas, fila, conteúdo e ordem das pílulas, tema, histórico de buscas e preferências do leitor entram no arquivo. Cada tarefa lê a revisão mais recente; tarefas redundantes não reenviam uma revisão já salva.
- O WorkManager executa uma fila por conta, com conexão obrigatória e novas tentativas para falhas temporárias. Sem rede, fechar o app não elimina o trabalho agendado. Android pode adiar a execução; não há promessa de envio instantâneo em segundo plano.
- O painel só registra sucesso após a confirmação do Drive e mostra data/hora, contagens e tamanho do último backup, estado ativo/inativo, pendências, falhas e necessidade de nova autorização.
- Se já houver um arquivo do Drive não reconhecido neste aparelho (incluindo alterações de outro aparelho), o primeiro envio é interrompido e o usuário escolhe restaurar ou substituir. Não há fusão automática entre aparelhos. A detecção usa a data de modificação observada no Drive e não fornece sincronização simultânea entre dispositivos.
- Restaurar requer confirmação, valida o dono e o formato e substitui biblioteca e preferências locais. Uma edição durante o download impede a restauração para não perder a edição. Recomenda-se exportar um backup local antes.
- Desativar ou sair cancela trabalhos desta conta e não apaga arquivos do Drive. Entrar novamente na mesma conta retoma o backup se ele estava ativado. Não são persistidos access tokens no JSON ou SharedPreferences.
- Limite de 20 MB por arquivo. A pasta privada do Drive pode ser removida pelo usuário nas configurações do Google Drive; nesse caso um novo backup será criado na próxima alteração.

O backup guarda as preferências implementadas no app. Ao adicionar novas configurações persistentes, inclua-as em `UserSettings` ou na biblioteca, utilizando `LibraryViewModel.update`, para que sejam incluídas no mesmo fluxo. Estados temporários (teclado, tela aberta, rolagem em andamento) não são configurações de backup.

## Validação em aparelho

1. Abra o dock Início e confirme a lupa e o avatar. Abra Todas/Setlists e volte ao Início pelo dock.
2. Ative o backup pelo avatar e aceite somente a permissão solicitada. Teste também recusar/cancelar a autorização.
3. Edite uma cifra, favorita, setlist, fila e tema/ordem das pílulas; espere o painel confirmar o envio.
4. Desconecte a rede, faça outra edição e confirme que o painel mostra pendência; reconecte e confirme o sucesso.
5. Reinicie o app com trabalho pendente e verifique a retomada. Teste sair e entrar em outra conta, sem acesso ao backup da primeira.
6. Em outra instalação com a mesma conta, ative o backup e confira a decisão restaurar/substituir antes de qualquer upload.
7. Restaure e confira cifras, setlists, tema, pílulas e preferências do leitor. Teste a API Drive desativada e a permissão revogada para conferir mensagens de erro.

Nenhum APK deve ser gerado automaticamente nesta tarefa. As mudanças são enviadas ao Git; os testes de autorização Google/Drive exigem aparelho e consentimento de uma conta real.
