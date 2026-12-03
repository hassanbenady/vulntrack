package tn.fss.vulntrack.model;

/** Cycle de vie d'un constat. */
public enum FindingStatus {
    OPEN, IN_PROGRESS, FIXED, RISK_ACCEPTED;

    /** Un constat « actif » compte dans le score de risque. */
    public boolean isActive() {
        return this == OPEN || this == IN_PROGRESS;
    }
}
