package tn.fss.vulntrack.business;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import tn.fss.vulntrack.model.Finding;
import tn.fss.vulntrack.model.Ticket;
import tn.fss.vulntrack.model.dto.TicketRequest;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Gestion des tickets de correction (CRUD). */
public class TicketService {

    public List<Ticket> list(Long findingId, Boolean closed) {
        return Db.read(em -> {
            StringBuilder jpql = new StringBuilder("select t from Ticket t where 1=1");
            if (findingId != null) jpql.append(" and t.finding.id = :fid");
            if (closed != null) jpql.append(" and t.closed = :closed");
            jpql.append(" order by t.dueDate, t.id");
            TypedQuery<Ticket> query = em.createQuery(jpql.toString(), Ticket.class);
            if (findingId != null) query.setParameter("fid", findingId);
            if (closed != null) query.setParameter("closed", closed);
            return query.getResultList();
        });
    }

    public Ticket get(long id) {
        return Db.read(em -> find(em, id));
    }

    public Ticket create(TicketRequest in) {
        List<String> errors = validate(in, true);
        Validators.throwIfAny(errors);
        return Db.tx(em -> {
            Finding f = em.find(Finding.class, in.getFindingId());
            if (f == null) throw new InvalidInputException("findingId inconnu : " + in.getFindingId());
            Ticket t = new Ticket();
            t.setFinding(f);
            fill(t, in);
            em.persist(t);
            return t;
        });
    }

    public Ticket update(long id, TicketRequest in) {
        Validators.throwIfAny(validate(in, false));
        return Db.tx(em -> {
            Ticket t = find(em, id);
            fill(t, in);
            return t;
        });
    }

    public void delete(long id) {
        Db.tx(em -> {
            em.remove(find(em, id));
            return null;
        });
    }

    static Ticket find(EntityManager em, long id) {
        Ticket t = em.find(Ticket.class, id);
        if (t == null) {
            throw new ResourceNotFoundException("Ticket introuvable : " + id);
        }
        return t;
    }

    private static List<String> validate(TicketRequest in, boolean creating) {
        List<String> errors = new ArrayList<>();
        if (in == null) throw new InvalidInputException("Corps de requête manquant");
        if (creating && in.getFindingId() == null) errors.add("findingId est obligatoire");
        if (Validators.isBlank(in.getAssignee())) errors.add("assignee est obligatoire");
        else if (in.getAssignee().length() > 100) errors.add("assignee : 100 caractères maximum");
        if (in.getDueDate() == null) errors.add("dueDate est obligatoire (format AAAA-MM-JJ)");
        else if (creating && in.getDueDate().isBefore(LocalDate.now())) errors.add("dueDate ne peut pas être dans le passé");
        if (in.getComment() != null && in.getComment().length() > 500) errors.add("comment : 500 caractères maximum");
        return errors;
    }

    private static void fill(Ticket t, TicketRequest in) {
        t.setAssignee(in.getAssignee().trim());
        t.setDueDate(in.getDueDate());
        t.setComment(in.getComment());
        t.setClosed(Boolean.TRUE.equals(in.getClosed()));
    }
}
