-- GENERATED from ontology/verity.ontology.yaml by ontology/gen.mjs. Do not edit.
-- Compares the ontology with the live database. No rows back means they match.
with expected (table_name, column_name, data_type, is_nullable) as (values
  ('brands', 'id', 'uuid', 'NO'),
  ('brands', 'slug', 'text', 'NO'),
  ('brands', 'name', 'text', 'NO'),
  ('brands', 'accent', 'text', 'NO'),
  ('brands', 'story', 'text', 'YES'),
  ('brands', 'link_label', 'text', 'YES'),
  ('brands', 'link_url', 'text', 'YES'),
  ('brands', 'key_secret_id', 'uuid', 'YES'),
  ('brands', 'show_market_notice', 'boolean', 'NO'),
  ('brands', 'market_notice', 'text', 'YES'),
  ('brands', 'created_at', 'timestamp with time zone', 'NO'),
  ('products', 'id', 'uuid', 'NO'),
  ('products', 'brand_id', 'uuid', 'NO'),
  ('products', 'name', 'text', 'NO'),
  ('products', 'details', 'text', 'YES'),
  ('products', 'created_at', 'timestamp with time zone', 'NO'),
  ('batches', 'id', 'uuid', 'NO'),
  ('batches', 'brand_id', 'uuid', 'NO'),
  ('batches', 'product_id', 'uuid', 'NO'),
  ('batches', 'code', 'text', 'NO'),
  ('batches', 'tag_type', 'text', 'NO'),
  ('batches', 'planned_qty', 'integer', 'NO'),
  ('batches', 'created_at', 'timestamp with time zone', 'NO'),
  ('tags', 'id', 'uuid', 'NO'),
  ('tags', 'brand_id', 'uuid', 'NO'),
  ('tags', 'batch_id', 'uuid', 'NO'),
  ('tags', 'uid', 'text', 'NO'),
  ('tags', 'status', 'text', 'NO'),
  ('tags', 'chip', 'text', 'NO'),
  ('tags', 'last_ctr', 'integer', 'NO'),
  ('tags', 'scan_count', 'integer', 'NO'),
  ('tags', 'first_scan_at', 'timestamp with time zone', 'YES'),
  ('tags', 'last_scan_at', 'timestamp with time zone', 'YES'),
  ('tags', 'encoded_at', 'timestamp with time zone', 'NO'),
  ('tags', 'encoded_by', 'uuid', 'YES'),
  ('tags', 'is_virtual', 'boolean', 'NO'),
  ('tags', 'virtual_ctr', 'integer', 'NO'),
  ('tags', 'virtual_last_url', 'text', 'YES'),
  ('tags', 'short_code', 'text', 'YES'),
  ('scans', 'id', 'bigint', 'NO'),
  ('scans', 'brand_id', 'uuid', 'NO'),
  ('scans', 'tag_id', 'uuid', 'YES'),
  ('scans', 'product_id', 'uuid', 'YES'),
  ('scans', 'uid', 'text', 'YES'),
  ('scans', 'ctr', 'integer', 'YES'),
  ('scans', 'verdict', 'text', 'NO'),
  ('scans', 'source', 'text', 'NO'),
  ('scans', 'place', 'text', 'YES'),
  ('scans', 'tz', 'text', 'YES'),
  ('scans', 'country', 'text', 'YES'),
  ('scans', 'user_agent', 'text', 'YES'),
  ('scans', 'created_at', 'timestamp with time zone', 'NO'),
  ('alerts', 'id', 'uuid', 'NO'),
  ('alerts', 'brand_id', 'uuid', 'NO'),
  ('alerts', 'tag_id', 'uuid', 'YES'),
  ('alerts', 'scan_id', 'bigint', 'YES'),
  ('alerts', 'rule', 'text', 'NO'),
  ('alerts', 'severity', 'text', 'NO'),
  ('alerts', 'message', 'text', 'NO'),
  ('alerts', 'status', 'text', 'NO'),
  ('alerts', 'created_at', 'timestamp with time zone', 'NO'),
  ('staff', 'user_id', 'uuid', 'NO'),
  ('staff', 'created_at', 'timestamp with time zone', 'NO'),
  ('pilot_leads', 'id', 'bigint', 'NO'),
  ('pilot_leads', 'created_at', 'timestamp with time zone', 'NO'),
  ('pilot_leads', 'name', 'text', 'NO'),
  ('pilot_leads', 'email', 'text', 'NO'),
  ('pilot_leads', 'company', 'text', 'NO'),
  ('pilot_leads', 'product', 'text', 'YES'),
  ('pilot_leads', 'volume', 'text', 'YES'),
  ('pilot_leads', 'message', 'text', 'YES'),
  ('pilot_leads', 'status', 'text', 'NO'),
  ('pilot_leads', 'brand_id', 'uuid', 'YES'),
  ('brand_checks', 'id', 'uuid', 'NO'),
  ('brand_checks', 'brand_id', 'uuid', 'NO'),
  ('brand_checks', 'nzbn', 'text', 'YES'),
  ('brand_checks', 'legal_name', 'text', 'YES'),
  ('brand_checks', 'company_ok', 'boolean', 'NO'),
  ('brand_checks', 'company_note', 'text', 'YES'),
  ('brand_checks', 'authority_ok', 'boolean', 'NO'),
  ('brand_checks', 'authority_note', 'text', 'YES'),
  ('brand_checks', 'trademark_ok', 'boolean', 'NO'),
  ('brand_checks', 'trademark_note', 'text', 'YES'),
  ('brand_checks', 'domain_ok', 'boolean', 'NO'),
  ('brand_checks', 'domain_note', 'text', 'YES'),
  ('brand_checks', 'credentials_ok', 'boolean', 'NO'),
  ('brand_checks', 'credentials_note', 'text', 'YES'),
  ('brand_checks', 'decision', 'text', 'NO'),
  ('brand_checks', 'decision_note', 'text', 'YES'),
  ('brand_checks', 'decided_by', 'uuid', 'YES'),
  ('brand_checks', 'decided_at', 'timestamp with time zone', 'YES'),
  ('brand_checks', 'review_due', 'date', 'YES'),
  ('brand_checks', 'created_at', 'timestamp with time zone', 'NO'),
  ('brand_checks', 'updated_at', 'timestamp with time zone', 'NO'),
  ('regions', 'id', 'uuid', 'NO'),
  ('regions', 'brand_id', 'uuid', 'NO'),
  ('regions', 'name', 'text', 'NO'),
  ('regions', 'countries', 'ARRAY', 'NO'),
  ('regions', 'created_at', 'timestamp with time zone', 'NO'),
  ('batch_regions', 'id', 'uuid', 'NO'),
  ('batch_regions', 'batch_id', 'uuid', 'NO'),
  ('batch_regions', 'region_id', 'uuid', 'NO'),
  ('batch_regions', 'created_at', 'timestamp with time zone', 'NO'),
  ('stockists', 'id', 'uuid', 'NO'),
  ('stockists', 'brand_id', 'uuid', 'NO'),
  ('stockists', 'region_id', 'uuid', 'NO'),
  ('stockists', 'name', 'text', 'NO'),
  ('stockists', 'url', 'text', 'YES'),
  ('stockists', 'created_at', 'timestamp with time zone', 'NO')
), actual as (
  select table_name::text, column_name::text, data_type::text, is_nullable::text
  from information_schema.columns
  where table_schema = 'public' and table_name in (select distinct table_name from expected)
), enum_values (table_name, column_name, value) as (values
  ('tags', 'status', 'active'),
  ('tags', 'status', 'cancelled'),
  ('tags', 'status', 'reset'),
  ('tags', 'chip', 'ntag424'),
  ('tags', 'chip', 'ntag21x'),
  ('tags', 'chip', 'ultralight'),
  ('tags', 'chip', 'virtual'),
  ('scans', 'source', 'shopper'),
  ('scans', 'source', 'qc'),
  ('alerts', 'severity', 'high'),
  ('alerts', 'severity', 'medium'),
  ('alerts', 'severity', 'low'),
  ('alerts', 'status', 'open'),
  ('alerts', 'status', 'resolved'),
  ('pilot_leads', 'status', 'new'),
  ('pilot_leads', 'status', 'call'),
  ('pilot_leads', 'status', 'checking'),
  ('pilot_leads', 'status', 'approved'),
  ('pilot_leads', 'status', 'live'),
  ('pilot_leads', 'status', 'declined'),
  ('brand_checks', 'decision', 'pending'),
  ('brand_checks', 'decision', 'approved'),
  ('brand_checks', 'decision', 'declined'),
  ('brand_checks', 'decision', 'suspended')
)
select 'missing column' as problem, e.table_name, e.column_name, 'ontology has it, database does not' as detail
  from expected e left join actual a using (table_name, column_name) where a.column_name is null
