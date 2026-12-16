
create table if not exists operations(id bigint primary key generated always as identity,
account_id bigint not null references accounts(id),
type_operation varchar(16)not null check (type_operation in ('DEPOSIT','WITHDRAW','TRANSFER_IN','TRANSFER_OUT')),
amount numeric(19,2) not null check(amount > 0),
transfer_id UUID ,
created_at TIMESTAMPTZ not null default now(),
constraint should_transferID_by_type_operation check(
(type_operation in ('DEPOSIT','WITHDRAW') and transfer_id is null )
or
(type_operation in('TRANSFER_IN','TRANSFER_OUT') and transfer_id is not null)),
constraint should_id_and_transfer_id_unique unique(transfer_id,type_operation));