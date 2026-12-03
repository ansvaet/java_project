package com.vessels.registry.api;

import com.vessels.registry.domain.Company;
import com.vessels.registry.domain.Port;
import com.vessels.registry.domain.Vessel;
import com.vessels.registry.domain.VesselStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record VesselResponse(
        Long id,
        String name,
        String imo,
        String mmsi,
        String callSign,
        String flag,
        Short buildYear,
        BigDecimal lengthM,
        BigDecimal beamM,
        Integer grossTonnage,
        VesselStatus status,
        String statusName,
        TypeRef type,
        Ref owner,
        Ref homePort,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt) {

    public record TypeRef(Long id, String code, String name) {
    }

    public record Ref(Long id, String name) {
    }

    public static VesselResponse from(Vessel v) {
        return new VesselResponse(
                v.getId(), v.getName(), v.getImo(), v.getMmsi(), v.getCallSign(), v.getFlag(),
                v.getBuildYear(), v.getLengthM(), v.getBeamM(), v.getGrossTonnage(), v.getStatus(), v.getStatus().getDisplayName(),
                new TypeRef(v.getType().getId(), v.getType().getCode(), v.getType().getName()),
                ref(v.getOwner()),
                ref(v.getHomePort()),
                v.getCreatedAt(), v.getUpdatedAt());
    }

    private static Ref ref(Company c) {
        return c == null ? null : new Ref(c.getId(), c.getName());
    }

    private static Ref ref(Port p) {
        return p == null ? null : new Ref(p.getId(), p.getName());
    }
}
