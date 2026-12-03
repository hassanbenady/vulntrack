package tn.fss.vulntrack.model;

/** Sévérité déduite du score CVSS. */
public enum Severity {
    LOW, MEDIUM, HIGH, CRITICAL;

    /** 0.0-3.9 faible, 4.0-6.9 moyenne, 7.0-8.9 élevée, 9.0-10.0 critique. */
    public static Severity fromCvss(double cvss) {
        if (cvss >= 9.0) return CRITICAL;
        if (cvss >= 7.0) return HIGH;
        if (cvss >= 4.0) return MEDIUM;
        return LOW;
    }
}
