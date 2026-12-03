package tn.fss.vulntrack.business;

import jakarta.persistence.EntityManager;
import tn.fss.vulntrack.model.Asset;
import tn.fss.vulntrack.model.Finding;
import tn.fss.vulntrack.model.dto.AssetRisk;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Valeur ajoutée métier : score de risque d'un actif.
 * risque(constat) = CVSS x poids de criticité de l'actif (LOW 1.0, MEDIUM 1.5, HIGH 2.0)
 * risque(actif)   = somme des risques de ses constats actifs (OPEN ou IN_PROGRESS)
 */
public class RiskService {

    public AssetRisk byIp(String ip) {
        if (Validators.isBlank(ip) || !Validators.IPV4.matcher(ip.trim()).matches()) {
            throw new InvalidInputException("Adresse IP invalide : " + ip);
        }
        return Db.read(em -> {
            List<Asset> found = em.createQuery("select a from Asset a where a.ip = :ip", Asset.class)
                    .setParameter("ip", ip.trim()).getResultList();
            if (found.isEmpty()) {
                throw new ResourceNotFoundException("Aucun actif avec l'adresse IP " + ip);
            }
            Asset a = found.get(0);
            List<Finding> active = em.createQuery(
                            "select f from Finding f join fetch f.vulnerability where f.asset.id = :id and f.status in :st",
                            Finding.class)
                    .setParameter("id", a.getId()).setParameter("st", FindingService.ACTIVE).getResultList();
            return compute(a, active);
        });
    }

    /** Risque de tous les actifs, du plus risqué au moins risqué. */
    public List<AssetRisk> all() {
        return Db.read(this::allWith);
    }

    List<AssetRisk> allWith(EntityManager em) {
        Map<Long, List<Finding>> byAsset = new HashMap<>();
        for (Finding f : em.createQuery(
                        "select f from Finding f join fetch f.vulnerability join fetch f.asset where f.status in :st",
                        Finding.class)
                .setParameter("st", FindingService.ACTIVE).getResultList()) {
            byAsset.computeIfAbsent(f.getAsset().getId(), k -> new ArrayList<>()).add(f);
        }
        List<AssetRisk> result = new ArrayList<>();
        for (Asset a : em.createQuery("select a from Asset a order by a.id", Asset.class).getResultList()) {
            result.add(compute(a, byAsset.getOrDefault(a.getId(), List.of())));
        }
        result.sort(Comparator.comparingDouble(AssetRisk::getRiskScore).reversed());
        return result;
    }

    static AssetRisk compute(Asset a, List<Finding> active) {
        double score = 0;
        for (Finding f : active) {
            score += f.getVulnerability().getCvss() * a.getCriticality().getWeight();
        }
        score = Math.round(score * 10.0) / 10.0;
        AssetRisk r = new AssetRisk();
        r.setAssetId(a.getId());
        r.setHostname(a.getHostname());
        r.setIp(a.getIp());
        r.setCriticality(a.getCriticality().name());
        r.setActiveFindings(active.size());
        r.setRiskScore(score);
        r.setLevel(level(score));
        return r;
    }

    static String level(double score) {
        if (score >= 60) return "CRITICAL";
        if (score >= 30) return "HIGH";
        if (score >= 10) return "MEDIUM";
        return "LOW";
    }
}
