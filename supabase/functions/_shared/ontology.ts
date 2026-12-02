// GENERATED from ontology/verity.ontology.yaml by ontology/gen.mjs. Do not edit.

export const TagStatus = ["active","cancelled","reset"] as const;
export type TagStatus = (typeof TagStatus)[number];

export const Chip = ["ntag424","ntag21x","ultralight","virtual"] as const;
export type Chip = (typeof Chip)[number];

export const Verdict = ["GENUINE","REPLAYED","FORGED","UNKNOWN_TAG","CANCELLED_TAG","BROKEN_LINK"] as const;
export type Verdict = (typeof Verdict)[number];

export const ScanSource = ["shopper","qc"] as const;
export type ScanSource = (typeof ScanSource)[number];

export const AlertRule = ["replay","forgery","unknown","cancelled","two_places","grey_market"] as const;
export type AlertRule = (typeof AlertRule)[number];

export const Severity = ["high","medium","low"] as const;
export type Severity = (typeof Severity)[number];

export const AlertStatus = ["open","resolved"] as const;
export type AlertStatus = (typeof AlertStatus)[number];

export const LeadStatus = ["new","call","checking","approved","live","declined"] as const;
export type LeadStatus = (typeof LeadStatus)[number];

export const CheckDecision = ["pending","approved","declined","suspended"] as const;
export type CheckDecision = (typeof CheckDecision)[number];

/** A company whose products carry Verity tags. Owns its master keys. */
export interface Brand {
  id: string;
  /** Short name in tap URLs, ^[a-z0-9-]{2,32}$ */
  slug: string;
  name: string;
  /** Brand colour, #RRGGBB */
  accent: string;
  story: string | null;
  link_label: string | null;
  link_url: string | null;
  /** Vault secret holding the brand's {meta, mac, cfg} keys. Never exposed. */
  key_secret_id: string | null;
  /** Tell shoppers when a genuine item is scanned outside its markets */
  show_market_notice: boolean;
  /** Custom wording for that note; empty uses the default */
  market_notice: string | null;
  created_at: string;
}

/** Something a brand sells, such as a 500 g jar of UMF 15+ honey. */
export interface Product {
  id: string;
  brand_id: string;
  name: string;
  details: string | null;
  created_at: string;
}

/** A production run of one product that gets a set of tags. */
export interface Batch {
  id: string;
  brand_id: string;
  product_id: string;
  code: string;
  tag_type: string;
  planned_qty: number;
  created_at: string;
}

/** One physical (or virtual) NFC tag on one item. Its counter only ever goes up. */
export interface Tag {
  id: string;
  brand_id: string;
  batch_id: string;
  /** 7-byte chip UID, 14 uppercase hex */
  uid: string;
  status: TagStatus;
  chip: Chip;
  /** Highest accepted tap counter, -1 before the first tap */
  last_ctr: number;
  scan_count: number;
  first_scan_at: string | null;
  last_scan_at: string | null;
  encoded_at: string;
  encoded_by: string | null;
  is_virtual: boolean;
  virtual_ctr: number;
  virtual_last_url: string | null;
  /** Static link code for Ultralight test tags */
  short_code: string | null;
}

/** One check of a tag, by a shopper or by staff (qc). Written only by the verify function. */
export interface Scan {
  id: number;
  brand_id: string;
  tag_id: string | null;
  product_id: string | null;
  uid: string | null;
  ctr: number | null;
  verdict: Verdict;
  source: ScanSource;
  /** City from the phone's time zone, e.g. Auckland */
  place: string | null;
  /** The phone's IANA time zone, e.g. Pacific/Auckland */
  tz: string | null;
  /** ISO 3166 country code worked out from tz, e.g. NZ */
  country: string | null;
  user_agent: string | null;
  created_at: string;
}

/** Something a brand should look at, raised by a scan. */
export interface Alert {
  id: string;
  brand_id: string;
  tag_id: string | null;
  scan_id: number | null;
  rule: AlertRule;
  severity: Severity;
  message: string;
  status: AlertStatus;
  created_at: string;
}

/** A Verity team member who can use the dashboard and the encoder app. */
export interface Staff {
  user_id: string;
  created_at: string;
}

