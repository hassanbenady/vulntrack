package tn.fss.vulntrack.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

/** Erreur renvoyée par le service REST (statut HTTP 4xx/5xx + corps JSON d'erreur). */
public class ApiException extends RuntimeException {
    private final int status;
    private final List<String> details;

    public ApiException(int status, String message, List<String> details) {
        super(message);
        this.status = status;
        this.details = details;
    }

    public int getStatus() {
        return status;
    }

    public List<String> getDetails() {
        return details;
    }

    static ApiException from(int status, String body, ObjectMapper mapper) {
        String message = "HTTP " + status;
        List<String> details = new ArrayList<>();
        try {
            JsonNode json = mapper.readTree(body);
            if (json.hasNonNull("message")) {
                message = json.get("message").asText();
            }
            if (json.has("details")) {
                json.get("details").forEach(d -> details.add(d.asText()));
            }
        } catch (Exception ignored) {
            if (body != null && !body.isBlank()) {
                message = body;
            }
        }
        return new ApiException(status, message, details);
    }
}
