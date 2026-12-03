package tn.fss.vulntrack.rest;

import org.glassfish.jersey.CommonProperties;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;

/**
 * Configuration JAX-RS (Jersey) : ressources, JSON (Jackson) et gestion uniforme des erreurs.
 * Utilisée telle quelle par RestServer (mode autonome : http://localhost:8080/api/...).
 * Sous Tomcat 10 (war), c'est WebApplication qui ajoute le préfixe /api.
 */
public class VulnTrackApplication extends ResourceConfig {

    public VulnTrackApplication() {
        property(CommonProperties.FEATURE_AUTO_DISCOVERY_DISABLE, true);
        register(JacksonFeature.withoutExceptionMappers());
        register(ObjectMapperProvider.class);

        register(AssetResource.class);
        register(VulnerabilityResource.class);
        register(FindingResource.class);
        register(TicketResource.class);
        register(StatsResource.class);

        register(ErrorMappers.Business.class);
        register(ErrorMappers.Json.class);
        register(ErrorMappers.Fallback.class);
    }
}