/** A brand that applied for the pilot from the landing page. */
export interface PilotLead {
  id: number;
  created_at: string;
  name: string;
  email: string;
  company: string;
  product: string | null;
  volume: string | null;
  message: string | null;
  status: LeadStatus;
  /** The brand created for this applicant, once there is one */
  brand_id: string | null;
}

/** Due diligence on a brand before any physical tag can be encoded for it. One per brand, reviewed yearly. */
export interface BrandCheck {
  id: string;
  brand_id: string;
  /** 13-digit NZ Business Number */
  nzbn: string | null;
  legal_name: string | null;
  /** Company is registered and active */
  company_ok: boolean;
  company_note: string | null;
  /** Applicant is a director or has written authority */
  authority_ok: boolean;
  authority_note: string | null;
  /** Brand's trademark is theirs, or they hold a licence */
  trademark_ok: boolean;
  trademark_note: string | null;
  /** Contact email is on the brand's own domain */
  domain_ok: boolean;
  domain_note: string | null;
  /** Product credentials checked (UMF, MPI, licence) or not applicable */
  credentials_ok: boolean;
  credentials_note: string | null;
  decision: CheckDecision;
  decision_note: string | null;
  decided_by: string | null;
  decided_at: string | null;
  review_due: string | null;
  created_at: string;
  updated_at: string;
}

/** A market a brand sells into, as a set of countries, such as Oceania = NZ and AU. */
export interface Region {
  id: string;
  brand_id: string;
  name: string;
  /** ISO 3166 country codes, e.g. {NZ,AU} */
  countries: string[];
  created_at: string;
}

/** Limits a batch to some of its brand's regions. A batch with none is allowed in all of them. */
export interface BatchRegion {
  id: string;
  batch_id: string;
  region_id: string;
  created_at: string;
}

/** An authorised seller of a brand's products in a region. */
export interface Stockist {
  id: string;
  brand_id: string;
  region_id: string;
  name: string;
  url: string | null;
  created_at: string;
}

export const TABLES = {
  "Brand": "brands",
  "Product": "products",
  "Batch": "batches",
  "Tag": "tags",
  "Scan": "scans",
  "Alert": "alerts",
  "Staff": "staff",
  "PilotLead": "pilot_leads",
  "BrandCheck": "brand_checks",
  "Region": "regions",
  "BatchRegion": "batch_regions",
  "Stockist": "stockists"
} as const;

