# Verity ontology engine

`verity.ontology.yaml` is the one model of Verity: objects, links, actions and derived facts.
Everything else that describes the data is generated from it.

    cd ontology && npm install
    node gen.mjs            # regenerate everything
    node gen.mjs --check    # CI: fails if a generated file is out of date

| Output | Used by |
| --- | --- |
| `supabase/functions/_shared/ontology.ts` | Edge functions (types, enums, links, actions) |
| `app/src/main/java/nz/cardforge/verity/Ontology.java` | Android encoder (enums, table names) |
| `generated/ontology.md` | People: docs plus an ER diagram |
| `generated/graph.sql` | Database: `ontology_edges`, `ontology_neighbors()`, derived views |
| `generated/check.sql` | Drift check: run it against the database; no rows means in sync |

## Changing the model

1. Edit `verity.ontology.yaml` (add the property, enum value, link or derived fact).
2. Write the matching migration in `supabase/migrations/` (the ontology describes, migrations change).
3. `node gen.mjs`, commit the YAML, migration and generated files together.
4. Run `generated/check.sql` against the database after the migration: it must return no rows.

Planned objects (`Region`, `Stockist`) are design only until their tables exist; then drop `planned: true`.

## Graph queries (staff only, RLS applies)

    select * from ontology_neighbors('Tag', '<tag id>', 2);      -- everything within 2 links
    select * from ontology_tag_journey where tag_id = '<tag id>'; -- the tag's scans in order
    select * from ontology_batch_risk order by suspicious_7d desc;
