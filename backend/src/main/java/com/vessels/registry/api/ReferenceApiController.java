package com.vessels.registry.api;

import com.vessels.registry.domain.Imo;
import com.vessels.registry.domain.VesselStatus;
import com.vessels.registry.service.VesselService;
import java.util.Arrays;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only reference data for the vessel form. */
@RestController
@RequestMapping("/api")
public class ReferenceApiController {

    private final VesselService vessels;

    public ReferenceApiController(VesselService vessels) {
        this.vessels = vessels;
    }

    public record TypeResponse(Long id, String code, String name) {
    }

    public record StatusResponse(VesselStatus code, String name) {
    }

    public record ImoCheckResponse(String imo, boolean valid) {
    }

    @GetMapping("/types")
    public List<TypeResponse> types() {
        return vessels.findAllTypes().stream()
                .map(t -> new TypeResponse(t.getId(), t.getCode(), t.getName()))
                .toList();
    }

    @GetMapping("/statuses")
    public List<StatusResponse> statuses() {
        return Arrays.stream(VesselStatus.values())
                .map(s -> new StatusResponse(s, s.getDisplayName()))
                .toList();
    }

    @GetMapping("/imo/{imo}/check")
    public ImoCheckResponse checkImo(@PathVariable String imo) {
        return new ImoCheckResponse(imo, Imo.isValid(imo));
    }
}
