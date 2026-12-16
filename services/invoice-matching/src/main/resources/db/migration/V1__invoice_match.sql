create table invoice_match (
    invoice_id          uuid          primary key,
    supplier_siren      varchar(64)   not null,
    invoice_number      varchar(200)  not null,
    supplier_code       varchar(50),
    buyer_code          varchar(50),
    status              varchar(30)   not null
        check (status in ('MATCHED', 'DISPUTED', 'ACCEPTED_BY_BUYER', 'REJECTED_BY_BUYER', 'POSTED')),
    matched_at          timestamptz   not null,
    decided_by          varchar(200),
    decision_comment    varchar(2000),
    decided_at          timestamptz,
    x3_document_number  varchar(50),
    invoice_document    text          not null,
    version             bigint        not null default 0
);

create index ix_invoice_match_buyer_status on invoice_match (buyer_code, status);

create table match_discrepancy (
    invoice_id        uuid           not null references invoice_match (invoice_id) on delete cascade,
    position          integer        not null,
    line_number       integer,
    kind              varchar(40)    not null,
    expected          numeric,
    actual            numeric,
    variance_percent  numeric,
    message           varchar(2000)  not null,
    primary key (invoice_id, position)
);

create table matched_line (
    invoice_id          uuid          not null references invoice_match (invoice_id) on delete cascade,
    position            integer       not null,
    invoice_line_number integer       not null,
    order_number        varchar(100)  not null,
    order_line_number   integer       not null,
    primary key (invoice_id, position)
);
