package com.vessels.registry.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "vessel_photos")
public class VesselPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vessel_id", nullable = false)
    private Vessel vessel;

    @Column(name = "file_path", nullable = false, length = 500)
    private String filePath;

    @Column(name = "original_name", length = 255)
    private String originalName;

    @Column(name = "content_type", length = 100)
    private String contentType;

    @CreationTimestamp
    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private OffsetDateTime uploadedAt;

    @Column(name = "predicted_type_code", length = 30)
    private String predictedTypeCode;

    @Column(name = "predicted_confidence", precision = 5, scale = 4)
    private BigDecimal predictedConfidence;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "detected_imo", length = 7)
    private String detectedImo;

    protected VesselPhoto() {
    }

    public VesselPhoto(Vessel vessel, String filePath, String originalName, String contentType) {
        this.vessel = vessel;
        this.filePath = filePath;
        this.originalName = originalName;
        this.contentType = contentType;
    }

    public void setPrediction(String typeCode, BigDecimal confidence) {
        this.predictedTypeCode = typeCode;
        this.predictedConfidence = confidence;
    }

    public void setDetectedImo(String detectedImo) {
        this.detectedImo = detectedImo;
    }

    public Long getId() { return id; }
    public String getDetectedImo() { return detectedImo; }
    public Vessel getVessel() { return vessel; }
    public String getFilePath() { return filePath; }
    public String getOriginalName() { return originalName; }
    public String getContentType() { return contentType; }
    public OffsetDateTime getUploadedAt() { return uploadedAt; }
    public String getPredictedTypeCode() { return predictedTypeCode; }
    public BigDecimal getPredictedConfidence() { return predictedConfidence; }
}
