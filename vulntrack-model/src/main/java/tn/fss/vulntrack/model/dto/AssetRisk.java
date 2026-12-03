package tn.fss.vulntrack.model.dto;

/** Score de risque d'un actif (utilisé par SOAP et REST). */
public class AssetRisk {
    private Long assetId;
    private String hostname;
    private String ip;
    private String criticality;
    private int activeFindings;
    private double riskScore;
    private String level;

    public AssetRisk() {
    }

    public Long getAssetId() { return assetId; }
    public void setAssetId(Long assetId) { this.assetId = assetId; }
    public String getHostname() { return hostname; }
    public void setHostname(String hostname) { this.hostname = hostname; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public String getCriticality() { return criticality; }
    public void setCriticality(String criticality) { this.criticality = criticality; }
    public int getActiveFindings() { return activeFindings; }
    public void setActiveFindings(int activeFindings) { this.activeFindings = activeFindings; }
    public double getRiskScore() { return riskScore; }
    public void setRiskScore(double riskScore) { this.riskScore = riskScore; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
}
