-- GENERATED from ontology/verity.ontology.yaml by ontology/gen.mjs. Do not edit.
-- Read-only graph over the ontology. Views run with the caller's permissions (RLS applies).

create or replace view public.ontology_edges with (security_invoker = true) as
  select 'Product'::text as src_type, id::text as src_id, 'made by'::text as rel, 'makes'::text as inverse, 'Brand'::text as dst_type, brand_id::text as dst_id
  from public.products where brand_id is not null
  union all
  select 'Batch'::text as src_type, id::text as src_id, 'batch of'::text as rel, 'has batches'::text as inverse, 'Product'::text as dst_type, product_id::text as dst_id
  from public.batches where product_id is not null
  union all
  select 'Batch'::text as src_type, id::text as src_id, 'belongs to'::text as rel, 'has batches'::text as inverse, 'Brand'::text as dst_type, brand_id::text as dst_id
  from public.batches where brand_id is not null
  union all
  select 'Tag'::text as src_type, id::text as src_id, 'in batch'::text as rel, 'contains'::text as inverse, 'Batch'::text as dst_type, batch_id::text as dst_id
  from public.tags where batch_id is not null
  union all
  select 'Tag'::text as src_type, id::text as src_id, 'belongs to'::text as rel, 'has tags'::text as inverse, 'Brand'::text as dst_type, brand_id::text as dst_id
  from public.tags where brand_id is not null
  union all
  select 'Tag'::text as src_type, id::text as src_id, 'encoded by'::text as rel, 'encoded'::text as inverse, 'Staff'::text as dst_type, encoded_by::text as dst_id
  from public.tags where encoded_by is not null
  union all
  select 'Scan'::text as src_type, id::text as src_id, 'check of'::text as rel, 'scanned as'::text as inverse, 'Tag'::text as dst_type, tag_id::text as dst_id
  from public.scans where tag_id is not null
  union all
  select 'Scan'::text as src_type, id::text as src_id, 'shows product'::text as rel, 'shown in'::text as inverse, 'Product'::text as dst_type, product_id::text as dst_id
  from public.scans where product_id is not null
  union all
  select 'Scan'::text as src_type, id::text as src_id, 'for brand'::text as rel, 'has scans'::text as inverse, 'Brand'::text as dst_type, brand_id::text as dst_id
  from public.scans where brand_id is not null
  union all
  select 'Alert'::text as src_type, id::text as src_id, 'raised by'::text as rel, 'raised'::text as inverse, 'Scan'::text as dst_type, scan_id::text as dst_id
  from public.alerts where scan_id is not null
  union all
  select 'Alert'::text as src_type, id::text as src_id, 'about tag'::text as rel, 'has alerts'::text as inverse, 'Tag'::text as dst_type, tag_id::text as dst_id
  from public.alerts where tag_id is not null
  union all
  select 'Alert'::text as src_type, id::text as src_id, 'for brand'::text as rel, 'has alerts'::text as inverse, 'Brand'::text as dst_type, brand_id::text as dst_id
  from public.alerts where brand_id is not null
  union all
  select 'Region'::text as src_type, id::text as src_id, 'market of'::text as rel, 'sells into'::text as inverse, 'Brand'::text as dst_type, brand_id::text as dst_id
  from public.regions where brand_id is not null
  union all
  select 'BrandCheck'::text as src_type, id::text as src_id, 'checks'::text as rel, 'checked by'::text as inverse, 'Brand'::text as dst_type, brand_id::text as dst_id
  from public.brand_checks where brand_id is not null
  union all
  select 'BrandCheck'::text as src_type, id::text as src_id, 'decided by'::text as rel, 'decided'::text as inverse, 'Staff'::text as dst_type, decided_by::text as dst_id
  from public.brand_checks where decided_by is not null
  union all
  select 'PilotLead'::text as src_type, id::text as src_id, 'became'::text as rel, 'came from'::text as inverse, 'Brand'::text as dst_type, brand_id::text as dst_id
  from public.pilot_leads where brand_id is not null
  union all
  select 'BatchRegion'::text as src_type, id::text as src_id, 'limits'::text as rel, 'sold in'::text as inverse, 'Batch'::text as dst_type, batch_id::text as dst_id
  from public.batch_regions where batch_id is not null
  union all
  select 'BatchRegion'::text as src_type, id::text as src_id, 'allows'::text as rel, 'allowed for'::text as inverse, 'Region'::text as dst_type, region_id::text as dst_id
  from public.batch_regions where region_id is not null
  union all
  select 'Stockist'::text as src_type, id::text as src_id, 'sells in'::text as rel, 'has stockists'::text as inverse, 'Region'::text as dst_type, region_id::text as dst_id
  from public.stockists where region_id is not null
  union all
  select 'Stockist'::text as src_type, id::text as src_id, 'stocks'::text as rel, 'has stockists'::text as inverse, 'Brand'::text as dst_type, brand_id::text as dst_id
  from public.stockists where brand_id is not null;

