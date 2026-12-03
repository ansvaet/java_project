package com.vessels.registry.api;

import com.vessels.registry.domain.Port;
import com.vessels.registry.service.PortForm;
import com.vessels.registry.service.PortService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ports")
public class PortApiController {

    private final PortService ports;

    public PortApiController(PortService ports) {
        this.ports = ports;
    }

    public record PortResponse(Long id, String name, String country, String unlocode) {

        static PortResponse from(Port p) {
            return new PortResponse(p.getId(), p.getName(), p.getCountry(), p.getUnlocode());
        }
    }

    @GetMapping
    public List<PortResponse> list() {
        return ports.findAll().stream().map(PortResponse::from).toList();
    }

    @GetMapping("/{id}")
    public PortResponse get(@PathVariable Long id) {
        return PortResponse.from(ports.get(id));
    }

    @PostMapping
    public ResponseEntity<PortResponse> create(@Valid @RequestBody PortForm form) {
        Port saved = ports.create(form);
        return ResponseEntity.created(URI.create("/api/ports/" + saved.getId())).body(PortResponse.from(saved));
    }

    @PutMapping("/{id}")
    public PortResponse update(@PathVariable Long id, @Valid @RequestBody PortForm form) {
        return PortResponse.from(ports.update(id, form));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        ports.delete(id);
        return ResponseEntity.noContent().build();
    }
}
