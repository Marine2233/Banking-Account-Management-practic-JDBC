create table if not exists customers (
id bigint primary key generated always as identity,
full_name varchar(150) not null,
email varchar(250) not null unique,
created_at timestamptz not null default now()
);
