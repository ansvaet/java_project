package com.vessels.registry.service;

import com.vessels.registry.domain.Port;
import com.vessels.registry.repository.PortRepository;
import com.vessels.registry.repository.VesselRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PortService {

    private final PortRepository ports;
    private final VesselRepository vessels;

    public PortService(PortRepository ports, VesselRepository vessels) {
        this.ports = ports;
        this.vessels = vessels;
    }

    public List<Port> findAll() {
        return ports.findAllByOrderByNameAsc();
    }

    public PortForm getForm(Long id) {
        return PortForm.from(getPort(id));
    }

    @Transactional
    public Port create(PortForm form) {
        checkRules(form, null);
        Port port = new Port(form.getName(), form.getCountry().toUpperCase());
        apply(form, port);
        return ports.save(port);
    }

    @Transactional
    public Port update(Long id, PortForm form) {
        Port port = getPort(id);
        checkRules(form, id);
        apply(form, port);
        return port;
    }

    @Transactional
    public void delete(Long id) {
        Port port = getPort(id);
        if (vessels.existsByHomePortId(id)) {
            throw new RuleViolationException(null,
                    "Нельзя удалить «" + port.getName() + "»: это порт приписки судов");
        }
        ports.delete(port);
    }

    public Port get(Long id) {
        return getPort(id);
    }

    private Port getPort(Long id) {
        return ports.findById(id)
                .orElseThrow(() -> new NotFoundException("Порт с id " + id + " не найден"));
    }

    private void checkRules(PortForm form, Long id) {
        String unlocode = form.getUnlocode();
        if (unlocode == null) {
            return;
        }
        String code = unlocode.toUpperCase();
        String country = form.getCountry().toUpperCase();
        if (!code.startsWith(country)) {
            throw new RuleViolationException("unlocode", "Код должен начинаться с кода страны " + country);
        }
        boolean taken = id == null ? ports.existsByUnlocode(code) : ports.existsByUnlocodeAndIdNot(code, id);
        if (taken) {
            throw new RuleViolationException("unlocode", "Порт с таким кодом уже есть");
        }
    }

    private void apply(PortForm form, Port port) {
        port.setName(form.getName());
        port.setCountry(form.getCountry().toUpperCase());
        port.setUnlocode(form.getUnlocode() == null ? null : form.getUnlocode().toUpperCase());
    }
}
