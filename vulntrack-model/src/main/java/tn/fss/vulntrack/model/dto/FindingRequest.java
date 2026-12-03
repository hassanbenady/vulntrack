package tn.fss.vulntrack.model.dto;

import tn.fss.vulntrack.model.FindingStatus;

/** Corps JSON pour créer / modifier un constat (références par identifiant). */
public class FindingRequest {
    private Long assetId;
    private Long vulnerabilityId;
    private FindingStatus status;
    private Integer port;

    public FindingRequest() {
    }

    public Long getAssetId() { return assetId; }
    public void setAssetId(Long assetId) { this.assetId = assetId; }
    public Long getVulnerabilityId() { return vulnerabilityId; }
    public void setVulnerabilityId(Long vulnerabilityId) { this.vulnerabilityId = vulnerabilityId; }
    public FindingStatus getStatus() { return status; }
    public void setStatus(FindingStatus status) { this.status = status; }
    public Integer getPort() { return port; }
    public void setPort(Integer port) { this.port = port; }
}
