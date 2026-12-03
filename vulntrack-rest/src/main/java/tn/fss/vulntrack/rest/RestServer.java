package tn.fss.vulntrack.rest;

import com.sun.net.httpserver.HttpServer;
import org.glassfish.jersey.jdkhttp.JdkHttpServerFactory;
import tn.fss.vulntrack.business.Db;

import java.net.URI;

/**
 * Lancement autonome du service REST (sans Tomcat), pratique pour le développement.
 * Adresse par défaut : http://0.0.0.0:8080/api/   (variable VULNTRACK_REST_URL)
 */
public class RestServer {

    public static void main(String[] args) {
        String url = System.getenv().getOrDefault("VULNTRACK_REST_URL", "http://0.0.0.0:8080/api/");
        HttpServer server = JdkHttpServerFactory.createHttpServer(URI.create(url), new VulnTrackApplication());
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.stop(0);
            Db.close();
        }));
        System.out.println("Service REST démarré : " + url.replace("0.0.0.0", "localhost"));
        System.out.println("Exemple : GET " + url.replace("0.0.0.0", "localhost") + "assets");
    }
}
