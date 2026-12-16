create table notification (
    id               uuid           primary key,
    invoice_id       uuid           not null,
    kind             varchar(30)    not null check (kind in ('DISPUTE_TO_DECIDE', 'POSTING_REFUSED')),
    recipient        varchar(320)   not null,
    subject          varchar(300)   not null,
    body             text           not null,
    created_at       timestamptz    not null,
    status           varchar(20)    not null check (status in ('PENDING', 'SENT', 'ABANDONED')),
    attempts         integer        not null default 0,
    next_attempt_at  timestamptz,
    sent_at          timestamptz,
    last_error       varchar(1000)
);

create index ix_notification_due on notification (next_attempt_at) where status = 'PENDING';
create index ix_notification_invoice on notification (invoice_id);
