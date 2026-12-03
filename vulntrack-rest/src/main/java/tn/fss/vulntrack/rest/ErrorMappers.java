package tn.fss.vulntrack.rest;

import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import tn.fss.vulntrack.business.BusinessException;
import tn.fss.vulntrack.business.DataConflictException;
import tn.fss.vulntrack.business.InvalidInputException;
import tn.fss.vulntrack.business.ResourceNotFoundException;

import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Traduction des erreurs en codes de statut HTTP + corps JSON uniforme. */
public final class ErrorMappers {

    private ErrorMappers() {
    }

    static Response build(int status, String error, String message, List<String> details) {
        return Response.status(status).type(MediaType.APPLICATION_JSON)
                .entity(new ErrorBody(status, error, message, details)).build();
    }

    /** 400 / 404 / 409 selon le type d'erreur métier. */
    @Provider
    public static class Business implements ExceptionMapper<BusinessException> {
        @Override
        public Response toResponse(BusinessException e) {
            if (e instanceof ResourceNotFoundException) {
                return build(404, "Not Found", e.getMessage(), List.of());
            }
            if (e instanceof DataConflictException) {
                return build(409, "Conflict", e.getMessage(), List.of());
            }
            if (e instanceof InvalidInputException in) {
                return build(400, "Bad Request", e.getMessage(), in.getViolations());
            }
            return build(400, "Bad Request", e.getMessage(), List.of());
        }
    }

    /** 400 : JSON mal formé, énumération inconnue, mauvais type... */
    @Provider
    public static class Json implements ExceptionMapper<JsonProcessingException> {
        @Override
        public Response toResponse(JsonProcessingException e) {
            return build(400, "Bad Request", "Corps JSON invalide : " + e.getOriginalMessage(), List.of());
        }
    }

    /** Erreurs HTTP du framework (404 route inconnue, 405, 415...) et erreurs inattendues (500). */
    @Provider
    public static class Fallback implements ExceptionMapper<Throwable> {
        private static final Logger LOG = Logger.getLogger(Fallback.class.getName());

        @Override
        public Response toResponse(Throwable e) {
            if (e instanceof WebApplicationException w) {
                int status = w.getResponse().getStatus();
                return build(status, Response.Status.fromStatusCode(status) == null
                        ? "Error" : Response.Status.fromStatusCode(status).getReasonPhrase(), String.valueOf(w.getMessage()), List.of());
            }
            LOG.log(Level.SEVERE, "Erreur interne", e);
            return build(500, "Internal Server Error", "Erreur interne du serveur", List.of());
        }
    }
}
