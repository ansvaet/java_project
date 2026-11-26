package com.vessels.registry.service;

import com.vessels.registry.domain.Vessel;
import com.vessels.registry.domain.VesselStatus;
import com.vessels.registry.validation.ValidImo;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class VesselForm {

    @NotBlank(message = "Укажите название")
    @Size(max = 150, message = "Не длиннее 150 символов")
    private String name;

    @Pattern(regexp = "\\d{7}", message = "IMO — ровно 7 цифр")
    @ValidImo
    private String imo;

    @Pattern(regexp = "\\d{9}", message = "MMSI — ровно 9 цифр")
    private String mmsi;

    @Size(max = 20, message = "Не длиннее 20 символов")
    private String callSign;

    @Pattern(regexp = "[A-Za-z]{2}", message = "Код страны из 2 латинских букв, например RU")
    private String flag;

    @Min(value = 1800, message = "Не раньше 1800")
    @Max(value = 2100, message = "Не позже 2100")
    private Short buildYear;

    @DecimalMin(value = "0.01", message = "Больше нуля")
    @Digits(integer = 4, fraction = 2, message = "До 4 цифр до запятой и 2 после")
    private BigDecimal lengthM;

    @DecimalMin(value = "0.01", message = "Больше нуля")
    @Digits(integer = 4, fraction = 2, message = "До 4 цифр до запятой и 2 после")
    private BigDecimal beamM;

    @Positive(message = "Больше нуля")
    private Integer grossTonnage;

    @NotNull(message = "Выберите статус")
    private VesselStatus status = VesselStatus.ACTIVE;

    @NotNull(message = "Выберите тип")
    private Long typeId;

    private Long ownerId;

    private Long homePortId;

    public static VesselForm from(Vessel vessel) {
        VesselForm form = new VesselForm();
        form.name = vessel.getName();
        form.imo = vessel.getImo();
        form.mmsi = vessel.getMmsi();
        form.callSign = vessel.getCallSign();
        form.flag = vessel.getFlag();
        form.buildYear = vessel.getBuildYear();
        form.lengthM = vessel.getLengthM();
        form.beamM = vessel.getBeamM();
        form.grossTonnage = vessel.getGrossTonnage();
        form.status = vessel.getStatus();
        form.typeId = vessel.getType().getId();
        form.ownerId = vessel.getOwner() == null ? null : vessel.getOwner().getId();
        form.homePortId = vessel.getHomePort() == null ? null : vessel.getHomePort().getId();
        return form;
    }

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

    public Long getTypeId() { return typeId; }
    public void setTypeId(Long typeId) { this.typeId = typeId; }

    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }

    public Long getHomePortId() { return homePortId; }
    public void setHomePortId(Long homePortId) { this.homePortId = homePortId; }
}
