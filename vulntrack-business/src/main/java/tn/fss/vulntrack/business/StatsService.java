package tn.fss.vulntrack.business;

import jakarta.persistence.EntityManager;
import tn.fss.vulntrack.model.FindingStatus;
import tn.fss.vulntrack.model.Severity;
import tn.fss.vulntrack.model.dto.StatsSummary;

import java.util.List;
import java.util.Map;

/** Chiffres du tableau de bord. */
public class StatsService {

    private final RiskService risk = new RiskService();

    public StatsSummary summary() {
        return Db.read(em -> {
            StatsSummary s = new StatsSummary();
            s.setAssets(count(em, "select count(a) from Asset a"));
            s.setVulnerabilities(count(em, "select count(v) from Vulnerability v"));
            s.setFindings(count(em, "select count(f) from Finding f"));
            s.setOpenFindings(em.createQuery("select count(f) from Finding f where f.status in :st", Long.class)
                    .setParameter("st", FindingService.ACTIVE).getSingleResult());

            // toutes les clés sont présentes (même à 0) pour des graphiques stables
            Map<String, Long> bySeverity = s.getBySeverity();
            for (Severity sev : Severity.values()) bySeverity.put(sev.name(), 0L);
            for (Object[] row : em.createQuery(
                    "select v.severity, count(f) from Finding f join f.vulnerability v group by v.severity",
                    Object[].class).getResultList()) {
                bySeverity.put(((Severity) row[0]).name(), (Long) row[1]);
            }

            Map<String, Long> byStatus = s.getByStatus();
            for (FindingStatus st : FindingStatus.values()) byStatus.put(st.name(), 0L);
            for (Object[] row : em.createQuery(
                    "select f.status, count(f) from Finding f group by f.status", Object[].class).getResultList()) {
                byStatus.put(((FindingStatus) row[0]).name(), (Long) row[1]);
            }

            List<tn.fss.vulntrack.model.dto.AssetRisk> all = risk.allWith(em);
            s.setTopAssets(all.subList(0, Math.min(5, all.size())));
            return s;
        });
    }

    private static long count(EntityManager em, String jpql) {
        return em.createQuery(jpql, Long.class).getSingleResult();
    }
}
