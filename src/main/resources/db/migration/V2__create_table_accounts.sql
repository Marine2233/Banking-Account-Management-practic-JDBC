create table if not exists accounts(id bigint primary key generated always as identity,
customer_id bigint not null references customers(id),
account_num varchar(24) not null unique,
balance numeric(19,2) not null default 0 check(balance >= 0),
currency char(3) not null default 'RUB' check (currency = 'RUB'),
created_at timestamptz not null default now());
