# Apresentação

Este projeto é uma biblioteca common para várias aplicações Java WEB.

## Construção 🚧

- Sempre que fizer uma alteração, altere a versão no pom.xml, caso contrário o deploy dará erro.
    - Utilize versionamento semântico para isso (saiba mais em https://semver.org/lang/pt-BR/). o padrão semver para
      este versionamento Execute o arquivo ```api/src/main/resources/container/docker-compose.yml``` via
      ```docker compose up```;
- As credenciais do banco de dados, email, e authorization server estão aqui
  no [Sharepoint do SYSHUB](https://itaipuparquetec-my.sharepoint.com/:f:/r/personal/emanuel_fonseca_itaipuparquetec_org_br/Documents/F%C3%A1brica%20de%20Software?csf=1&web=1&e=Y1rMgY);
    - Você deverá inserí-las como variáveis de ambiente na sua estação local.
        - versão Maior(MAJOR): quando fizer mudanças incompatíveis na API,
        - versão Menor(MINOR): quando adicionar funcionalidades mantendo compatibilidade, e
        - versão de Correção(PATCH): quando corrigir falhas mantendo compatibilidade.Pode fazer isso através da PATH do
          seu sistema operacional, ou pela própria IDE (no caso do Jetbrains IDEA a opção é Environment Variables).
- Após o deploy, suba a versão no projeto cliente que utilizará a nova funcionalidade.

## Eventos do Hubti (starter) 📣

Starter `br.org.itaipuparquetec.common.infrastructure.events.hubti`, ativado por `hubti.events.enabled=true`, para os
módulos que registram eventos no Activities (RA 17): o `HubtiEventPublisher` monta o evento com o `HubtiEvent.Builder`
(valida o tipo `<módulo>.<objeto>.<ação>`, o modelo da frase com um `%s` por atributo com posição, a cor `#RRGGBB`, o
selo e os tamanhos, e gera o id UUIDv7) e grava no `outbox` do módulo, **na transação da ação**, a sequência do tópico
`hubti.event-recorded` (`EVENT`, um `ATTRIBUTE` por atributo e `ACK`, todos com a chave `eventId`). O
`publishTheDeletionOf` grava o `hubti.event-deleted`, e o `publishTheVisibilityOf` grava o `hubti.event-visibility-changed` (ocultar ou exibir de novo os eventos de um tipo que afetaram um id, um pedido por tipo). O `OutboxRelayJob` publica o `outbox` de cada tenant no Kafka, na
ordem de gravação, uma instância por vez (trava consultiva do Postgres), e apaga cada mensagem depois da confirmação
(entrega ao menos uma vez). O `source` é o `spring.application.name`.

```java
final var event = hubtiEventPublisher.newEventIn(tenant)
        .author(accountId)
        .type("spaces", "file", "uploaded")
        .badge("files").color("#EF8A17")
        .formatter("%s %s %s")
        .attribute(1, AttributeType.ACCOUNT, accountId, accountName, null)
        .attribute(2, AttributeType.SIMPLE_SENTENCE, null, "compartilhou o arquivo", null)
        .attribute(3, AttributeType.FILE, fileId, fileName, fileUrl)
        .context(AttributeType.SPACE, spaceId, spaceName)
        .occurredAt(now)
        .build();
hubtiEventPublisher.publish(event);
```

O módulo cria a tabela `outbox` no próprio schema copiando `hubti-events/outbox.sql` para uma migration sua (a
biblioteca não aplica DDL).

| Propriedade | Padrão | Descrição |
|---|---|---|
| `hubti.events.enabled` | `false` | Liga o starter |
| `hubti.events.relay-batch-size` | `100` | Mensagens por tenant em cada rodada |
| `hubti.events.relay-send-timeout` | `10s` | Espera pela confirmação do Kafka de cada mensagem |
| `hubti.events.outbox.relay-delay-ms` | `1000` | Intervalo entre as rodadas do relay |

## Trilha de auditoria (starter) 🔎

Starter `br.org.itaipuparquetec.common.infrastructure.trail`, ativado por `audit.enabled=true`. Cada execução de
`UseCase`/`UnitUseCase`/`NullaryUseCase` gera um evento e abre um *span* filho do rastreio W3C em vigor.

O evento é um JSON mascarado por classificação (ADR-021) no logger `AUDIT`, na saída padrão do serviço, com
`occurredAt` (instante UTC, ISO-8601) e `occurredAtFormatted` (horário de Brasília, `dd/MM/yyyy HH:mm:ss`), `actorId`
(o `sub` do token: id da conta ou do cliente), `sid`, `jti`, tenant, serviço, `traceId`/`spanId`, caso de uso,
resultado, erro, o `input` e o `output` classificados. O `output` de um `Optional` é o valor; de um `Page` ou `Slice`, todos os
itens com `totalElements`, `number`, `size` e `hasNext` (num `Slice`, sem `totalElements`); um `Stream` nunca é lido (`outputOmitted: STREAM`). Uma linha nunca passa
de `audit.max-event-bytes` (64 KB): acima disso sai sem o `output` e, se preciso, sem o `input`
(`outputOmitted`/`inputOmitted: SIZE_LIMIT`). As linhas `AUDIT` são escritas de forma assíncrona (fila de 8192, sem
descarte), sem segurar a resposta da requisição. O coletor de
logs da máquina (Fluent Bit) o envia ao Loki como qualquer outra linha de log, sem configuração no serviço; no
Grafana: `` {container="<serviço>"} |= " AUDIT " | regexp `AUDIT\s+:\s+(?P<audit>\{.*\})` | line_format "{{.audit}}" | json ``
(a linha traz o prefixo do Spring antes do JSON). Um serviço pode trocar o destino declarando o próprio
`AuditEventSink`.

### Propriedades

| Propriedade | Padrão | Descrição |
|---|---|---|
| `audit.enabled` | (ausente = desligado) | Liga a trilha. |
| `audit.max-event-bytes` | `65536` | Tamanho máximo da linha `AUDIT`; acima disso o `output` (e depois o `input`) é omitido. |
| `audit.include-read-only` | `false` | Audita também casos de uso em transação `readOnly`. Por padrão só escritas e leituras marcadas com `@AuditSensitiveRead`. |
| `audit.cleartext.*`, `audit.pseudonymization-salt` | ver `AuditProperties` | Mascaramento (ADR-021). |

Também são necessários `spring.application.name` (origem do evento) e, para que os identificadores de rastreio
existam em toda solicitação, `management.tracing.sampling.probability=1.0`.

- Regra de arquitetura: o `@Transactional` deve estar no controller, nunca na implementação do caso de uso.

### Marcar leituras sensíveis

```java
@AuditSensitiveRead
public class GetComplaintUseCaseImpl implements UseCase<GetComplaintInput, ComplaintOutput> { ... }
```

### Rastreio (W3C Trace Context)

`micrometer-tracing-bridge-otel` e `spring-boot-starter-actuator` vêm transitivos. O contexto de rastreio vem do
Micrometer (servidor HTTP, listeners Kafka); sem `Tracer` o starter gera `traceId` (32 hex) e `spanId` (16 hex) por
conta própria. O contexto de MDC (`actor`, `sid`, `jti`, `traceId`, `spanId`) é restaurado ao fim de cada caso de uso,
inclusive aninhado.

## Testes 🚀

- Se o coverage diminuir a biblioteca também quebrará na pipeline.

Enjoy 😎