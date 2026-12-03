package tn.fss.vulntrack.soap;

import java.util.ArrayList;
import java.util.List;

/** Contenu structuré du SOAP Fault (apparaît dans le WSDL comme type de la faute). */
public class FaultInfo {
    private String code;
    private String message;
    private List<String> details = new ArrayList<>();

    public FaultInfo() {
    }

    public FaultInfo(String code, String message, List<String> details) {
        this.code = code;
        this.message = message;
        this.details = details;
    }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public List<String> getDetails() { return details; }
    public void setDetails(List<String> details) { this.details = details; }
}
