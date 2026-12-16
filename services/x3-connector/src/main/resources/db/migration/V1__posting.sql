create table posting (
    invoice_id               uuid           primary key,
    supplier_siren           varchar(64)    not null,
    supplier_invoice_number  varchar(200)   not null,
    supplier_code            varchar(50),
    buyer_code               varchar(50),
    status                   varchar(20)    not null check (status in ('POSTED', 'REJECTED')),
    x3_document_number       varchar(50),
    rejection_reason         varchar(50),
    x3_message               varchar(2000),
    recorded_at              timestamptz    not null,
    constraint ck_posting_outcome check (
        (status = 'POSTED' and x3_document_number is not null)
        or (status = 'REJECTED' and rejection_reason is not null))
);

create index ix_posting_status on posting (status, recorded_at);
