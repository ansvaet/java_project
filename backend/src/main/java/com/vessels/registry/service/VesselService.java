package com.vessels.registry.service;

import com.vessels.registry.domain.Vessel;
import com.vessels.registry.domain.VesselType;
import com.vessels.registry.repository.VesselRepository;
import com.vessels.registry.repository.VesselTypeRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class VesselService {

    private final VesselRepository vessels;
    private final VesselTypeRepository types;

    public VesselService(VesselRepository vessels, VesselTypeRepository types) {
        this.vessels = vessels;
        this.types = types;
    }

    public List<Vessel> findAll() {
        return vessels.findAllByOrderByNameAsc();
    }

    public List<VesselType> findAllTypes() {
        return types.findAllByOrderByNameAsc();
    }

    @Transactional
    public Vessel create(VesselForm form) {
        if (form.getImo() != null && vessels.existsByImo(form.getImo())) {
            throw new DuplicateFieldException("imo", "Судно с таким IMO уже есть");
        }
        if (form.getMmsi() != null && vessels.existsByMmsi(form.getMmsi())) {
            throw new DuplicateFieldException("mmsi", "Судно с таким MMSI уже есть");
        }

        VesselType type = types.findById(form.getTypeId())
                .orElseThrow(() -> new IllegalArgumentException("Нет типа судна с id " + form.getTypeId()));

        Vessel vessel = new Vessel(form.getName().trim(), type);
        vessel.setImo(form.getImo());
        vessel.setMmsi(form.getMmsi());
        vessel.setCallSign(form.getCallSign());
        vessel.setFlag(form.getFlag() == null ? null : form.getFlag().toUpperCase());
        vessel.setBuildYear(form.getBuildYear());
        vessel.setLengthM(form.getLengthM());
        vessel.setBeamM(form.getBeamM());
        vessel.setGrossTonnage(form.getGrossTonnage());
        vessel.setStatus(form.getStatus());
        return vessels.save(vessel);
    }
}
