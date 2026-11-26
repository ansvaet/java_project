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

    public VesselForm getForm(Long id) {
        return VesselForm.from(getVessel(id));
    }

    @Transactional
    public Vessel create(VesselForm form) {
        checkUnique(form, null);
        Vessel vessel = new Vessel(form.getName(), findType(form.getTypeId()));
        apply(form, vessel);
        return vessels.save(vessel);
    }

    @Transactional
    public Vessel update(Long id, VesselForm form) {
        Vessel vessel = getVessel(id);
        checkUnique(form, id);
        apply(form, vessel);
        return vessel;
    }

    @Transactional
    public void delete(Long id) {
        vessels.delete(getVessel(id));
    }

    private Vessel getVessel(Long id) {
        return vessels.findById(id)
                .orElseThrow(() -> new NotFoundException("Судно с id " + id + " не найдено"));
    }

    private VesselType findType(Long typeId) {
        return types.findById(typeId)
                .orElseThrow(() -> new IllegalArgumentException("Нет типа судна с id " + typeId));
    }

    private void checkUnique(VesselForm form, Long id) {
        String imo = form.getImo();
        String mmsi = form.getMmsi();
        boolean imoTaken = imo != null
                && (id == null ? vessels.existsByImo(imo) : vessels.existsByImoAndIdNot(imo, id));
        if (imoTaken) {
            throw new DuplicateFieldException("imo", "Судно с таким IMO уже есть");
        }
        boolean mmsiTaken = mmsi != null
                && (id == null ? vessels.existsByMmsi(mmsi) : vessels.existsByMmsiAndIdNot(mmsi, id));
        if (mmsiTaken) {
            throw new DuplicateFieldException("mmsi", "Судно с таким MMSI уже есть");
        }
    }

    private void apply(VesselForm form, Vessel vessel) {
        vessel.setName(form.getName());
        vessel.setType(findType(form.getTypeId()));
        vessel.setImo(form.getImo());
        vessel.setMmsi(form.getMmsi());
        vessel.setCallSign(form.getCallSign());
        vessel.setFlag(form.getFlag() == null ? null : form.getFlag().toUpperCase());
        vessel.setBuildYear(form.getBuildYear());
        vessel.setLengthM(form.getLengthM());
        vessel.setBeamM(form.getBeamM());
        vessel.setGrossTonnage(form.getGrossTonnage());
        vessel.setStatus(form.getStatus());
    }
}
