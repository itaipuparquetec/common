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

## Trilha de auditoria (starter) 🔎

Starter `br.org.itaipuparquetec.common.infrastructure.trail`, ativado por `audit.enabled=true`. Cada execução de
`UseCase`/`UnitUseCase`/`NullaryUseCase` gera um evento e abre um *span* filho do rastreio W3C em vigor.

O evento é um JSON mascarado por classificação (ADR-021) no logger `AUDIT`, na saída padrão do serviço, com
`occurredAt` (instante UTC, ISO-8601) e `occurredAtFormatted` (horário de Brasília, `dd/MM/yyyy HH:mm:ss`), `actorId`
(o `sub` do token: id da conta ou do cliente), `sid`, `jti`, tenant, serviço, `traceId`/`spanId`, caso de uso,
resultado, erro e o `input` classificado. O coletor de
logs da máquina (Fluent Bit) o envia ao Loki como qualquer outra linha de log, sem configuração no serviço; no
Grafana: `` {container="<serviço>"} |= " AUDIT " | regexp `AUDIT\s+:\s+(?P<audit>\{.*\})` | line_format "{{.audit}}" | json ``
(a linha traz o prefixo do Spring antes do JSON). Um serviço pode trocar o destino declarando o próprio
`AuditEventSink`.

### Propriedades

| Propriedade | Padrão | Descrição |
|---|---|---|
| `audit.enabled` | (ausente = desligado) | Liga a trilha. |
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