# Preparação para publicação no Google Play

## Já preparado neste projeto

- Ícones de launcher adaptativo, redondo, monocromático e variantes por densidade, derivados de `design/salesly-logo-source.png`.
- Ícone da Play Store 512 × 512 RGBA e feature graphic 1024 × 500 RGB em `publishing/`.
- Screenshot real do login em 1080 × 1920 como rascunho. Ele não substitui imagens da experiência autenticada.
- `targetSdk` 36, `versionCode` 2 e `versionName` 1.1 no módulo Android. O código 1 já foi enviado ao teste interno.
- Build debug e AAB release verificados; a configuração de assinatura também foi testada com uma chave temporária descartada. O AAB gerado sem as variáveis de assinatura é **não assinado** e não pode ser enviado à Play Store.
- Configuração de assinatura de upload por variáveis de ambiente, sem guardar chaves ou senhas no repositório.

## Assinatura e versão

1. Confirme o `applicationId` `com.br.salesly` antes de criar o app no Play Console. Após a primeira publicação, ele não pode ser trocado para atualizar o mesmo app.
2. Crie e guarde uma chave de **upload** fora do projeto, com backup seguro. No Play Console, habilite Play App Signing.
3. Defina `SALESLY_UPLOAD_KEYSTORE` (caminho absoluto), `SALESLY_UPLOAD_STORE_PASSWORD`, `SALESLY_UPLOAD_KEY_ALIAS` e `SALESLY_UPLOAD_KEY_PASSWORD` no ambiente local de build. Todas as quatro devem estar presentes.
4. Execute `./gradlew :app:bundleRelease` e confirme a assinatura com `jarsigner -verify -certs app/build/outputs/bundle/release/app-release.aab`. O arquivo a enviar fica nesse caminho.
5. Aumente `versionCode` a cada atualização. Use o certificado de **assinatura do app** exibido no Play Console, e não o certificado da chave de upload, para futuros App Links.

## Dados e ficha da loja que dependem do responsável

- Confirmar nome exibido, descrição e categoria no `listing-pt-BR.md`; informar email de suporte.
- Conferir e publicar política de privacidade válida, acessível no app e na ficha da loja. Revisar `https://salesly.com.br/privacy` no navegador real.
- Preencher o formulário Data safety com base nos dados que o frontend e o backend Salesly coletam ou compartilham. Dados coletados pela WebView controlada pelo app também entram na declaração.
- Como o fluxo permite criar conta, confirmar uma opção de solicitação de exclusão no app e uma página externa funcional de exclusão; informar a URL no Play Console.
- Fornecer ao Google uma conta de demonstração reutilizável e instruções de login para revisar a área autenticada, sem colocar credenciais neste repositório.
- Capturar ao menos mais um screenshot real da área autenticada; preferir quatro ou mais que mostrem clientes, tarefas e painel, sem dados pessoais reais. A ficha exige no mínimo dois screenshots.
- Completar as demais declarações do Play Console: público-alvo, anúncios, classificação indicativa, país/distribuição, conteúdo do app e preço.
- Se a conta de desenvolvedor for pessoal e tiver sido criada após 13/11/2023, planejar teste fechado com pelo menos 12 participantes inscritos continuamente por 14 dias antes de solicitar acesso à produção.
- Executar os cenários de sessão, logout, links externos, WhatsApp, offline e retorno do Google Calendar descritos no README antes do lançamento. Calendar permanece incompleto sem callback/App Links.

Referências oficiais: [assets da ficha](https://support.google.com/googleplay/android-developer/answer/9866151), [assinatura](https://developer.android.com/studio/publish/app-signing), [API alvo](https://support.google.com/googleplay/android-developer/answer/11926878), [Data safety](https://support.google.com/googleplay/android-developer/answer/10787469), [exclusão de conta](https://support.google.com/googleplay/android-developer/answer/13327111), [acesso para revisão](https://support.google.com/googleplay/android-developer/answer/15748846), [teste fechado para novas contas pessoais](https://support.google.com/googleplay/android-developer/answer/14151465).
