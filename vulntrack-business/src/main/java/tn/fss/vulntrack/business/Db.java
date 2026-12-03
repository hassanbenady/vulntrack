package tn.fss.vulntrack.business;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.hibernate.exception.ConstraintViolationException;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Accès JPA/Hibernate partagé par les services SOAP et REST.
 * La connexion MySQL se configure par variables d'environnement (ou propriétés système) :
 * VULNTRACK_DB_URL, VULNTRACK_DB_USER, VULNTRACK_DB_PASSWORD.
 */
public final class Db {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/vulntrack?useSSL=false&allowPublicKeyRetrieval=true"
                    + "&serverTimezone=UTC&characterEncoding=UTF-8";

    private static EntityManagerFactory emf;

    private Db() {
    }

    private static String config(String key, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(key);
        }
        return (value == null || value.isBlank()) ? defaultValue : value;
    }

    public static synchronized EntityManagerFactory emf() {
        if (emf == null) {
            Map<String, Object> props = new HashMap<>();
            props.put("jakarta.persistence.jdbc.url", config("VULNTRACK_DB_URL", DEFAULT_URL));
            props.put("jakarta.persistence.jdbc.user", config("VULNTRACK_DB_USER", "vulntrack"));
            props.put("jakarta.persistence.jdbc.password", config("VULNTRACK_DB_PASSWORD", "vulntrack"));
            // le fournisseur JPA (Hibernate) est découvert via le ClassLoader de contexte du thread ;
            // on le force à celui de l'application (threads de serveur HTTP, exec:java, Tomcat...)
            Thread thread = Thread.currentThread();
            ClassLoader previous = thread.getContextClassLoader();
            thread.setContextClassLoader(Db.class.getClassLoader());
            try {
                emf = Persistence.createEntityManagerFactory("vulntrack", props);
            } finally {
                thread.setContextClassLoader(previous);
            }
        }
        return emf;
    }

    public static synchronized void close() {
        if (emf != null) {
            emf.close();
            emf = null;
        }
    }

    /** Exécute un traitement de lecture seule. */
    public static <T> T read(Function<EntityManager, T> work) {
        EntityManager em = emf().createEntityManager();
        try {
            return work.apply(em);
        } finally {
            em.close();
        }
    }

    /** Exécute un traitement dans une transaction (commit, ou rollback en cas d'erreur). */
    public static <T> T tx(Function<EntityManager, T> work) {
        EntityManager em = emf().createEntityManager();
        try {
            em.getTransaction().begin();
            T result = work.apply(em);
            em.getTransaction().commit();
            return result;
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw translate(e);
        } finally {
            em.close();
        }
    }

    /** Transforme une violation de contrainte de la base en erreur métier « conflit ». */
    private static RuntimeException translate(RuntimeException e) {
        if (e instanceof BusinessException) {
            return e;
        }
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof ConstraintViolationException) {
                return new DataConflictException("Contrainte de la base de données violée (doublon ou référence existante)");
            }
        }
        return e;
    }
}
