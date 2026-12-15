# Prompt para implementar o chat assíncrono da Salete no backend

Implemente o contrato abaixo no backend Salesly. Os apps Android e iOS já estão preparados para enviar uma vez e consultar o resultado por ID.

## Contrato HTTP

- `POST /salete/chat/messages`: mantenha Bearer, validações, JSON/multipart e idempotência existentes. Grave a mensagem e agende o processamento de forma durável antes de responder. Responda rapidamente `202 {"message_id":"<id>","status":"processing"}`. Se o mesmo ID e conteúdo já estiver concluído, devolva `200` com o JSON integral do W20. O mesmo ID com outro conteúdo continua `409`.
- `GET /salete/chat/messages/{message_id}`: autentique e restrinja por tenant e consultor. Enquanto pendente, devolva `202 {"message_id":"<id>","status":"processing"}`. Quando concluído, devolva `200` com o mesmo JSON integral do W20 atualmente devolvido pelo POST, incluindo `message_id`, `reply`, `user_message` e `meta`. Para falha definitiva, devolva `502` com `message` legível; ID inexistente devolve `404`. O GET nunca inicia ou repete o processamento no n8n.
- Preserve `GET /salete/chat/messages?limit=100` para histórico. Mantenha IDs idempotentes e a regra de novo ID após falha definitiva `502`.

## Processamento

O trabalho deve continuar após o POST devolver 202, inclusive se o processo reiniciar. Use fila ou worker com registro persistido, recuperação de itens pendentes, limite de tentativas e proteção contra execução duplicada. Não mantenha a requisição HTTP aberta esperando os atuais 120 segundos. Ao concluir, grave a resposta antes de expor `200` no GET. Em falha definitiva, grave o erro para o GET devolver `502`. Garanta que a mesma mensagem não execute ações duplicadas.

Os apps mostram imediatamente a mensagem e os três pontos. Após o `202`, consultam o GET a cada 3 segundos por até cerca de 120 segundos. Um `200` encerra a espera e mostra a resposta; uma falha mostra a opção de reenviar. O GET deve ser barato e não exigir os bytes dos anexos.

## n8n

Verifique se `/webhook/chat-salete` devolve o JSON final de forma síncrona ou `202` para um trabalho próprio. Se ele devolver o JSON final, o worker do backend pode aguardar o n8n fora da requisição do app e persistir o resultado. Se ele devolver `202`, implemente uma forma segura de obter a conclusão (callback autenticado ou consulta de status), mantendo a deduplicação por `message_id`. Não marque como concluído apenas porque o n8n respondeu `202`.

Se for necessário alterar o n8n, entregue também um prompt separado, pronto para executar, com os endpoints ou callbacks, autenticação, payloads, deduplicação e tratamento de erro exigidos para essa integração.
