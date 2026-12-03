package tn.fss.vulntrack.model;

/** Importance métier d'un actif : elle pondère le score de risque. */
public enum Criticality {
    LOW(1.0), MEDIUM(1.5), HIGH(2.0);

    private final double weight;

    Criticality(double weight) {
        this.weight = weight;
    }

    public double getWeight() {
        return weight;
    }
}
