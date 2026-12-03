package tn.fss.vulntrack.model;

import jakarta.persistence.*;

import java.time.LocalDate;

/** Constat : une vulnérabilité détectée sur un actif. Le couple (actif, vulnérabilité) est unique. */
@Entity
@Table(name = "finding", uniqueConstraints = @UniqueConstraint(columnNames = {"asset_id", "vulnerability_id"}))
public class Finding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "vulnerability_id", nullable = false)
    private Vulnerability vulnerability;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FindingStatus status = FindingStatus.OPEN;

    private Integer port;

    @Column(name = "detected_at", nullable = false)
    private LocalDate detectedAt;

    @Column(name = "fixed_at")
    private LocalDate fixedAt;

    public Finding() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Asset getAsset() { return asset; }
    public void setAsset(Asset asset) { this.asset = asset; }
    public Vulnerability getVulnerability() { return vulnerability; }
    public void setVulnerability(Vulnerability vulnerability) { this.vulnerability = vulnerability; }
    public FindingStatus getStatus() { return status; }
    public void setStatus(FindingStatus status) { this.status = status; }
    public Integer getPort() { return port; }
    public void setPort(Integer port) { this.port = port; }
    public LocalDate getDetectedAt() { return detectedAt; }
    public void setDetectedAt(LocalDate detectedAt) { this.detectedAt = detectedAt; }
    public LocalDate getFixedAt() { return fixedAt; }
    public void setFixedAt(LocalDate fixedAt) { this.fixedAt = fixedAt; }
}
