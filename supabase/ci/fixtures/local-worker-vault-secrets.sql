create extension if not exists supabase_vault with schema vault;

select vault.create_secret(
  'https://ci-placeholder.supabase.co',
  'cyvora_worker_url',
  'Dummy URL for isolated database tests'
);

select vault.create_secret(
  '0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef',
  'cyvora_worker_cron_token',
  'Dummy token for isolated database tests'
);

select vault.create_secret(
  'local-test-anon-key',
  'cyvora_worker_apikey',
  'Dummy key for isolated database tests'
);
