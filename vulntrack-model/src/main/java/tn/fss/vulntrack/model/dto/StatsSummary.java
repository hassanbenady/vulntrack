package tn.fss.vulntrack.model.dto;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Données du tableau de bord. */
public class StatsSummary {
    private long assets;
    private long vulnerabilities;
    private long findings;
    private long openFindings;
    private Map<String, Long> bySeverity = new LinkedHashMap<>();
    private Map<String, Long> byStatus = new LinkedHashMap<>();
    private List<AssetRisk> topAssets = new ArrayList<>();

    public StatsSummary() {
    }

    public long getAssets() { return assets; }
    public void setAssets(long assets) { this.assets = assets; }
    public long getVulnerabilities() { return vulnerabilities; }
    public void setVulnerabilities(long vulnerabilities) { this.vulnerabilities = vulnerabilities; }
    public long getFindings() { return findings; }
    public void setFindings(long findings) { this.findings = findings; }
    public long getOpenFindings() { return openFindings; }
    public void setOpenFindings(long openFindings) { this.openFindings = openFindings; }
    public Map<String, Long> getBySeverity() { return bySeverity; }
    public void setBySeverity(Map<String, Long> bySeverity) { this.bySeverity = bySeverity; }
    public Map<String, Long> getByStatus() { return byStatus; }
    public void setByStatus(Map<String, Long> byStatus) { this.byStatus = byStatus; }
    public List<AssetRisk> getTopAssets() { return topAssets; }
    public void setTopAssets(List<AssetRisk> topAssets) { this.topAssets = topAssets; }
}
