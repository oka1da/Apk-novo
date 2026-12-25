# Ativar o login Google do SongSuite

A integração usa o Credential Manager do Android e o Firebase Authentication. O Firebase valida o ID token do Google no servidor; só uma sessão Firebase autenticada libera a biblioteca. Não há senha própria, token salvo manualmente ou login simulado. A biblioteca fica no aparelho, separada pelo UID da conta, sem sincronização na nuvem.

## 1. Criar o projeto e cadastrar o Android

1. Crie um projeto em https://console.firebase.google.com/ (Analytics é opcional).
2. Adicione um aplicativo **Android** com o pacote **`com.oka1da.songsuite`**. Debug e release usam esse mesmo pacote.
3. Cadastre as impressões SHA-1 e SHA-256 do certificado que assina o APK. Use uma chave estável; uma nova chave a cada build invalida o cadastro OAuth.
4. Em **Authentication → Sign-in method → Google**, habilite o provedor e configure o nome público e e-mail de suporte.
5. Baixe novamente `google-services.json` depois de habilitar o Google e salve em **`app/google-services.json`**. Ele precisa conter o cliente OAuth do tipo **Web** (`client_type: 3`), além do cliente Android correspondente ao pacote e SHA. Não use o client ID Android como Web client ID.
6. No Google Cloud, revise a tela de consentimento (Google Auth Platform): marca, público, contatos e domínios/política de privacidade reais. Se estiver em modo de teste, cadastre os e-mails dos testadores. Para distribuição pública, publique a configuração e conclua as verificações exigidas pelo Google.

O app lê o Web client ID gerado pelo plugin Google Services. Não precisa nem deve incluir client secret, chave privada ou credencial de conta de serviço no APK.

## 2. Assinatura estável e GitHub Actions

O workflow mantém o secret de assinatura já previsto no projeto:

- **`CIFRAMASTER_DEBUG_KEYSTORE_BASE64`**: keystore de debug padrão em Base64 (senha `android`, alias `androiddebugkey`).
- **`SONGSUITE_GOOGLE_SERVICES_JSON`**: conteúdo completo do `google-services.json`, como JSON, sem Base64.

Configure em **GitHub → Settings → Secrets and variables → Actions**. O workflow restaura esses arquivos sem imprimir o conteúdo. Se Firebase estiver configurado sem keystore estável, a build falha com orientação explícita para evitar APKs com OAuth inválido.

### Certificado de testes disponibilizado nesta entrega

- Pacote: `com.oka1da.songsuite`
- SHA-1: `B5:E5:39:70:7B:94:30:82:9D:99:F5:3F:FD:82:2A:EF:01:17:4D:3C`
- SHA-256: `76:3E:11:71:13:A5:E5:DE:66:12:FA:9B:AF:D2:6A:CB:2A:54:06:EF:6D:39:F2:E0:9E:83:F0:5D:00:17:68:E7`

O APK entregue pelo chat foi assinado com essa chave. A chave e sua versão Base64 foram entregues apenas no chat; não estão no repositório. Para manter os fingerprints, use o conteúdo do arquivo `CIFRAMASTER_DEBUG_KEYSTORE_BASE64.txt` fornecido no chat no secret de mesmo nome. O conector desta sessão não tem permissão para cadastrar secrets no GitHub (HTTP 403).

O artefato original da build de validação no Actions foi assinado com a chave temporária do runner; ele tem outro fingerprint. Depois de cadastrar o secret acima, as próximas builds usarão o certificado desta entrega.

Se preferir criar **outra** chave, use os comandos abaixo e cadastre os fingerprints dessa outra chave, que serão diferentes:

```sh
keytool -genkeypair -keystore songsuite-debug.keystore -storepass android \
  -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 \
  -validity 10000 -dname 'CN=Android Debug,O=Android,C=BR'
keytool -list -v -keystore songsuite-debug.keystore -storepass android -alias androiddebugkey
```

