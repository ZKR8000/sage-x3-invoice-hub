-- Shared by every service that publishes or consumes events.
-- Versioned 0.1 so that each service's own migrations start at V1.

create table outbox_message (
    id            uuid          primary key,
    topic         varchar(200)  not null,
    message_key   varchar(200)  not null,
    event_type    varchar(100)  not null,
    payload       text          not null,
    created_at    timestamptz   not null,
    published_at  timestamptz,
    attempts      integer       not null default 0,
    last_error    varchar(1000)
);

create index ix_outbox_message_pending on outbox_message (created_at) where published_at is null;

create table processed_message (
    event_id      uuid          not null,
    consumer      varchar(100)  not null,
    processed_at  timestamptz   not null,
    primary key (event_id, consumer)
);
