# Chat nativo da Salete no Android

A tela Compose `SaleteScreen` usa a sessão nativa compartilhada com tarefas. A API obtém o consultor e o tenant do Bearer; o app não envia `consultant_id` nem chama o n8n diretamente.

## Contrato consumido

- `GET /salete/chat/messages?limit=100` devolve `{ "data": [...] }` em ordem cronológica. Cada troca contém `messageId`, `text`, `actionId`, `attachments`, `reply` e `createdAt`.
- `POST /salete/chat/messages` aceita JSON com `message_id` e `text` ou `action_id`. Para arquivos, usa `multipart/form-data` com os mesmos campos e até quatro partes `file`.
- `200` contém a resposta integral do W20. A tela exibe `reply.text`, `reply.cards`, `reply.quick_replies`, transcrições em `user_message.transcripts` e botões identificados por `id`.
- `202` mantém a mensagem pendente. O app repete o POST com o mesmo ID e conteúdo. Falhas de conexão preservam esse ID no botão de reenvio. Após `502`, o reenvio usa novo ID.
- Um botão de ação envia novo `message_id` e seu `action_id`. “Editar” também envia o texto revisado. Botões usados ficam desabilitados; o histórico restaura esse estado quando a conversa é reaberta.
- Cada `reply.quick_replies` aparece em uma fileira horizontal sob a resposta. A opção escolhida envia seu texto como mensagem normal e oculta apenas a fileira daquela resposta.

## Rolagem

A lista ocupa toda a área do chat. Avatar, botão de voltar e campo de envio flutuam sobre as mensagens, com fundos translúcidos e faixas de degradê nas bordas. No Android 12 ou mais recente, o conteúdo por trás das faixas também recebe desfoque; em versões anteriores, o degradê preserva a transição. Uma seta leva ao fim da conversa quando há mensagens fora da área visível abaixo. O envio de uma mensagem própria leva ao fim; novas respostas não interrompem a leitura de mensagens antigas.

## Anexos

O seletor aceita JPEG, PNG, WebP, GIF, PDF e HEIC/HEIF. HEIC/HEIF é convertido em JPEG. São permitidos até quatro anexos; cada imagem tem limite de 3,5 MB, cada PDF de 10 MB, e imagens e PDFs juntos de 15 MB. A gravação AAC/M4A vai em `multipart/form-data` como `audio/mp4`, até 20 MB. O app mantém os bytes apenas em memória para reenvio enquanto a tela está aberta.

Contrato do backend: `Documents/backendSalesly/docs/backend/salete-app-chat.md`.
