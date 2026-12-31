# Salesly Android

Aplicativo Android em Kotlin que abre `https://salesly.com.br/mobile` em uma WebView. O site decide se encaminha o usuário ao login ou à área autenticada. A WebView usa seu perfil persistente normal: o app não guarda credenciais nativamente e não limpa os dados ao fechar. Uma nova inicialização abre `/mobile`; mudanças de configuração restauram o histórico da WebView quando há estado salvo.

## Tema das telas nativas

Tarefas, detalhes, formulários, filtros, atividades, Salete e a navegação nativa da área logada acompanham `localStorage['salesly:theme']` da WebView, com `light` como padrão, independentemente do tema do Android. Onboarding, cadastro e conexões do onboarding mantêm seu visual próprio.

O app injeta um observador da classe do documento e dos eventos de armazenamento. A bridge `saleslyAppearance` aceita somente mensagens do frame principal de `https://salesly.com.br`, no formato `{"version":1,"theme":"dark"}` ou `light`. O último valor é mantido nas preferências nativas até a WebView informar o valor atual. Não é necessário alterar ou publicar o React para essa sincronização.

Validação: build debug e 48 testes unitários aprovados; `NativeAppearanceBridgeTest` passou em uma WebView real no emulador, cobrindo restauração, alternância, remoção da preferência e reinjeção sem duplicatas. A prévia `TaskLayoutPreviewActivity` aceita `--ez dark_theme true` para conferir o modo escuro. Antes de publicar, validar com conta de teste: alterar Aparência, abrir lista/detalhe/Salete e seus modais, fechar e reabrir o app, sair e entrar novamente, inclusive com tema do sistema oposto ao da web.

## Personalização

- Nome: `app/src/main/res/values/strings.xml`, recurso `app_name`.
- Ícone: a fonte está em `design/salesly-logo-source.png`; execute `java -Djava.awt.headless=true scripts/GenerateIcons.java` para refazer os recursos `mipmap-*`, `drawable-nodpi` e os arquivos da Play Store em `publishing/`.
- `applicationId`: `app/build.gradle.kts`, em `defaultConfig`. Se também mudar o namespace, ajuste `namespace` e o pacote de `MainActivity.kt`.

Compile com `./gradlew :app:assembleDebug`. O APK fica em `app/build/outputs/apk/debug/app-debug.apk`. Para a publicação, veja `publishing/release-checklist.md` e o rascunho da ficha em `publishing/listing-pt-BR.md`. O AAB release precisa de uma chave de upload externa para ser enviado ao Play Console.

## Google Calendar OAuth

A WebView encaminha destinos HTTPS fora de `salesly.com.br`, inclusive a autorização do Google, para um navegador externo. Isso evita executar a tela de autorização do Google na WebView, mas **a integração ainda não tem retorno nativo**.

Para completar o fluxo, é preciso:

1. Definir uma URL HTTPS de callback exclusiva para o app em `salesly.com.br` e registrá-la no provedor OAuth e no backend. A autorização deve usar `state` e PKCE, associados à sessão que iniciou o fluxo.
2. Publicar `/.well-known/assetlinks.json` no domínio com o `applicationId` e a impressão SHA-256 do certificado de assinatura de produção; criar um `intent-filter` Android App Links com `autoVerify="true"` e caminho exato do callback.
3. Implementar no frontend/backend o retorno do navegador: validar `state`, trocar o código no backend, concluir a conexão do Calendar e oferecer uma rota segura que o app possa abrir na WebView. O app deve validar host, esquema e caminho do App Link recebido antes de abrir essa rota. A sessão principal do Salesly continua independente dessa integração.
4. Testar o callback com o certificado de produção e com cancelamento, erro, app fechado e múltiplos navegadores. Até esses ajustes serem feitos, abrir a autorização no navegador não significa que a integração Calendar esteja concluída.

## Testes realizados

- `./gradlew :app:assembleDebug`: aprovado.
- Instalação e primeira abertura no emulador Android: `/mobile` levou ao formulário de login em um perfil sem sessão.
- Voltar na tela de login: encerrou a Activity e mostrou a tela inicial do Android.
- Larguras equivalentes a 320, 375 e 390 dp: formulário de login visível no emulador. Teclado aberto em 320 dp: campo de email permaneceu visível.
- Tema claro e escuro: chrome do app e barras do sistema verificados; o frontend manteve seu próprio visual claro.
- Tentativa de simular falta de rede: inconclusiva; o emulador permaneceu com uma rede Wi-Fi ativa. A conectividade foi restaurada após a tentativa.

## Verificações manuais pendentes

Para uma validação completa, use contas de teste com sessão ativa, refresh token válido, refresh token revogado e integração Calendar configurada. Verifique login e reabertura após encerrar o processo, renovação e revogação, logout, links externos e `target="_blank"`, WhatsApp, botão Voltar, modo offline e botão de nova tentativa, fluxos autenticados em diferentes larguras, teclado e temas claro/escuro.

## Links para telas do app

Use a origem `https://salesly.com.br`.

| Caminho | Destino |
| --- | --- |
| `/login` | Login na WebView |
| `/cadastro` | Cadastro nativo |
| `/onboarding` | Apresentação inicial |
| `/app/connections` | Conectar WhatsApp e Google Agenda |
| `/app/tasks` | Lista de tarefas |
| `/app/tasks/<id>` | Detalhe de uma tarefa |
| `/app/new-task` | Formulário de nova tarefa |
| `/app/activities` | Aba de atividades |
| `/app/salete` | Chat da Salete |

Os destinos de `/app/` aguardam a sessão autenticada do usuário. Um push pode usar
`destination: "native"` e a URL HTTPS completa no campo `deepLink` para essas rotas.

Para ativar a abertura de links em produção, publique o JSON de Digital Asset
Links da Play Console em `https://salesly.com.br/.well-known/assetlinks.json`.
O domínio precisa responder diretamente com `200` e `Content-Type: application/json`.
O arquivo deve listar `com.br.salesly` e o SHA-256 do certificado que assina o
app instalado pelo usuário.
## Autorização Instagram e Messenger

O frontend pode abrir OAuth em um clique pela bridge `saleslyOAuth`, restrita ao frame principal de `https://salesly.com.br` e à tela do provedor correspondente. A autorização abre em uma Custom Tab fixada a um navegador; falhas são informadas ao frontend. Ao voltar ao aplicativo, o evento `returned` solicita nova consulta autenticada do fluxo. Voltar não comprova consentimento e não é tratado como cancelamento. Ainda não há retorno automático dos callbacks Meta por App Links; concluir no navegador e voltar ao app mantém a seleção da conta na WebView original. O protocolo e os critérios de validação estão em `Salesly front/docs/integrations/meta-mobile-oauth.md`.