export const LINKS = [
  {
    "from": "Product",
    "prop": "brand_id",
    "to": "Brand",
    "verb": "made by",
    "inverse": "makes",
    "planned": false
  },
  {
    "from": "Batch",
    "prop": "product_id",
    "to": "Product",
    "verb": "batch of",
    "inverse": "has batches",
    "planned": false
  },
  {
    "from": "Batch",
    "prop": "brand_id",
    "to": "Brand",
    "verb": "belongs to",
    "inverse": "has batches",
    "planned": false
  },
  {
    "from": "Tag",
    "prop": "batch_id",
    "to": "Batch",
    "verb": "in batch",
    "inverse": "contains",
    "planned": false
  },
  {
    "from": "Tag",
    "prop": "brand_id",
    "to": "Brand",
    "verb": "belongs to",
    "inverse": "has tags",
    "planned": false
  },
  {
    "from": "Tag",
    "prop": "encoded_by",
    "to": "Staff",
    "verb": "encoded by",
    "inverse": "encoded",
    "planned": false
  },
  {
    "from": "Scan",
    "prop": "tag_id",
    "to": "Tag",
    "verb": "check of",
    "inverse": "scanned as",
    "planned": false
  },
  {
    "from": "Scan",
    "prop": "product_id",
    "to": "Product",
    "verb": "shows product",
    "inverse": "shown in",
    "planned": false
  },
  {
    "from": "Scan",
    "prop": "brand_id",
    "to": "Brand",
    "verb": "for brand",
    "inverse": "has scans",
    "planned": false
  },
  {
    "from": "Alert",
    "prop": "scan_id",
    "to": "Scan",
    "verb": "raised by",
    "inverse": "raised",
    "planned": false
  },
  {
    "from": "Alert",
    "prop": "tag_id",
    "to": "Tag",
    "verb": "about tag",
    "inverse": "has alerts",
    "planned": false
  },
  {
    "from": "Alert",
    "prop": "brand_id",
    "to": "Brand",
    "verb": "for brand",
    "inverse": "has alerts",
    "planned": false
  },
  {
    "from": "Region",
    "prop": "brand_id",
    "to": "Brand",
    "verb": "market of",
    "inverse": "sells into",
    "planned": false
  },
  {
    "from": "BrandCheck",
    "prop": "brand_id",
    "to": "Brand",
    "verb": "checks",
    "inverse": "checked by",
    "planned": false
  },
  {
    "from": "BrandCheck",
    "prop": "decided_by",
    "to": "Staff",
    "verb": "decided by",
    "inverse": "decided",
    "planned": false
  },
  {
    "from": "PilotLead",
    "prop": "brand_id",
    "to": "Brand",
    "verb": "became",
    "inverse": "came from",
    "planned": false
  },
  {
    "from": "BatchRegion",
    "prop": "batch_id",
    "to": "Batch",
    "verb": "limits",
    "inverse": "sold in",
    "planned": false
  },
  {
    "from": "BatchRegion",
    "prop": "region_id",
    "to": "Region",
    "verb": "allows",
    "inverse": "allowed for",
    "planned": false
  },
  {
    "from": "Stockist",
    "prop": "region_id",
    "to": "Region",
    "verb": "sells in",
    "inverse": "has stockists",
    "planned": false
  },
  {
    "from": "Stockist",
    "prop": "brand_id",
    "to": "Brand",
    "verb": "stocks",
    "inverse": "has stockists",
    "planned": false
  }
] as const;

export const ACTIONS = [
  {
    "name": "encode_tag",
    "on": "Tag",
    "by": "staff",
    "via": "encoder register / register_21x / register_static",
    "effect": "Creates or re-activates a tag in a batch with last_ctr -1. Refused by the database unless the brand's check is approved and not overdue (virtual demo tags excepted)"
  },
  {
    "name": "check_brand",
    "on": "BrandCheck",
    "by": "staff",
    "via": "dashboard",
    "effect": "Records the five checks with notes; approve needs all five and sets a review date a year out; decline or suspend blocks new tags"
  },
  {
    "name": "reset_tag",
    "on": "Tag",
    "by": "staff",
    "via": "encoder mark_reset",
    "effect": "status -> reset; the chip is wiped to factory by the app"
  },
  {
    "name": "cancel_tag",
    "on": "Tag",
    "by": "staff",
    "via": "dashboard",
    "effect": "status -> cancelled; future scans show CANCELLED_TAG and raise a cancelled alert"
  },
  {
    "name": "record_scan",
    "on": "Scan",
    "by": "verify function",
    "via": "verify",
    "effect": "Inserts a scan; may raise alerts; GENUINE shopper scans move last_ctr and scan_count"
  },
  {
    "name": "resolve_alert",
    "on": "Alert",
    "by": "staff",
    "via": "dashboard",
    "effect": "status -> resolved"
  },
  {
    "name": "set_markets",
    "on": "Region",
    "by": "staff",
    "via": "dashboard",
    "effect": "Adds or edits a region's countries, and which regions each batch is sold in"
  },
  {
    "name": "set_market_notice",
    "on": "Brand",
    "by": "staff",
    "via": "dashboard",
    "effect": "Turns the shopper's out-of-market note on or off and sets its wording"
  },
  {
    "name": "manage_stockists",
    "on": "Stockist",
    "by": "staff",
    "via": "dashboard",
    "effect": "Adds or removes an authorised stockist in a region"
  },
  {
    "name": "apply_for_pilot",
    "on": "PilotLead",
    "by": "anyone",
    "via": "landing page form",
    "effect": "Inserts a lead with status new"
  },
  {
    "name": "update_lead",
    "on": "PilotLead",
    "by": "staff",
    "via": "dashboard",
    "effect": "status -> call / checking / approved / live / declined; link to the brand"
  }
] as const;
