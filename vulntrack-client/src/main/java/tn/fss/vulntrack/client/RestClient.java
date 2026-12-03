package tn.fss.vulntrack.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import tn.fss.vulntrack.model.Asset;
import tn.fss.vulntrack.model.Finding;
import tn.fss.vulntrack.model.FindingStatus;
import tn.fss.vulntrack.model.Ticket;
import tn.fss.vulntrack.model.Vulnerability;
import tn.fss.vulntrack.model.dto.FindingRequest;
import tn.fss.vulntrack.model.dto.StatsSummary;
import tn.fss.vulntrack.model.dto.StatusChange;
import tn.fss.vulntrack.model.dto.TicketRequest;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

/** Client du service REST (HTTP + JSON). Toute erreur HTTP 4xx/5xx devient une {@link ApiException}. */
public class RestClient {

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    private final String base;

    public RestClient(String base) {
        this.base = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    public String getBase() {
        return base;
    }

    private <T> T call(String method, String path, Object body, TypeReference<T> type) throws IOException, InterruptedException {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json");
        HttpRequest.BodyPublisher publisher = HttpRequest.BodyPublishers.noBody();
        if (body != null) {
            b.header("Content-Type", "application/json");
            publisher = HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body));
        }
        HttpResponse<String> r = http.send(b.method(method, publisher).build(), HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() >= 400) {
            throw ApiException.from(r.statusCode(), r.body(), mapper);
        }
        if (type == null || r.statusCode() == 204 || r.body() == null || r.body().isBlank()) {
            return null;
        }
        return mapper.readValue(r.body(), type);
    }

    /** Construit une chaîne de requête (?a=1&b=2) en ignorant les valeurs vides. */
    private static String query(String... keyValues) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            String v = keyValues[i + 1];
            if (v == null || v.isBlank()) continue;
            sb.append(sb.length() == 0 ? '?' : '&').append(keyValues[i]).append('=')
                    .append(URLEncoder.encode(v, StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    // ----- actifs -----
    public List<Asset> assets(String criticality, String q) throws Exception {
        return call("GET", "/assets" + query("criticality", criticality, "q", q), null, new TypeReference<>() {});
    }

    public Asset createAsset(Asset a) throws Exception {
        return call("POST", "/assets", a, new TypeReference<>() {});
    }

    public Asset updateAsset(long id, Asset a) throws Exception {
        return call("PUT", "/assets/" + id, a, new TypeReference<>() {});
    }

    public void deleteAsset(long id) throws Exception {
        call("DELETE", "/assets/" + id, null, null);
    }

    // ----- vulnérabilités -----
    public List<Vulnerability> vulnerabilities(String severity, String q) throws Exception {
        return call("GET", "/vulnerabilities" + query("severity", severity, "q", q), null, new TypeReference<>() {});
    }

    public Vulnerability createVulnerability(Vulnerability v) throws Exception {
        return call("POST", "/vulnerabilities", v, new TypeReference<>() {});
    }

    public Vulnerability updateVulnerability(long id, Vulnerability v) throws Exception {
        return call("PUT", "/vulnerabilities/" + id, v, new TypeReference<>() {});
    }

    public void deleteVulnerability(long id) throws Exception {
        call("DELETE", "/vulnerabilities/" + id, null, null);
    }

    // ----- constats -----
    public List<Finding> findings(String status) throws Exception {
        return call("GET", "/findings" + query("status", status), null, new TypeReference<>() {});
    }

    public Finding createFinding(FindingRequest r) throws Exception {
        return call("POST", "/findings", r, new TypeReference<>() {});
    }

    public Finding changeStatus(long id, FindingStatus status) throws Exception {
        StatusChange change = new StatusChange();
        change.setStatus(status);
        return call("PATCH", "/findings/" + id + "/status", change, new TypeReference<>() {});
    }

    public void deleteFinding(long id) throws Exception {
        call("DELETE", "/findings/" + id, null, null);
    }

    // ----- tickets -----
    public List<Ticket> tickets() throws Exception {
        return call("GET", "/tickets", null, new TypeReference<>() {});
    }

    public Ticket createTicket(TicketRequest r) throws Exception {
        return call("POST", "/tickets", r, new TypeReference<>() {});
    }

    public Ticket updateTicket(long id, TicketRequest r) throws Exception {
        return call("PUT", "/tickets/" + id, r, new TypeReference<>() {});
    }

    public void deleteTicket(long id) throws Exception {
        call("DELETE", "/tickets/" + id, null, null);
    }

    // ----- statistiques -----
    public StatsSummary stats() throws Exception {
        return call("GET", "/stats/summary", null, new TypeReference<>() {});
    }
}