-- Walks links in both directions from one object, up to p_depth hops (max 4), returning at most p_limit objects.
create or replace function public.ontology_neighbors(p_type text, p_id text, p_depth int default 2, p_limit int default 500)
returns table (depth int, obj_type text, obj_id text, via text, from_type text, from_id text)
language sql stable security invoker set search_path = public as $$
  with recursive walk (depth, obj_type, obj_id, via, from_type, from_id, path) as (
    select 0, p_type, p_id, null::text, null::text, null::text, array[p_type || ':' || p_id]
    union all
    select w.depth + 1, n.t, n.i, n.r, w.obj_type, w.obj_id, w.path || (n.t || ':' || n.i)
    from walk w
    cross join lateral (
      select e.dst_type as t, e.dst_id as i, e.rel as r from public.ontology_edges e
       where e.src_type = w.obj_type and e.src_id = w.obj_id
      union all
      select e.src_type, e.src_id, e.inverse from public.ontology_edges e
       where e.dst_type = w.obj_type and e.dst_id = w.obj_id
    ) n
    where w.depth < least(greatest(p_depth, 0), 4) and not ((n.t || ':' || n.i) = any (w.path))
  )
  select depth, obj_type, obj_id, via, from_type, from_id from (
    select distinct on (obj_type, obj_id) * from walk order by obj_type, obj_id, depth
  ) d order by depth, obj_type, obj_id limit greatest(p_limit, 1);
$$;

-- Every scan of each tag in order, with where and what it showed.
create or replace view public.ontology_tag_journey with (security_invoker = true) as
  select s.tag_id, row_number() over (partition by s.tag_id order by s.created_at) as step,
         s.created_at, s.place, s.verdict, s.source, s.ctr
  from public.scans s where s.tag_id is not null;

-- Per batch, genuine versus suspicious scans in the last 7 days. Suspicious means copied, forged or cancelled.
create or replace view public.ontology_batch_risk with (security_invoker = true) as
  select b.id as batch_id, b.code, b.brand_id,
         count(*) filter (where s.verdict = 'GENUINE' and s.created_at > now() - interval '7 days') as genuine_7d,
         count(*) filter (where s.verdict in ('REPLAYED','FORGED','CANCELLED_TAG') and s.created_at > now() - interval '7 days') as suspicious_7d,
         count(distinct s.place) filter (where s.created_at > now() - interval '7 days') as places_7d
  from public.batches b
  left join public.tags t on t.batch_id = b.id
  left join public.scans s on s.tag_id = t.id
  group by b.id, b.code, b.brand_id;

-- Genuine shopper scans from a country outside every market the tag's batch is sold in.
create or replace view public.ontology_grey_market_scans with (security_invoker = true) as
  select s.id as scan_id, s.created_at, s.brand_id, s.tag_id, t.batch_id, s.country, s.place,
         public.market_countries(t.batch_id) as allowed
  from public.scans s
  join public.tags t on t.id = s.tag_id
  where s.verdict = 'GENUINE' and s.source = 'shopper' and s.country is not null
    and cardinality(public.market_countries(t.batch_id)) > 0
    and not (s.country = any (public.market_countries(t.batch_id)));

-- Staff read these through RLS on the underlying tables; anonymous visitors get nothing.
revoke all on public.ontology_edges from anon, public;
grant select on public.ontology_edges to authenticated;
revoke all on public.ontology_tag_journey from anon, public;
grant select on public.ontology_tag_journey to authenticated;
revoke all on public.ontology_batch_risk from anon, public;
grant select on public.ontology_batch_risk to authenticated;
revoke all on public.ontology_grey_market_scans from anon, public;
grant select on public.ontology_grey_market_scans to authenticated;
revoke all on function public.ontology_neighbors(text, text, int, int) from anon, public;
grant execute on function public.ontology_neighbors(text, text, int, int) to authenticated;
