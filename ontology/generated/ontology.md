<!-- GENERATED from ontology/verity.ontology.yaml by ontology/gen.mjs. Do not edit. -->
# Verity ontology (version 1)

Objects, links, actions and derived facts. Objects marked *planned* have no table yet.

## Diagram

```mermaid
erDiagram
    Brand {
        uuid id PK
        text slug
        text name
        text accent
        text story
        text link_label
        text link_url
        uuid key_secret_id
        timestamptz created_at
    }
    Product {
        uuid id PK
        uuid brand_id
        text name
        text details
        timestamptz created_at
    }
    Batch {
        uuid id PK
        uuid brand_id
        uuid product_id
        text code
        text tag_type
        int planned_qty
        timestamptz created_at
    }
    Tag {
        uuid id PK
        uuid brand_id
        uuid batch_id
        text uid
        text status
        text chip
        int last_ctr
        int scan_count
        timestamptz first_scan_at
        timestamptz last_scan_at
        timestamptz encoded_at
        uuid encoded_by
        bool is_virtual
        int virtual_ctr
        text virtual_last_url
        text short_code
    }
    Scan {
        bigint id PK
        uuid brand_id
        uuid tag_id
        uuid product_id
        text uid
        int ctr
        text verdict
        text source
        text place
        text user_agent
        timestamptz created_at
    }
    Alert {
        uuid id PK
        uuid brand_id
        uuid tag_id
        bigint scan_id
        text rule
        text severity
        text message
        text status
        timestamptz created_at
    }
    Staff {
        uuid user_id PK
        timestamptz created_at
    }
    PilotLead {
        bigint id PK
        timestamptz created_at
        text name
        text email
        text company
        text product
        text volume
        text message
        text status
    }
    Region {
        uuid id PK
        uuid brand_id
        text name
        text places
    }
    Stockist {
        uuid id PK
        uuid brand_id
        uuid region_id
        text name
        text url
    }
    Brand ||--o{ Product : "makes"
    Product ||--o{ Batch : "has batches"
    Brand ||--o{ Batch : "has batches"
    Batch ||--o{ Tag : "contains"
    Brand ||--o{ Tag : "has tags"
    Staff |o--o{ Tag : "encoded"
    Tag |o--o{ Scan : "scanned as"
    Product |o--o{ Scan : "shown in"
    Brand ||--o{ Scan : "has scans"
    Scan |o--o{ Alert : "raised"
    Tag |o--o{ Alert : "has alerts"
    Brand ||--o{ Alert : "has alerts"
    Brand ||--o{ Region : "sells into"
    Region ||--o{ Stockist : "has stockists"
    Brand ||--o{ Stockist : "has stockists"
```

## Objects

### Brand

A company whose products carry Verity tags. Owns its master keys. Table `brands`, key `id`.

| Property | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid | yes |  |
| `slug` | text | yes | Short name in tap URLs, ^[a-z0-9-]{2,32}$ |
| `name` | text | yes |  |
| `accent` | text | yes | Brand colour, #RRGGBB |
| `story` | text |  |  |
| `link_label` | text |  |  |
| `link_url` | text |  |  |
| `key_secret_id` | uuid |  | Vault secret holding the brand's {meta, mac, cfg} keys. Never exposed. |
| `created_at` | timestamptz | yes |  |

### Product

Something a brand sells, such as a 500 g jar of UMF 15+ honey. Table `products`, key `id`.

| Property | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid | yes |  |
| `brand_id` | uuid | yes |  |
| `name` | text | yes |  |
| `details` | text |  |  |
| `created_at` | timestamptz | yes |  |

### Batch

A production run of one product that gets a set of tags. Table `batches`, key `id`.

| Property | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid | yes |  |
| `brand_id` | uuid | yes |  |
| `product_id` | uuid | yes |  |
| `code` | text | yes |  |
| `tag_type` | text | yes |  |
| `planned_qty` | int | yes |  |
| `created_at` | timestamptz | yes |  |

### Tag

One physical (or virtual) NFC tag on one item. Its counter only ever goes up. Table `tags`, key `id`.

| Property | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid | yes |  |
| `brand_id` | uuid | yes |  |
| `batch_id` | uuid | yes |  |
| `uid` | text | yes | 7-byte chip UID, 14 uppercase hex |
| `status` | text | yes | one of `active`, `cancelled`, `reset` |
| `chip` | text | yes | one of `ntag424`, `ntag21x`, `ultralight`, `virtual` |
| `last_ctr` | int | yes | Highest accepted tap counter, -1 before the first tap |
| `scan_count` | int | yes |  |
| `first_scan_at` | timestamptz |  |  |
| `last_scan_at` | timestamptz |  |  |
| `encoded_at` | timestamptz | yes |  |
| `encoded_by` | uuid |  |  |
| `is_virtual` | bool | yes |  |
| `virtual_ctr` | int | yes |  |
| `virtual_last_url` | text |  |  |
| `short_code` | text |  | Static link code for Ultralight test tags |

### Scan

