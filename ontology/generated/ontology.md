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
        bool show_market_notice
        text market_notice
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
        text tz
        text country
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
        uuid brand_id
    }
    BrandCheck {
        uuid id PK
        uuid brand_id
        text nzbn
        text legal_name
        bool company_ok
        text company_note
        bool authority_ok
        text authority_note
        bool trademark_ok
        text trademark_note
        bool domain_ok
        text domain_note
        bool credentials_ok
        text credentials_note
        text decision
        text decision_note
        uuid decided_by
        timestamptz decided_at
        date review_due
        timestamptz created_at
        timestamptz updated_at
    }
    Region {
        uuid id PK
        uuid brand_id
        text name
        text_list countries
        timestamptz created_at
    }
    BatchRegion {
        uuid id PK
        uuid batch_id
        uuid region_id
        timestamptz created_at
    }
    Stockist {
        uuid id PK
        uuid brand_id
        uuid region_id
        text name
        text url
        timestamptz created_at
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
    Brand ||--o{ BrandCheck : "checked by"
    Staff |o--o{ BrandCheck : "decided"
    Brand |o--o{ PilotLead : "came from"
    Batch ||--o{ BatchRegion : "sold in"
    Region ||--o{ BatchRegion : "allowed for"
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
| `show_market_notice` | bool | yes | Tell shoppers when a genuine item is scanned outside its markets |
| `market_notice` | text |  | Custom wording for that note; empty uses the default |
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
| `tz` | text |  | The phone's IANA time zone, e.g. Pacific/Auckland |
| `country` | text |  | ISO 3166 country code worked out from tz, e.g. NZ |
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
| `rule` | text | yes | one of `replay`, `forgery`, `unknown`, `cancelled`, `two_places`, `grey_market` |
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
| `status` | text | yes | one of `new`, `call`, `checking`, `approved`, `live`, `declined` |
| `brand_id` | uuid |  | The brand created for this applicant, once there is one |

### BrandCheck

Due diligence on a brand before any physical tag can be encoded for it. One per brand, reviewed yearly. Table `brand_checks`, key `id`.

| Property | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid | yes |  |
| `brand_id` | uuid | yes |  |
| `nzbn` | text |  | 13-digit NZ Business Number |
| `legal_name` | text |  |  |
| `company_ok` | bool | yes | Company is registered and active |
| `company_note` | text |  |  |
| `authority_ok` | bool | yes | Applicant is a director or has written authority |
| `authority_note` | text |  |  |
| `trademark_ok` | bool | yes | Brand's trademark is theirs, or they hold a licence |
| `trademark_note` | text |  |  |
| `domain_ok` | bool | yes | Contact email is on the brand's own domain |
| `domain_note` | text |  |  |
| `credentials_ok` | bool | yes | Product credentials checked (UMF, MPI, licence) or not applicable |
| `credentials_note` | text |  |  |
| `decision` | text | yes | one of `pending`, `approved`, `declined`, `suspended` |
| `decision_note` | text |  |  |
| `decided_by` | uuid |  |  |
| `decided_at` | timestamptz |  |  |
| `review_due` | date |  |  |
| `created_at` | timestamptz | yes |  |
| `updated_at` | timestamptz | yes |  |

### Region

A market a brand sells into, as a set of countries, such as Oceania = NZ and AU. Table `regions`, key `id`.

| Property | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid | yes |  |
| `brand_id` | uuid | yes |  |
| `name` | text | yes |  |
| `countries` | text[] | yes | ISO 3166 country codes, e.g. {NZ,AU} |
| `created_at` | timestamptz | yes |  |

### BatchRegion

Limits a batch to some of its brand's regions. A batch with none is allowed in all of them. Table `batch_regions`, key `id`.

| Property | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid | yes |  |
| `batch_id` | uuid | yes |  |
| `region_id` | uuid | yes |  |
| `created_at` | timestamptz | yes |  |

### Stockist

An authorised seller of a brand's products in a region. Table `stockists`, key `id`.

| Property | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | uuid | yes |  |
| `brand_id` | uuid | yes |  |
| `region_id` | uuid | yes |  |
| `name` | text | yes |  |
| `url` | text |  |  |
| `created_at` | timestamptz | yes |  |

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
| Region | market of | Brand | `Region.brand_id` |
| BrandCheck | checks | Brand | `BrandCheck.brand_id` |
| BrandCheck | decided by | Staff | `BrandCheck.decided_by` |
| PilotLead | became | Brand | `PilotLead.brand_id` |
| BatchRegion | limits | Batch | `BatchRegion.batch_id` |
| BatchRegion | allows | Region | `BatchRegion.region_id` |
| Stockist | sells in | Region | `Stockist.region_id` |
| Stockist | stocks | Brand | `Stockist.brand_id` |

## Actions

| Action | On | Who | Where | Effect |
| --- | --- | --- | --- | --- |
| `encode_tag` | Tag | staff | encoder register / register_21x / register_static | Creates or re-activates a tag in a batch with last_ctr -1. Refused by the database unless the brand's check is approved and not overdue (virtual demo tags excepted) |
| `check_brand` | BrandCheck | staff | dashboard | Records the five checks with notes; approve needs all five and sets a review date a year out; decline or suspend blocks new tags |
| `reset_tag` | Tag | staff | encoder mark_reset | status -> reset; the chip is wiped to factory by the app |
| `cancel_tag` | Tag | staff | dashboard | status -> cancelled; future scans show CANCELLED_TAG and raise a cancelled alert |
| `record_scan` | Scan | verify function | verify | Inserts a scan; may raise alerts; GENUINE shopper scans move last_ctr and scan_count |
| `resolve_alert` | Alert | staff | dashboard | status -> resolved |
| `set_markets` | Region | staff | dashboard | Adds or edits a region's countries, and which regions each batch is sold in |
| `set_market_notice` | Brand | staff | dashboard | Turns the shopper's out-of-market note on or off and sets its wording |
| `manage_stockists` | Stockist | staff | dashboard | Adds or removes an authorised stockist in a region |
| `apply_for_pilot` | PilotLead | anyone | landing page form | Inserts a lead with status new |
| `update_lead` | PilotLead | staff | dashboard | status -> call / checking / approved / live / declined; link to the brand |

## Derived facts

Each is a view `ontology_<name>` that runs with the caller's permissions.

- **tag_journey**: Every scan of each tag in order, with where and what it showed.
- **batch_risk**: Per batch, genuine versus suspicious scans in the last 7 days. Suspicious means copied, forged or cancelled.
- **grey_market_scans**: Genuine shopper scans from a country outside every market the tag's batch is sold in.

## Graph queries

`ontology_edges` lists every link instance as (src_type, src_id, rel, inverse, dst_type, dst_id). `ontology_neighbors(type, id, depth, limit)` walks it both ways, for example `select * from ontology_neighbors('Tag', '<tag id>', 2)`.
