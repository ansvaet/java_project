package com.vessels.registry.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;


@Entity
@Table(name = "vessels")
public class Vessel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

   
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 7)
    private String imo;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 9)
    private String mmsi;

    @Column(name = "call_sign", length = 20)
    private String callSign;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 2)
    private String flag;

    @Column(name = "build_year")
    private Short buildYear;

    @Column(name = "length_m", precision = 6, scale = 2)
    private BigDecimal lengthM;

    @Column(name = "beam_m", precision = 6, scale = 2)
    private BigDecimal beamM;

    @Column(name = "gross_tonnage")
    private Integer grossTonnage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VesselStatus status = VesselStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "type_id", nullable = false)
    private VesselType type;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private Company owner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "home_port_id")
    private Port homePort;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected Vessel() {
        //
    }

    public Vessel(String name, VesselType type) {
        this.name = name;
        this.type = type;
    }

    public Long getId() { return id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getImo() { return imo; }
    public void setImo(String imo) { this.imo = imo; }

    public String getMmsi() { return mmsi; }
    public void setMmsi(String mmsi) { this.mmsi = mmsi; }

    public String getCallSign() { return callSign; }
    public void setCallSign(String callSign) { this.callSign = callSign; }

    public String getFlag() { return flag; }
    public void setFlag(String flag) { this.flag = flag; }

    public Short getBuildYear() { return buildYear; }
    public void setBuildYear(Short buildYear) { this.buildYear = buildYear; }

    public BigDecimal getLengthM() { return lengthM; }
    public void setLengthM(BigDecimal lengthM) { this.lengthM = lengthM; }

    public BigDecimal getBeamM() { return beamM; }
    public void setBeamM(BigDecimal beamM) { this.beamM = beamM; }

    public Integer getGrossTonnage() { return grossTonnage; }
    public void setGrossTonnage(Integer grossTonnage) { this.grossTonnage = grossTonnage; }

    public VesselStatus getStatus() { return status; }
    public void setStatus(VesselStatus status) { this.status = status; }

    public VesselType getType() { return type; }
    public void setType(VesselType type) { this.type = type; }

    public Company getOwner() { return owner; }
    public void setOwner(Company owner) { this.owner = owner; }

    public Port getHomePort() { return homePort; }
    public void setHomePort(Port homePort) { this.homePort = homePort; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
