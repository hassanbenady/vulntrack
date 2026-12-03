package tn.fss.vulntrack.model.dto;

import tn.fss.vulntrack.model.FindingStatus;

/** Corps JSON de PATCH /findings/{id}/status. */
public class StatusChange {
    private FindingStatus status;

    public StatusChange() {
    }

    public FindingStatus getStatus() { return status; }
    public void setStatus(FindingStatus status) { this.status = status; }
}
