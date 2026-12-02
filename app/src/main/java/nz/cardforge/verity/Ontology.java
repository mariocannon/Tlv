// GENERATED from ontology/verity.ontology.yaml by ontology/gen.mjs. Do not edit.
package nz.cardforge.verity;

/** Verity ontology: enums and table names shared with the server. */
public final class Ontology {
    private Ontology() { }

    public enum TagStatus {
        ACTIVE("active"),
        CANCELLED("cancelled"),
        RESET("reset");

        public final String value;
        TagStatus(String value) { this.value = value; }

        /** Returns null for an unknown value, so a newer server never crashes an older app. */
        public static TagStatus fromValue(String v) {
            for (TagStatus e : values()) if (e.value.equals(v)) return e;
            return null;
        }
    }

    public enum Chip {
        NTAG424("ntag424"),
        NTAG21X("ntag21x"),
        ULTRALIGHT("ultralight"),
        VIRTUAL("virtual");

        public final String value;
        Chip(String value) { this.value = value; }

        /** Returns null for an unknown value, so a newer server never crashes an older app. */
        public static Chip fromValue(String v) {
            for (Chip e : values()) if (e.value.equals(v)) return e;
            return null;
        }
    }

    public enum Verdict {
        GENUINE("GENUINE"),
        REPLAYED("REPLAYED"),
        FORGED("FORGED"),
        UNKNOWN_TAG("UNKNOWN_TAG"),
        CANCELLED_TAG("CANCELLED_TAG"),
        BROKEN_LINK("BROKEN_LINK");

        public final String value;
        Verdict(String value) { this.value = value; }

        /** Returns null for an unknown value, so a newer server never crashes an older app. */
        public static Verdict fromValue(String v) {
            for (Verdict e : values()) if (e.value.equals(v)) return e;
            return null;
        }
    }

    public enum ScanSource {
        SHOPPER("shopper"),
        QC("qc");

        public final String value;
        ScanSource(String value) { this.value = value; }

        /** Returns null for an unknown value, so a newer server never crashes an older app. */
        public static ScanSource fromValue(String v) {
            for (ScanSource e : values()) if (e.value.equals(v)) return e;
            return null;
        }
    }

    public enum AlertRule {
        REPLAY("replay"),
        FORGERY("forgery"),
        UNKNOWN("unknown"),
        CANCELLED("cancelled"),
        TWO_PLACES("two_places"),
        GREY_MARKET("grey_market");

        public final String value;
        AlertRule(String value) { this.value = value; }

        /** Returns null for an unknown value, so a newer server never crashes an older app. */
        public static AlertRule fromValue(String v) {
            for (AlertRule e : values()) if (e.value.equals(v)) return e;
            return null;
        }
    }

    public enum Severity {
        HIGH("high"),
        MEDIUM("medium"),
        LOW("low");

        public final String value;
        Severity(String value) { this.value = value; }

        /** Returns null for an unknown value, so a newer server never crashes an older app. */
        public static Severity fromValue(String v) {
            for (Severity e : values()) if (e.value.equals(v)) return e;
            return null;
        }
    }

    public enum AlertStatus {
        OPEN("open"),
        RESOLVED("resolved");

        public final String value;
        AlertStatus(String value) { this.value = value; }

        /** Returns null for an unknown value, so a newer server never crashes an older app. */
        public static AlertStatus fromValue(String v) {
            for (AlertStatus e : values()) if (e.value.equals(v)) return e;
            return null;
        }
    }

    public enum LeadStatus {
        NEW("new"),
        CALL("call"),
        CHECKING("checking"),
        APPROVED("approved"),
        LIVE("live"),
        DECLINED("declined");

        public final String value;
        LeadStatus(String value) { this.value = value; }

        /** Returns null for an unknown value, so a newer server never crashes an older app. */
        public static LeadStatus fromValue(String v) {
            for (LeadStatus e : values()) if (e.value.equals(v)) return e;
            return null;
        }
    }

    public enum CheckDecision {
        PENDING("pending"),
        APPROVED("approved"),
        DECLINED("declined"),
        SUSPENDED("suspended");

        public final String value;
        CheckDecision(String value) { this.value = value; }

        /** Returns null for an unknown value, so a newer server never crashes an older app. */
        public static CheckDecision fromValue(String v) {
            for (CheckDecision e : values()) if (e.value.equals(v)) return e;
            return null;
        }
    }

    /** Table names. */
    public static final class Table {
        private Table() { }
        public static final String BRAND = "brands";
        public static final String PRODUCT = "products";
        public static final String BATCH = "batches";
        public static final String TAG = "tags";
        public static final String SCAN = "scans";
        public static final String ALERT = "alerts";
        public static final String STAFF = "staff";
        public static final String PILOTLEAD = "pilot_leads";
        public static final String BRANDCHECK = "brand_checks";
        public static final String REGION = "regions";
        public static final String BATCHREGION = "batch_regions";
        public static final String STOCKIST = "stockists";
    }
}
