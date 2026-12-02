#!/usr/bin/env node
// Verity ontology engine: reads verity.ontology.yaml and writes every artefact that depends on it.
//
//   node ontology/gen.mjs            write all generated files
//   node ontology/gen.mjs --check    fail if any generated file is out of date (for CI)
//
// Outputs (never edit these by hand):
//   supabase/functions/_shared/ontology.ts          TypeScript types, enums, links, actions
//   app/src/main/java/nz/cardforge/verity/Ontology.java   Java enums and table names
//   ontology/generated/ontology.md                  Human docs with an ER diagram (Mermaid)
//   ontology/generated/graph.sql                    ontology_edges view, ontology_neighbors(), derived views
//   ontology/generated/check.sql                    Drift check: run against the database, no rows = in sync
import { readFileSync, writeFileSync, mkdirSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { parse } from "yaml";

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, "..");
const src = readFileSync(join(here, "verity.ontology.yaml"), "utf8");
const O = parse(src);

// ---------------------------------------------------------------- validate
const TYPES = { uuid: "uuid", text: "text", "text[]": "ARRAY", int: "integer", bigint: "bigint", bool: "boolean", date: "date", timestamptz: "timestamp with time zone" };
const errors = [];
const objs = O.objects ?? {};
const enums = O.enums ?? {};
for (const [name, o] of Object.entries(objs)) {
  if (!/^[A-Z][A-Za-z]+$/.test(name)) errors.push(`object ${name}: use PascalCase`);
  if (!o.planned && !o.table) errors.push(`object ${name}: needs a table (or planned: true)`);
  o.key ??= "id";
  if (!o.properties?.[o.key]) errors.push(`object ${name}: key ${o.key} is not a property`);
  if (o.title && !o.properties?.[o.title]) errors.push(`object ${name}: title ${o.title} is not a property`);
  for (const [p, d] of Object.entries(o.properties ?? {})) {
    if (!TYPES[d.type]) errors.push(`${name}.${p}: unknown type ${d.type}`);
    if (d.enum && !enums[d.enum]) errors.push(`${name}.${p}: unknown enum ${d.enum}`);
    if (d.db_check && !d.enum) errors.push(`${name}.${p}: db_check needs an enum`);
  }
}
for (const l of O.links ?? []) {
  const f = objs[l.from], t = objs[l.to];
  if (!f || !t) { errors.push(`link ${l.from}->${l.to}: unknown object`); continue; }
  const fp = f.properties?.[l.prop];
  if (!fp) { errors.push(`link ${l.from}.${l.prop}: no such property`); continue; }
  const tk = t.properties[t.key];
  if (fp.type !== tk.type) errors.push(`link ${l.from}.${l.prop} (${fp.type}) -> ${l.to}.${t.key} (${tk.type}): types differ`);
  if (!l.planned && (f.planned || t.planned)) errors.push(`link ${l.from}->${l.to}: touches a planned object, mark it planned`);
  if (!l.verb || !l.inverse) errors.push(`link ${l.from}.${l.prop}: needs verb and inverse`);
}
for (const a of O.actions ?? []) if (!objs[a.on]) errors.push(`action ${a.name}: unknown object ${a.on}`);
for (const d of O.derived ?? []) if (!/^[a-z_]+$/.test(d.name)) errors.push(`derived ${d.name}: use snake_case`);
if (errors.length) { console.error("ontology: invalid\n  " + errors.join("\n  ")); process.exit(1); }

const live = Object.entries(objs).filter(([, o]) => !o.planned);
const liveLinks = (O.links ?? []).filter((l) => !l.planned);
const HEADER = (c) => `${c} GENERATED from ontology/verity.ontology.yaml by ontology/gen.mjs. Do not edit.`;
const q = (s) => `'${String(s).replace(/'/g, "''")}'`;

