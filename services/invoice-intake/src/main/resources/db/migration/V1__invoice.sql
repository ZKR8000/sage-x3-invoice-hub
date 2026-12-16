create table invoice (
    id               uuid          primary key,
    supplier_siren   varchar(64),
    supplier_name    varchar(500),
    buyer_siren      varchar(64),
    invoice_number   varchar(200),
    issue_date       date,
    due_date         date,
    currency         varchar(8),
    total_excl_vat   numeric,
    total_vat        numeric,
    total_incl_vat   numeric,
    status           varchar(20)   not null check (status in ('RECEIVED', 'REJECTED')),
    received_at      timestamptz   not null
);

-- A supplier cannot send the same invoice number twice; rejected attempts do not count.
create unique index ux_invoice_received_supplier_number
    on invoice (supplier_siren, invoice_number)
    where status = 'RECEIVED';

create table invoice_line (
    invoice_id         uuid          not null references invoice (id) on delete cascade,
    position           integer       not null,
    line_number        integer       not null,
    item_code          varchar(100),
    description        varchar(2000),
    quantity           numeric,
    unit_net_price     numeric,
    line_net_amount    numeric,
    vat_rate           numeric,
    order_number       varchar(100),
    order_line_number  integer,
    primary key (invoice_id, position)
);

create table invoice_rejection_reason (
    invoice_id  uuid           not null references invoice (id) on delete cascade,
    position    integer        not null,
    code        varchar(50)    not null,
    field       varchar(200)   not null,
    message     varchar(2000)  not null,
    primary key (invoice_id, position)
);
