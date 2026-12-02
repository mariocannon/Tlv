-- Customer onboarding: a brand check (due diligence) per brand, and a hard gate so no physical tag can
-- be encoded or re-activated for a brand until its check is approved and not overdue for review.

-- 1. Application pipeline statuses follow the onboarding flow.
alter table public.pilot_leads drop constraint if exists pilot_leads_status_check;
update public.pilot_leads set status = case status when 'contacted' then 'call' when 'pilot' then 'live' else status end;
alter table public.pilot_leads add constraint pilot_leads_status_check
  check (status in ('new', 'call', 'checking', 'approved', 'live', 'declined'));
alter table public.pilot_leads add column if not exists brand_id uuid references public.brands on delete set null;

-- 2. One brand check per brand: five checks, each with a tick and a note, then a recorded decision.
create table public.brand_checks (
  id uuid primary key default gen_random_uuid(),
  brand_id uuid not null unique references public.brands on delete cascade,
  nzbn text check (nzbn is null or nzbn ~ '^[0-9]{13}$'),
  legal_name text check (char_length(legal_name) <= 200),
  company_ok boolean not null default false,
  company_note text check (char_length(company_note) <= 500),
  authority_ok boolean not null default false,
  authority_note text check (char_length(authority_note) <= 500),
  trademark_ok boolean not null default false,
  trademark_note text check (char_length(trademark_note) <= 500),
  domain_ok boolean not null default false,
  domain_note text check (char_length(domain_note) <= 500),
  credentials_ok boolean not null default false,
  credentials_note text check (char_length(credentials_note) <= 500),
  decision text not null default 'pending' check (decision in ('pending', 'approved', 'declined', 'suspended')),
  decision_note text check (char_length(decision_note) <= 1000),
  decided_by uuid,
  decided_at timestamptz,
  review_due date,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  -- Approval needs every check ticked and a review date.
  constraint approved_needs_all_checks check (decision <> 'approved' or
    (company_ok and authority_ok and trademark_ok and domain_ok and credentials_ok and review_due is not null and decided_at is not null))
);
alter table public.brand_checks enable row level security;
create policy staff_all_brand_checks on public.brand_checks for all to authenticated using (public.is_staff()) with check (public.is_staff());

create or replace function public.touch_brand_check() returns trigger language plpgsql set search_path = public as $$
begin new.updated_at := now(); return new; end $$;
create trigger brand_checks_touch before update on public.brand_checks for each row execute function public.touch_brand_check();
revoke all on function public.touch_brand_check() from anon, authenticated, public;

-- 3. Is this brand cleared to have physical tags encoded?
create or replace function public.brand_verified(p_brand_id uuid) returns boolean
language sql stable security invoker set search_path = public as $$
  select exists (select 1 from public.brand_checks c
                 where c.brand_id = p_brand_id and c.decision = 'approved' and c.review_due >= current_date);
$$;
revoke all on function public.brand_verified(uuid) from anon, public;
grant execute on function public.brand_verified(uuid) to authenticated, service_role;

-- 4. The gate, enforced by the database whoever writes: a physical tag (anything but a virtual demo tag)
-- can't be created or set back to active for a brand that isn't verified. Existing tags keep working.
create or replace function public.enforce_verified_brand() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  if new.chip <> 'virtual' and new.status = 'active'
     and (tg_op = 'INSERT' or old.status is distinct from 'active' or old.brand_id is distinct from new.brand_id)
     and not exists (select 1 from public.brand_checks c
                     where c.brand_id = new.brand_id and c.decision = 'approved' and c.review_due >= current_date) then
    raise exception 'Brand check not approved for this brand. Finish its brand check on the dashboard before encoding tags.'
      using errcode = 'P0001';
  end if;
  return new;
end $$;
revoke all on function public.enforce_verified_brand() from anon, authenticated, public;
create trigger tags_require_verified_brand before insert or update on public.tags
  for each row execute function public.enforce_verified_brand();

-- 5. Verity's own brands and Mario's test brands are approved at rollout so testing carries on.
insert into public.brand_checks (brand_id, company_ok, company_note, authority_ok, trademark_ok, domain_ok, credentials_ok,
                                 decision, decision_note, decided_at, review_due)
select id, true, 'Internal brand', true, true, true, true, 'approved',
       'Internal or owner test brand, approved when the brand-check gate was introduced.', now(), current_date + 365
from public.brands where slug in ('demo', 'selftest', 'ghost', 'mts')
on conflict (brand_id) do nothing;
