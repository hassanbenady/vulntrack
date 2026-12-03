package tn.fss.vulntrack.model.dto;

/** Résultat de l'import d'un rapport de scan (opération SOAP importScanReport). */
public class ImportSummary {
    private int hosts;
    private int newAssets;
    private int newVulnerabilities;
    private int newFindings;
    private int duplicates;

    public ImportSummary() {
    }

    public int getHosts() { return hosts; }
    public void setHosts(int hosts) { this.hosts = hosts; }
    public int getNewAssets() { return newAssets; }
    public void setNewAssets(int newAssets) { this.newAssets = newAssets; }
    public int getNewVulnerabilities() { return newVulnerabilities; }
    public void setNewVulnerabilities(int newVulnerabilities) { this.newVulnerabilities = newVulnerabilities; }
    public int getNewFindings() { return newFindings; }
    public void setNewFindings(int newFindings) { this.newFindings = newFindings; }
    public int getDuplicates() { return duplicates; }
    public void setDuplicates(int duplicates) { this.duplicates = duplicates; }
}
