package tn.fss.vulntrack.business;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import tn.fss.vulntrack.model.Asset;
import tn.fss.vulntrack.model.Finding;
import tn.fss.vulntrack.model.FindingStatus;
import tn.fss.vulntrack.model.Vulnerability;
import tn.fss.vulntrack.model.dto.FindingRequest;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Gestion des constats (CRUD + changement de statut). */
public class FindingService {

    static final List<FindingStatus> ACTIVE = List.of(FindingStatus.OPEN, FindingStatus.IN_PROGRESS);

    public List<Finding> list(Long assetId, String status) {
        FindingStatus st = Validators.parseEnum(FindingStatus.class, status, "status");
        return Db.read(em -> {
            StringBuilder jpql = new StringBuilder("select f from Finding f where 1=1");
            if (assetId != null) jpql.append(" and f.asset.id = :assetId");
            if (st != null) jpql.append(" and f.status = :st");
            jpql.append(" order by f.id");
            TypedQuery<Finding> query = em.createQuery(jpql.toString(), Finding.class);
            if (assetId != null) query.setParameter("assetId", assetId);
            if (st != null) query.setParameter("st", st);
            return query.getResultList();
        });
    }

    public Finding get(long id) {
        return Db.read(em -> find(em, id));
    }

    public Finding create(FindingRequest in) {
        List<String> errors = new ArrayList<>();
        if (in == null) throw new InvalidInputException("Corps de requête manquant");
        if (in.getAssetId() == null) errors.add("assetId est obligatoire");
        if (in.getVulnerabilityId() == null) errors.add("vulnerabilityId est obligatoire");
        Validators.port(in.getPort(), errors);
        Validators.throwIfAny(errors);

        return Db.tx(em -> {
            Asset asset = em.find(Asset.class, in.getAssetId());
            if (asset == null) throw new InvalidInputException("assetId inconnu : " + in.getAssetId());
            Vulnerability vuln = em.find(Vulnerability.class, in.getVulnerabilityId());
            if (vuln == null) throw new InvalidInputException("vulnerabilityId inconnu : " + in.getVulnerabilityId());
            long existing = em.createQuery(
                            "select count(f) from Finding f where f.asset.id = :a and f.vulnerability.id = :v", Long.class)
                    .setParameter("a", asset.getId()).setParameter("v", vuln.getId()).getSingleResult();
            if (existing > 0) {
                throw new DataConflictException("Cette vulnérabilité est déjà enregistrée pour cet actif");
            }
            Finding f = new Finding();
            f.setAsset(asset);
            f.setVulnerability(vuln);
            f.setPort(in.getPort());
            f.setDetectedAt(LocalDate.now());
            applyStatus(f, in.getStatus() == null ? FindingStatus.OPEN : in.getStatus());
            em.persist(f);
            return f;
        });
    }

    /** PUT : seuls le statut et le port sont modifiables (l'actif et la vulnérabilité sont figés). */
    public Finding update(long id, FindingRequest in) {
        List<String> errors = new ArrayList<>();
        if (in == null) throw new InvalidInputException("Corps de requête manquant");
        if (in.getStatus() == null) errors.add("status est obligatoire");
        Validators.port(in.getPort(), errors);
        Validators.throwIfAny(errors);
        return Db.tx(em -> {
            Finding f = find(em, id);
            f.setPort(in.getPort());
            applyStatus(f, in.getStatus());
            return f;
        });
    }

    public Finding changeStatus(long id, FindingStatus status) {
        if (status == null) {
            throw new InvalidInputException("status est obligatoire (OPEN, IN_PROGRESS, FIXED ou RISK_ACCEPTED)");
        }
        return Db.tx(em -> {
            Finding f = find(em, id);
            applyStatus(f, status);
            return f;
        });
    }

    public void delete(long id) {
        Db.tx(em -> {
            Finding f = find(em, id);
            em.createQuery("delete from Ticket t where t.finding.id = :id").setParameter("id", id).executeUpdate();
            em.remove(f);
            return null;
        });
    }

    static Finding find(EntityManager em, long id) {
        Finding f = em.find(Finding.class, id);
        if (f == null) {
            throw new ResourceNotFoundException("Constat introuvable : " + id);
        }
        return f;
    }

    private static void applyStatus(Finding f, FindingStatus status) {
        f.setStatus(status);
        f.setFixedAt(status == FindingStatus.FIXED ? LocalDate.now() : null);
    }
}
