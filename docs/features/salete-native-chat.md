# Salete: chat nativo Android e contrato proposto

## Escopo

O botão Salete abre uma tela Compose inteira sobre o contexto anterior para `consultor` e `gestor` com a sessão nativa já validada. O menu inferior fica oculto durante a conversa; voltar restaura a lista/detalhe nativo ou a página web de origem. `master` e `empresa` permanecem no fluxo web. O cliente usa a mesma base da API e o mesmo token/refresh das tarefas. Nenhum token é incluído nas mensagens ou URLs.

Este documento descreve o contrato esperado. **As rotas abaixo ainda precisam ser implementadas no backend** para ligar o chat ao n8n. A tela não fabrica respostas da IA: enquanto a API devolver 404, mostra a indisponibilidade e permite retry.

## Rotas

### `GET /salete/messages?limit=30&cursor=<cursor>`

Histórico da conversa do usuário autenticado, limitado ao tenant e à conta. Sem `cursor`, devolve a página mais recente. Mensagens em ordem cronológica. `nextCursor` aponta para mensagens anteriores ou é `null`.

```json
{
  "data": {
    "messages": [
      {"id":"msg-1","role":"user","type":"text","text":"Quais tarefas priorizar?","createdAt":"2026-11-29T15:00:00Z","status":"sent"},
      {"id":"msg-2","role":"assistant","type":"text","text":"Comece pelas atrasadas.","createdAt":"2026-11-29T15:00:02Z","status":"sent"}
    ],
    "nextCursor": null
  }
}
```

### `POST /salete/messages`

O backend persiste a mensagem do usuário e a envia ao fluxo n8n. `clientMessageId` é uma chave de idempotência gerada pelo app; o `id` devolvido para a mensagem do usuário deve ser esse mesmo valor. Reenvios da mesma mensagem devem devolver o mesmo resultado e não acionar a IA duas vezes. Para texto:

```json
{"clientMessageId":"uuid","type":"text","text":"Quais tarefas priorizar?"}
```

Para voz, o app grava AAC em contêiner MP4 (`.m4a`, até 60 segundos) e envia:

```json
{"clientMessageId":"uuid","type":"audio","audio":{"mimeType":"audio/mp4","base64":"...","durationMs":12000}}
```

Resposta `200`/`201`: mesmo envelope `data` do GET, com `messages` contendo a mensagem persistida do usuário e, se já estiver pronta, a resposta da Salete. Se a resposta ainda estiver em processamento, o app consulta o GET a cada três segundos por até um minuto. O backend deve devolver as mensagens novas no histórico, preservando `id`, `role`, `type`, `createdAt` e `status`. Falhas devem usar `message` no JSON de erro. `401` segue o refresh existente; `403` nega acesso sem trocar de conta.

O backend deve validar MIME, tamanho, duração e permissões, transcrever/processar o áudio para o n8n e persistir a resposta vinculada ao mesmo usuário/tenant. O app não conversa diretamente com o n8n.

## Estado da interface

Texto e áudio mostram envio em andamento, falha e opção de reenvio. Em erro de texto, o rascunho foi limpo ao enviar, mas a mensagem com falha permanece na conversa e pode ser reenviada com o mesmo `clientMessageId`. A gravação temporária é apagada após leitura ou cancelamento; os bytes de uma mensagem com falha ficam apenas em memória para retry enquanto a tela existir.