Cadastre no Firebase os SHA-1/SHA-256 exibidos e use esse mesmo arquivo no secret. Para converter em Base64, no Linux: `base64 -w 0 songsuite-debug.keystore`; no macOS: `base64 -i songsuite-debug.keystore | tr -d '\n'`. Não publique a chave no repositório.

Execute **Actions → Build debug APK → Run workflow**. O artefato continua com o nome `CifraMaster-debug` para manter o fluxo existente.

## 3. Validar em aparelho real

- Instale em Android 8+ com Google Play Services e internet.
- Entre com uma conta Google e confirme nome/e-mail no menu lateral.
- Feche e reabra o app para validar a persistência da sessão.
- Cancele o seletor Google: a tela de entrada deve continuar disponível.
- Teste sem internet: deve aparecer erro recuperável.
- Crie uma cifra, saia e entre com outra conta: as bibliotecas devem ficar separadas.
- Entre na conta original e confirme que a biblioteca continua disponível.
- Teste sair, voltar ao login, rotação da tela e novo login.

Sem o projeto configurado, o APK compila e mostra a entrada como indisponível. Isso não valida o OAuth; o teste real só é possível depois do cadastro acima.

## Distribuição comercial

O APK gerado por este workflow é **debug**, para testes. Para a loja, configure uma assinatura de release privada e cadastre no Firebase os SHA do certificado de assinatura do Google Play App Signing, além dos certificados usados nos testes. Publique sua política de privacidade e os canais reais de suporte/exclusão de conta antes do lançamento. O texto de uso de dados dentro do app é informativo e não substitui uma política pública.

O Firebase guarda os dados de autenticação. A exclusão de conta ainda deve ser solicitada ao suporte do proprietário e executada no Firebase Console; não há exclusão automática nem assinatura comercial implementada nesta entrega.

## Migração do pacote antigo

O novo pacote instala como outro aplicativo e não acessa o armazenamento privado do anterior. Antes de remover o app antigo, exporte o JSON; depois do login no SongSuite, use **Importar backup**. Sair da conta preserva os arquivos locais. Desinstalar/limpar dados apaga as bibliotecas locais, portanto exporte os backups necessários antes.

## Diagnóstico: botão de login desativado

O aviso de login indisponível indica que o APK não recebeu um `default_web_client_id` válido ou não inicializou o Firebase. Cadastrar secrets não atualiza APKs já instalados: gere e instale uma nova build.

O workflow agora valida o pacote, a presença do cliente Web e informa se o certificado da build consta nos metadados OAuth Android do JSON. Os SHA reais aparecem no resumo do Actions. O cadastro deve usar esses SHA, pois uma chave diferente gera outro certificado.

Se o JSON não contiver o cliente Web, habilite o provedor Google no Firebase e baixe o arquivo novamente. Como alternativa, cadastre em **GitHub → Settings → Secrets and variables → Actions → Variables** a variável `SONGSUITE_GOOGLE_WEB_CLIENT_ID`, com o Client ID do tipo **Aplicativo da Web**, do mesmo projeto. O workflow inclui esse identificador público no arquivo de configuração da build. Isso não substitui o cadastro correto do cliente Android e do SHA.

O Client ID Web informado pelo proprietário está configurado como valor público padrão no workflow; a variável `SONGSUITE_GOOGLE_WEB_CLIENT_ID` pode substituí-lo. A divergência de certificados no JSON gera um aviso, pois esse arquivo pode estar desatualizado em relação ao cadastro no Cloud. Ela não prova que o cadastro online esteja incorreto. O login permanece sujeito à validação do Google e Firebase; nenhuma verificação de token é dispensada.

O workflow assina explicitamente o APK final com a chave restaurada do secret e verifica o certificado no próprio APK antes de publicar o artefato. O SHA informado no resumo corresponde à chave usada nessa etapa final.
