-- Per-brand choice: tell shoppers when a genuine product was scanned outside its markets.
-- Off by default. market_notice overrides the default wording ("Made for sale in ...").
alter table public.brands add column if not exists show_market_notice boolean not null default false;
alter table public.brands add column if not exists market_notice text check (market_notice is null or char_length(market_notice) <= 240);