union all
select 'extra column', a.table_name, a.column_name, 'database has it, ontology does not'
  from actual a left join expected e using (table_name, column_name) where e.column_name is null
union all
select 'type differs', e.table_name, e.column_name, 'ontology ' || e.data_type || ', database ' || a.data_type
  from expected e join actual a using (table_name, column_name) where e.data_type <> a.data_type
union all
select 'required differs', e.table_name, e.column_name, 'ontology nullable=' || e.is_nullable || ', database nullable=' || a.is_nullable
  from expected e join actual a using (table_name, column_name) where e.is_nullable <> a.is_nullable
union all
select 'table not in ontology', t.table_name::text, null, 'add it to verity.ontology.yaml'
  from information_schema.tables t
  where t.table_schema = 'public' and t.table_type = 'BASE TABLE'
    and t.table_name not in (select distinct table_name from expected)
union all
select 'enum value not allowed', v.table_name, v.column_name, 'no CHECK constraint allows ' || quote_literal(v.value)
  from enum_values v
  where not exists (
    select 1 from pg_constraint c join pg_class t on t.oid = c.conrelid join pg_namespace n on n.oid = t.relnamespace
    where n.nspname = 'public' and t.relname = v.table_name and c.contype = 'c'
      and pg_get_constraintdef(c.oid) like '%' || v.column_name || '%'
      and pg_get_constraintdef(c.oid) like '%''' || v.value || '''%')
order by 2, 3;
