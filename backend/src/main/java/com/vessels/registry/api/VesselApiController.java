package com.vessels.registry.api;

import com.vessels.registry.domain.Vessel;
import com.vessels.registry.service.VesselForm;
import com.vessels.registry.service.VesselService;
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
@RequestMapping("/api/vessels")
public class VesselApiController {

    private final VesselService vessels;

    public VesselApiController(VesselService vessels) {
        this.vessels = vessels;
    }

    @GetMapping
    public List<VesselResponse> list() {
        return vessels.findAll().stream().map(VesselResponse::from).toList();
    }

    @GetMapping("/{id}")
    public VesselResponse get(@PathVariable Long id) {
        return VesselResponse.from(vessels.getDetails(id));
    }

    @PostMapping
    public ResponseEntity<VesselResponse> create(@Valid @RequestBody VesselForm form) {
        Vessel saved = vessels.create(form);
        VesselResponse body = VesselResponse.from(vessels.getDetails(saved.getId()));
        return ResponseEntity.created(URI.create("/api/vessels/" + saved.getId())).body(body);
    }

    @PutMapping("/{id}")
    public VesselResponse update(@PathVariable Long id, @Valid @RequestBody VesselForm form) {
        vessels.update(id, form);
        return VesselResponse.from(vessels.getDetails(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        vessels.delete(id);
        return ResponseEntity.noContent().build();
    }
}
