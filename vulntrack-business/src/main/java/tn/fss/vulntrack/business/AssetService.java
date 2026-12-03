package tn.fss.vulntrack.business;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import tn.fss.vulntrack.model.Asset;
import tn.fss.vulntrack.model.Criticality;
import tn.fss.vulntrack.model.Finding;

import java.util.List;

/** Gestion des actifs (CRUD) : couche métier appelée par le service REST. */
public class AssetService {

    public List<Asset> list(String criticality, String q) {
        Criticality crit = Validators.parseEnum(Criticality.class, criticality, "criticality");
        return Db.read(em -> {
            StringBuilder jpql = new StringBuilder("select a from Asset a where 1=1");
            if (crit != null) jpql.append(" and a.criticality = :crit");
            if (!Validators.isBlank(q)) {
                jpql.append(" and (lower(a.hostname) like :q or a.ip like :q or lower(a.owner) like :q)");
            }
            jpql.append(" order by a.id");
            TypedQuery<Asset> query = em.createQuery(jpql.toString(), Asset.class);
            if (crit != null) query.setParameter("crit", crit);
            if (!Validators.isBlank(q)) query.setParameter("q", "%" + q.trim().toLowerCase() + "%");
            return query.getResultList();
        });
    }

    public Asset get(long id) {
        return Db.read(em -> find(em, id));
    }

    public Asset create(Asset in) {
        Validators.asset(in);
        return Db.tx(em -> {
            if (ipExists(em, in.getIp())) {
                throw new DataConflictException("Un actif avec l'adresse IP " + in.getIp() + " existe déjà");
            }
            Asset a = new Asset();
            copy(in, a);
            em.persist(a);
            return a;
        });
    }

    public Asset update(long id, Asset in) {
        Validators.asset(in);
        return Db.tx(em -> {
            Asset a = find(em, id);
            if (!a.getIp().equals(in.getIp()) && ipExists(em, in.getIp())) {
                throw new DataConflictException("Un actif avec l'adresse IP " + in.getIp() + " existe déjà");
            }
            copy(in, a);
            return a;
        });
    }

    public void delete(long id) {
        Db.tx(em -> {
            Asset a = find(em, id);
            long active = em.createQuery(
                            "select count(f) from Finding f where f.asset.id = :id and f.status in :active", Long.class)
                    .setParameter("id", id)
                    .setParameter("active", FindingService.ACTIVE)
                    .getSingleResult();
            if (active > 0) {
                throw new DataConflictException("Suppression impossible : l'actif a " + active
                        + " constat(s) ouvert(s) ou en cours");
            }
            // constats déjà traités : on supprime leurs tickets puis les constats
            em.createQuery("delete from Ticket t where t.finding.id in "
                    + "(select f.id from Finding f where f.asset.id = :id)").setParameter("id", id).executeUpdate();
            em.createQuery("delete from Finding f where f.asset.id = :id").setParameter("id", id).executeUpdate();
            em.remove(a);
            return null;
        });
    }

    public List<Finding> findings(long id) {
        return Db.read(em -> {
            find(em, id);
            return em.createQuery("select f from Finding f where f.asset.id = :id order by f.id", Finding.class)
                    .setParameter("id", id).getResultList();
        });
    }

    static Asset find(EntityManager em, long id) {
        Asset a = em.find(Asset.class, id);
        if (a == null) {
            throw new ResourceNotFoundException("Actif introuvable : " + id);
        }
        return a;
    }

    private static boolean ipExists(EntityManager em, String ip) {
        return em.createQuery("select count(a) from Asset a where a.ip = :ip", Long.class)
                .setParameter("ip", ip).getSingleResult() > 0;
    }

    private static void copy(Asset from, Asset to) {
        to.setHostname(from.getHostname().trim());
        to.setIp(from.getIp().trim());
        to.setOs(from.getOs());
        to.setCriticality(from.getCriticality());
        to.setOwner(from.getOwner());
    }
}
