create index if not exists idx_accounts_customers_id on accounts(customer_id);
create index if not exists idx_operations_account_id_created_at_id on operations(account_id,created_at desc,id desc);