One check of a tag, by a shopper or by staff (qc). Written only by the verify function. Table `scans`, key `id`.

| Property | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | bigint | yes |  |
| `brand_id` | uuid | yes |  |
| `tag_id` | uuid |  |  |
| `product_id` | uuid |  |  |
| `uid` | text |  |  |
| `ctr` | int |  |  |
| `verdict` | text | yes | one of `GENUINE`, `REPLAYED`, `FORGED`, `UNKNOWN_TAG`, `CANCELLED_TAG`, `BROKEN_LINK` |
| `source` | text | yes | one of `shopper`, `qc` |
| `place` | text |  | City from the phone's time zone, e.g. Auckland |
| `user_agent` | text |  |  |
| `created_at` | timestamptz | yes |  |

### Alert

Something a brand should look at, raised by a scan. Table `alerts`, key `id`.

| Property | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid | yes |  |
| `brand_id` | uuid | yes |  |
| `tag_id` | uuid |  |  |
| `scan_id` | bigint |  |  |
| `rule` | text | yes | one of `replay`, `forgery`, `unknown`, `cancelled`, `two_places` |
| `severity` | text | yes | one of `high`, `medium`, `low` |
| `message` | text | yes |  |
| `status` | text | yes | one of `open`, `resolved` |
| `created_at` | timestamptz | yes |  |

### Staff

A Verity team member who can use the dashboard and the encoder app. Table `staff`, key `user_id`.

| Property | Type | Required | Notes |
| --- | --- | --- | --- |
| `user_id` | uuid | yes |  |
| `created_at` | timestamptz | yes |  |

### PilotLead

A brand that applied for the pilot from the landing page. Table `pilot_leads`, key `id`.

| Property | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | bigint | yes |  |
| `created_at` | timestamptz | yes |  |
| `name` | text | yes |  |
| `email` | text | yes |  |
| `company` | text | yes |  |
| `product` | text |  |  |
| `volume` | text |  |  |
| `message` | text |  |  |
| `status` | text | yes | one of `new`, `contacted`, `pilot`, `declined` |

### Region (planned)

An area a brand sells into, such as New Zealand or Guangdong.

| Property | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid | yes |  |
| `brand_id` | uuid | yes |  |
| `name` | text | yes |  |
| `places` | text |  | Time-zone cities that count as inside this region |

### Stockist (planned)

An authorised seller of a brand's products in a region.

| Property | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid | yes |  |
| `brand_id` | uuid | yes |  |
| `region_id` | uuid | yes |  |
| `name` | text | yes |  |
| `url` | text |  |  |

## Links

| From | Reads as | To | Via |
| --- | --- | --- | --- |
| Product | made by | Brand | `Product.brand_id` |
| Batch | batch of | Product | `Batch.product_id` |
| Batch | belongs to | Brand | `Batch.brand_id` |
| Tag | in batch | Batch | `Tag.batch_id` |
| Tag | belongs to | Brand | `Tag.brand_id` |
| Tag | encoded by | Staff | `Tag.encoded_by` |
| Scan | check of | Tag | `Scan.tag_id` |
| Scan | shows product | Product | `Scan.product_id` |
| Scan | for brand | Brand | `Scan.brand_id` |
| Alert | raised by | Scan | `Alert.scan_id` |
| Alert | about tag | Tag | `Alert.tag_id` |
| Alert | for brand | Brand | `Alert.brand_id` |
| Region | market of | Brand | `Region.brand_id` (planned) |
| Stockist | sells in | Region | `Stockist.region_id` (planned) |
| Stockist | stocks | Brand | `Stockist.brand_id` (planned) |

## Actions

| Action | On | Who | Where | Effect |
| --- | --- | --- | --- | --- |
| `encode_tag` | Tag | staff | encoder register / register_21x / register_static | Creates or re-activates a tag in a batch with last_ctr -1 |
| `reset_tag` | Tag | staff | encoder mark_reset | status -> reset; the chip is wiped to factory by the app |
| `cancel_tag` | Tag | staff | dashboard | status -> cancelled; future scans show CANCELLED_TAG and raise a cancelled alert |
| `record_scan` | Scan | verify function | verify | Inserts a scan; may raise alerts; GENUINE shopper scans move last_ctr and scan_count |
| `resolve_alert` | Alert | staff | dashboard | status -> resolved |
| `apply_for_pilot` | PilotLead | anyone | landing page form | Inserts a lead with status new |
| `update_lead` | PilotLead | staff | dashboard | status -> contacted / pilot / declined |

## Derived facts

Each is a view `ontology_<name>` that runs with the caller's permissions.

- **tag_journey**: Every scan of each tag in order, with where and what it showed.
- **batch_risk**: Per batch, genuine versus suspicious scans in the last 7 days. Suspicious means copied, forged or cancelled.

## Graph queries

`ontology_edges` lists every link instance as (src_type, src_id, rel, inverse, dst_type, dst_id). `ontology_neighbors(type, id, depth, limit)` walks it both ways, for example `select * from ontology_neighbors('Tag', '<tag id>', 2)`.
