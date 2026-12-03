package tn.fss.vulntrack.model.dto;

import java.time.LocalDate;

/** Corps JSON pour créer / modifier un ticket. */
public class TicketRequest {
    private Long findingId;
    private String assignee;
    private LocalDate dueDate;
    private String comment;
    private Boolean closed;

    public TicketRequest() {
    }

    public Long getFindingId() { return findingId; }
    public void setFindingId(Long findingId) { this.findingId = findingId; }
    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public Boolean getClosed() { return closed; }
    public void setClosed(Boolean closed) { this.closed = closed; }
}
