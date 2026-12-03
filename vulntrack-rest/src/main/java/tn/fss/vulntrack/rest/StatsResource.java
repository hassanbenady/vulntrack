package tn.fss.vulntrack.rest;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import tn.fss.vulntrack.business.RiskService;
import tn.fss.vulntrack.business.StatsService;
import tn.fss.vulntrack.model.dto.AssetRisk;
import tn.fss.vulntrack.model.dto.StatsSummary;

import java.util.List;

/** Statistiques du tableau de bord (lecture seule). */
@Path("/stats")
@Produces(MediaType.APPLICATION_JSON)
public class StatsResource {

    private final StatsService stats = new StatsService();
    private final RiskService risk = new RiskService();

    @GET
    @Path("summary")
    public StatsSummary summary() {
        return stats.summary();
    }

    @GET
    @Path("risks")
    public List<AssetRisk> risks() {
        return risk.all();
    }
}
