package com.vessels.registry.service;

import com.vessels.registry.domain.Vessel;
import com.vessels.registry.domain.VesselStatus;
import com.vessels.registry.domain.VesselType;
import com.vessels.registry.domain.Company;
import com.vessels.registry.domain.Port;
import com.vessels.registry.repository.CompanyRepository;
import com.vessels.registry.domain.VesselPhoto;
import com.vessels.registry.repository.PortRepository;
import com.vessels.registry.repository.VesselPhotoRepository;
import com.vessels.registry.repository.VesselRepository;
import com.vessels.registry.repository.VesselTypeRepository;
import java.time.Year;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class VesselService {

    private final VesselRepository vessels;
    private final VesselTypeRepository types;
    private final CompanyRepository companies;
    private final PortRepository ports;
    private final VesselPhotoRepository photos;
    private final PhotoStorage storage;

    public VesselService(VesselRepository vessels, VesselTypeRepository types,
                         CompanyRepository companies, PortRepository ports,
                         VesselPhotoRepository photos, PhotoStorage storage) {
        this.vessels = vessels;
        this.types = types;
        this.companies = companies;
        this.ports = ports;
        this.photos = photos;
        this.storage = storage;
    }

    public List<Vessel> findAll() {
        return vessels.findAllByOrderByNameAsc();
    }

    public List<VesselType> findAllTypes() {
        return types.findAllByOrderByNameAsc();
    }

    public Vessel getDetails(Long id) {
        return vessels.findWithDetailsById(id)
                .orElseThrow(() -> new NotFoundException("Судно с id " + id + " не найдено"));
    }

    public Map<String, Vessel> findByImos(Collection<String> imos) {
        if (imos.isEmpty()) {
            return Map.of();
        }
        return vessels.findAllByImoIn(imos).stream()
                .collect(Collectors.toMap(Vessel::getImo, Function.identity()));
    }

    public Optional<Vessel> findByImo(String imo) {
        return findByImos(List.of(imo)).values().stream().findFirst();
    }

    public VesselForm getForm(Long id) {
        return VesselForm.from(getVessel(id));
    }

    @Transactional
    public Vessel create(VesselForm form) {
        checkRules(form);
        checkUnique(form, null);
        Vessel vessel = new Vessel(form.getName(), findType(form.getTypeId()));
        apply(form, vessel);
        return vessels.save(vessel);
    }

    @Transactional
    public Vessel update(Long id, VesselForm form) {
        Vessel vessel = getVessel(id);
        if (vessel.getStatus() == VesselStatus.SCRAPPED && form.getStatus() != VesselStatus.SCRAPPED) {
            throw new RuleViolationException("status", "Списанное судно нельзя вернуть в другой статус");
        }
        checkRules(form);
        checkUnique(form, id);
        apply(form, vessel);
        return vessel;
    }

    @Transactional
    public void delete(Long id) {
        Vessel vessel = getVessel(id);
        List<String> files = photos.findAllByVesselIdOrderByUploadedAtDesc(id).stream()
                .map(VesselPhoto::getFilePath)
                .toList();
        vessels.delete(vessel);
        storage.deleteAfterCommit(files);
    }

    private Vessel getVessel(Long id) {
        return vessels.findById(id)
                .orElseThrow(() -> new NotFoundException("Судно с id " + id + " не найдено"));
    }

    private VesselType findType(Long typeId) {
        return types.findById(typeId)
                .orElseThrow(() -> new RuleViolationException("typeId", "Тип судна не найден, обновите страницу"));
    }

    private void checkRules(VesselForm form) {
        if (form.getBuildYear() != null && form.getBuildYear() > Year.now().getValue()) {
            throw new RuleViolationException("buildYear", "Год постройки не может быть в будущем");
        }
        if (form.getLengthM() != null && form.getBeamM() != null
                && form.getBeamM().compareTo(form.getLengthM()) >= 0) {
            throw new RuleViolationException("beamM", "Ширина должна быть меньше длины");
        }
    }

    private void checkUnique(VesselForm form, Long id) {
        String imo = form.getImo();
        String mmsi = form.getMmsi();
        boolean imoTaken = imo != null
                && (id == null ? vessels.existsByImo(imo) : vessels.existsByImoAndIdNot(imo, id));
        if (imoTaken) {
            throw new RuleViolationException("imo", "Судно с таким IMO уже есть");
        }
        boolean mmsiTaken = mmsi != null
                && (id == null ? vessels.existsByMmsi(mmsi) : vessels.existsByMmsiAndIdNot(mmsi, id));
        if (mmsiTaken) {
            throw new RuleViolationException("mmsi", "Судно с таким MMSI уже есть");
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
        vessel.setOwner(findOwner(form.getOwnerId()));
        vessel.setHomePort(findHomePort(form.getHomePortId()));
    }

    private Company findOwner(Long ownerId) {
        if (ownerId == null) {
            return null;
        }
        return companies.findById(ownerId)
                .orElseThrow(() -> new RuleViolationException("ownerId", "Компания не найдена, обновите страницу"));
    }

    private Port findHomePort(Long portId) {
        if (portId == null) {
            return null;
        }
        return ports.findById(portId)
                .orElseThrow(() -> new RuleViolationException("homePortId", "Порт не найден, обновите страницу"));
    }
}
