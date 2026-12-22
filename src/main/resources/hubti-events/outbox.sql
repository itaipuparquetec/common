-- Outbox of the producers of the events of the Hubti (java-common, HubtiEventsAutoConfiguration).
-- Not applied by the library: each producer copies this DDL into a migration of its own schema.
create table if not exists outbox
(
    id          uuid primary key,
    topic       varchar(100)             not null,
    message_key varchar(100)             not null,
    payload     jsonb                    not null,
    created_at  timestamp with time zone not null
);