// ---------------------------------------------------------------- TypeScript
function ts() {
  const tsType = { uuid: "string", text: "string", "text[]": "string[]", int: "number", bigint: "number", bool: "boolean", date: "string", timestamptz: "string" };
  let out = `// ${HEADER("").trim()}\n\n`;
  for (const [n, vals] of Object.entries(enums)) {
    out += `export const ${n} = ${JSON.stringify(vals)} as const;\nexport type ${n} = (typeof ${n})[number];\n\n`;
  }
  for (const [n, o] of Object.entries(objs)) {
    out += `/** ${o.describe ?? n}${o.planned ? " (planned: no table yet)" : ""} */\nexport interface ${n} {\n`;
    for (const [p, d] of Object.entries(o.properties)) {
      const t = d.enum ?? tsType[d.type];
      out += `${d.describe ? `  /** ${d.describe} */\n` : ""}  ${p}: ${t}${d.required ? "" : " | null"};\n`;
    }
    out += `}\n\n`;
  }
  const tables = Object.fromEntries(live.map(([n, o]) => [n, o.table]));
  out += `export const TABLES = ${JSON.stringify(tables, null, 2)} as const;\n\n`;
  out += `export const LINKS = ${JSON.stringify((O.links ?? []).map(({ from, prop, to, verb, inverse, planned }) => ({ from, prop, to, verb, inverse, planned: !!planned })), null, 2)} as const;\n\n`;
  out += `export const ACTIONS = ${JSON.stringify(O.actions ?? [], null, 2)} as const;\n`;
  return out;
}

// ---------------------------------------------------------------- Java
function java() {
  const cname = (v) => v.toUpperCase().replace(/[^A-Z0-9]+/g, "_").replace(/^(\d)/, "_$1");
  let out = `// ${HEADER("").trim()}\npackage nz.cardforge.verity;\n\n/** Verity ontology: enums and table names shared with the server. */\npublic final class Ontology {\n    private Ontology() { }\n\n`;
  for (const [n, vals] of Object.entries(enums)) {
    out += `    public enum ${n} {\n`;
    out += vals.map((v) => `        ${cname(v)}("${v}")`).join(",\n") + ";\n\n";
    out += `        public final String value;\n        ${n}(String value) { this.value = value; }\n\n`;
    out += `        /** Returns null for an unknown value, so a newer server never crashes an older app. */\n`;
    out += `        public static ${n} fromValue(String v) {\n            for (${n} e : values()) if (e.value.equals(v)) return e;\n            return null;\n        }\n    }\n\n`;
  }
  out += `    /** Table names. */\n    public static final class Table {\n        private Table() { }\n`;
  for (const [n, o] of live) out += `        public static final String ${cname(n)} = "${o.table}";\n`;
  out += `    }\n}\n`;
  return out;
}

// ---------------------------------------------------------------- docs
function md() {
  let out = `<!-- ${HEADER("").trim()} -->\n# Verity ontology (version ${O.version})\n\n`;
  out += `Objects, links, actions and derived facts. Objects marked *planned* have no table yet.\n\n## Diagram\n\n\`\`\`mermaid\nerDiagram\n`;
  for (const [n, o] of Object.entries(objs)) {
    out += `    ${n} {\n`;
    for (const [p, d] of Object.entries(o.properties)) out += `        ${d.type.replace("[]", "_list")} ${p}${p === o.key ? " PK" : ""}\n`;
    out += `    }\n`;
  }
  for (const l of O.links ?? []) {
    const req = objs[l.from].properties[l.prop].required;
    out += `    ${l.to} ${req ? "||" : "|o"}--o{ ${l.from} : "${l.inverse}"\n`;
  }
  out += "```\n\n## Objects\n\n";
  for (const [n, o] of Object.entries(objs)) {
    out += `### ${n}${o.planned ? " (planned)" : ""}\n\n${o.describe ?? ""}${o.table ? ` Table \`${o.table}\`, key \`${o.key}\`.` : ""}\n\n| Property | Type | Required | Notes |\n| --- | --- | --- | --- |\n`;
    for (const [p, d] of Object.entries(o.properties)) {
      const note = [d.enum ? `one of ${enums[d.enum].map((v) => `\`${v}\``).join(", ")}` : "", d.describe ?? ""].filter(Boolean).join(". ");
      out += `| \`${p}\` | ${d.type} | ${d.required ? "yes" : ""} | ${note} |\n`;
    }
    out += "\n";
  }
  out += `## Links\n\n| From | Reads as | To | Via |\n| --- | --- | --- | --- |\n`;
  for (const l of O.links ?? []) out += `| ${l.from} | ${l.verb} | ${l.to} | \`${l.from}.${l.prop}\`${l.planned ? " (planned)" : ""} |\n`;
  out += `\n## Actions\n\n| Action | On | Who | Where | Effect |\n| --- | --- | --- | --- | --- |\n`;
  for (const a of O.actions ?? []) out += `| \`${a.name}\` | ${a.on} | ${a.by} | ${a.via} | ${a.effect} |\n`;
  out += `\n## Derived facts\n\nEach is a view \`ontology_<name>\` that runs with the caller's permissions.\n\n`;
  for (const d of O.derived ?? []) out += `- **${d.name}**: ${d.describe}\n`;
  out += `\n## Graph queries\n\n\`ontology_edges\` lists every link instance as (src_type, src_id, rel, inverse, dst_type, dst_id). \`ontology_neighbors(type, id, depth, limit)\` walks it both ways, for example \`select * from ontology_neighbors('Tag', '<tag id>', 2)\`.\n`;
  return out;
}

