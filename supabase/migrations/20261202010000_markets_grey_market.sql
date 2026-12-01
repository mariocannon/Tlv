-- Grey-market detection: brands define the countries they sell in (regions), optionally limit a batch to
-- some regions, and list authorised stockists. Scans record the phone's time zone and the country it maps to.

alter table public.scans add column if not exists tz text;
alter table public.scans add column if not exists country text check (country ~ '^[A-Z]{2}$');

create table public.regions (
  id uuid primary key default gen_random_uuid(),
  brand_id uuid not null references public.brands on delete cascade,
  name text not null check (char_length(name) between 1 and 80),
  countries text[] not null check (cardinality(countries) > 0 and array_to_string(countries, ',') ~ '^[A-Z]{2}(,[A-Z]{2})*$'),
  created_at timestamptz not null default now(),
  unique (brand_id, name)
);
create table public.batch_regions (
  id uuid primary key default gen_random_uuid(),
  batch_id uuid not null references public.batches on delete cascade,
  region_id uuid not null references public.regions on delete cascade,
  created_at timestamptz not null default now(),
  unique (batch_id, region_id)
);
create table public.stockists (
  id uuid primary key default gen_random_uuid(),
  brand_id uuid not null references public.brands on delete cascade,
  region_id uuid not null references public.regions on delete cascade,
  name text not null check (char_length(name) between 1 and 120),
  url text check (url is null or url ~ '^https?://'),
  created_at timestamptz not null default now()
);
create index regions_brand_idx on public.regions (brand_id);
create index batch_regions_region_idx on public.batch_regions (region_id);
create index stockists_brand_idx on public.stockists (brand_id);
create index stockists_region_idx on public.stockists (region_id);
create index alerts_tag_rule_idx on public.alerts (tag_id, rule, created_at desc);

alter table public.regions enable row level security;
alter table public.batch_regions enable row level security;
alter table public.stockists enable row level security;
create policy staff_all_regions on public.regions for all to authenticated using (public.is_staff()) with check (public.is_staff());
create policy staff_all_batch_regions on public.batch_regions for all to authenticated using (public.is_staff()) with check (public.is_staff());
create policy staff_all_stockists on public.stockists for all to authenticated using (public.is_staff()) with check (public.is_staff());

-- Countries a batch may be sold in: its own regions if it has any, otherwise all its brand's regions.
-- Empty array = the brand hasn't set any markets, so nothing counts as grey market.
create or replace function public.market_countries(p_batch_id uuid) returns text[]
language sql stable security invoker set search_path = public as $$
  select coalesce(array_agg(distinct c order by c), '{}'::text[]) from (
    select unnest(r.countries) as c
    from public.regions r join public.batches b on b.brand_id = r.brand_id
    where b.id = p_batch_id
      and (not exists (select 1 from public.batch_regions br where br.batch_id = b.id)
           or exists (select 1 from public.batch_regions br where br.batch_id = b.id and br.region_id = r.id))
  ) x;
$$;
revoke all on function public.market_countries(uuid) from anon, public;
grant execute on function public.market_countries(uuid) to authenticated, service_role;
