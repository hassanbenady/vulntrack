package tn.fss.vulntrack.rest;

import jakarta.ws.rs.ApplicationPath;

/**
 * Point d'entrée pour Tomcat 10 : l'annotation @ApplicationPath remplace le web.xml.
 * URL : http://localhost:8080/vulntrack-rest/api/assets
 */
@ApplicationPath("/api")
public class WebApplication extends VulnTrackApplication {
}
