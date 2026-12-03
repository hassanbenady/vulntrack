package tn.fss.vulntrack.rest;

import java.util.ArrayList;
import java.util.List;

/** Format JSON uniforme de toutes les erreurs de l'API. */
public class ErrorBody {
    private int status;
    private String error;
    private String message;
    private List<String> details = new ArrayList<>();

    public ErrorBody() {
    }

    public ErrorBody(int status, String error, String message, List<String> details) {
        this.status = status;
        this.error = error;
        this.message = message;
        this.details = details;
    }

    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public List<String> getDetails() { return details; }
    public void setDetails(List<String> details) { this.details = details; }
}
