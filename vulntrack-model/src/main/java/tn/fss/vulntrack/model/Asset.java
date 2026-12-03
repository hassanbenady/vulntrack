package tn.fss.vulntrack.model;

import jakarta.persistence.*;

/** Actif informatique (serveur, poste, équipement réseau...). */
@Entity
@Table(name = "asset")
public class Asset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String hostname;

    @Column(nullable = false, unique = true, length = 45)
    private String ip;

    @Column(length = 100)
    private String os;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Criticality criticality = Criticality.MEDIUM;

    @Column(length = 100)
    private String owner;

    public Asset() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getHostname() { return hostname; }
    public void setHostname(String hostname) { this.hostname = hostname; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public String getOs() { return os; }
    public void setOs(String os) { this.os = os; }
    public Criticality getCriticality() { return criticality; }
    public void setCriticality(Criticality criticality) { this.criticality = criticality; }
    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }

    @Override
    public String toString() {
        return hostname + " (" + ip + ")";
    }
}