// ---------------------------------------------------------------- graph SQL
function graphSql() {
  let out = `-- ${HEADER("").trim()}\n-- Read-only graph over the ontology. Views run with the caller's permissions (RLS applies).\n\n`;
  out += `create or replace view public.ontology_edges with (security_invoker = true) as\n`;
  out += liveLinks.map((l) => {
    const f = objs[l.from], t = objs[l.to];
    return `  select ${q(l.from)}::text as src_type, ${f.key}::text as src_id, ${q(l.verb)}::text as rel, ${q(l.inverse)}::text as inverse, ${q(l.to)}::text as dst_type, ${l.prop}::text as dst_id\n  from public.${f.table} where ${l.prop} is not null`;
  }).join("\n  union all\n") + ";\n\n";
  out += `-- Walks links in both directions from one object, up to p_depth hops (max 4), returning at most p_limit objects.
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
$$;\n\n`;
  for (const d of O.derived ?? []) {
    out += `-- ${d.describe}\ncreate or replace view public.ontology_${d.name} with (security_invoker = true) as\n${d.sql.trim().replace(/^/gm, "  ")};\n\n`;
  }
  const views = ["ontology_edges", ...(O.derived ?? []).map((d) => `ontology_${d.name}`)];
  out += `-- Staff read these through RLS on the underlying tables; anonymous visitors get nothing.\n`;
  for (const v of views) out += `revoke all on public.${v} from anon, public;\ngrant select on public.${v} to authenticated;\n`;
  out += `revoke all on function public.ontology_neighbors(text, text, int, int) from anon, public;\ngrant execute on function public.ontology_neighbors(text, text, int, int) to authenticated;\n`;
  return out;
}

// ---------------------------------------------------------------- drift check SQL
function checkSql() {
  const rows = [];
  for (const [, o] of live) for (const [p, d] of Object.entries(o.properties)) rows.push(`(${q(o.table)}, ${q(p)}, ${q(TYPES[d.type])}, ${d.required ? "'NO'" : "'YES'"})`);
  const enumRows = [];
  for (const [, o] of live) for (const [p, d] of Object.entries(o.properties)) if (d.db_check) for (const v of enums[d.enum]) enumRows.push(`(${q(o.table)}, ${q(p)}, ${q(v)})`);
  return `-- ${HEADER("").trim()}
-- Compares the ontology with the live database. No rows back means they match.
with expected (table_name, column_name, data_type, is_nullable) as (values
  ${rows.join(",\n  ")}
), actual as (
  select table_name::text, column_name::text, data_type::text, is_nullable::text
  from information_schema.columns
  where table_schema = 'public' and table_name in (select distinct table_name from expected)
), enum_values (table_name, column_name, value) as (values
  ${enumRows.join(",\n  ")}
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
`;
}

// ---------------------------------------------------------------- write / check
const outputs = {
  "supabase/functions/_shared/ontology.ts": ts(),
  "app/src/main/java/nz/cardforge/verity/Ontology.java": java(),
  "encoder/src/main/java/nz/verity/encoder/Ontology.java": java().replace("package nz.cardforge.verity;", "package nz.verity.encoder;"),
  "ontology/generated/ontology.md": md(),
  "ontology/generated/graph.sql": graphSql(),
  "ontology/generated/check.sql": checkSql(),
};
const checking = process.argv.includes("--check");
let stale = 0;
for (const [rel, text] of Object.entries(outputs)) {
  const p = join(root, rel);
  if (checking) {
    let cur = null;
    try { cur = readFileSync(p, "utf8"); } catch { /* missing */ }
    if (cur !== text) { console.error(`ontology: ${rel} is out of date. Run node ontology/gen.mjs`); stale++; }
  } else {
    mkdirSync(dirname(p), { recursive: true });
    writeFileSync(p, text);
    console.log(`ontology: wrote ${rel}`);
  }
}
if (checking) {
  if (stale) process.exit(1);
  console.log(`ontology: ${Object.keys(objs).length} objects, ${(O.links ?? []).length} links, ${(O.actions ?? []).length} actions, ${(O.derived ?? []).length} derived facts. Generated files up to date.`);
}
