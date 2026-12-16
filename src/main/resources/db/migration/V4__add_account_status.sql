alter table accounts
add column status varchar(16) not null default 'ACTIVE' check(status in ('ACTIVE','BLOCKED'));