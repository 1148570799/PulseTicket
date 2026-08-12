create table ticket_events (
    id uuid primary key,
    name varchar(200) not null,
    capacity integer not null check (capacity > 0),
    available integer not null check (available >= 0),
    version bigint not null default 0
);

create table reservations (
    id uuid primary key,
    event_id uuid not null references ticket_events(id),
    user_id varchar(100) not null,
    quantity integer not null check (quantity > 0),
    status varchar(30) not null,
    idempotency_key varchar(100) not null,
    created_at timestamp with time zone not null,
    constraint uk_reservation_idempotency unique (user_id, idempotency_key)
);

create table outbox_events (
    id uuid primary key,
    aggregate_type varchar(100) not null,
    aggregate_id uuid not null,
    event_type varchar(100) not null,
    payload varchar(4000) not null,
    created_at timestamp with time zone not null,
    published_at timestamp with time zone
);

create index idx_outbox_unpublished on outbox_events(published_at, created_at);
