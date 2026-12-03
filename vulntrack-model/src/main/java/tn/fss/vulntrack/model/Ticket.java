package tn.fss.vulntrack.model;

import jakarta.persistence.*;

import java.time.LocalDate;

/** Ticket de correction rattaché à un constat. */
@Entity
@Table(name = "ticket")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "finding_id", nullable = false)
    private Finding finding;

    @Column(nullable = false, length = 100)
    private String assignee;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "note", length = 500)
    private String comment;

    @Column(nullable = false)
    private boolean closed;

    public Ticket() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Finding getFinding() { return finding; }
    public void setFinding(Finding finding) { this.finding = finding; }
    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public boolean isClosed() { return closed; }
    public void setClosed(boolean closed) { this.closed = closed; }
}
