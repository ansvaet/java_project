package com.vessels.registry.api;

import com.vessels.registry.domain.Imo;
import com.vessels.registry.service.CompanyService;
import com.vessels.registry.service.PortService;
import com.vessels.registry.service.VesselService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ReferenceApiController {

    private final VesselService vessels;
    private final CompanyService companies;
    private final PortService ports;

    public ReferenceApiController(VesselService vessels, CompanyService companies, PortService ports) {
        this.vessels = vessels;
        this.companies = companies;
        this.ports = ports;
    }

    public record TypeResponse(Long id, String code, String name) {
    }

    public record CompanyResponse(Long id, String name, String country, String email, String phone) {
    }

    public record PortResponse(Long id, String name, String country, String unlocode) {
    }

    public record ImoCheckResponse(String imo, boolean valid) {
    }

    @GetMapping("/types")
    public List<TypeResponse> types() {
        return vessels.findAllTypes().stream()
                .map(t -> new TypeResponse(t.getId(), t.getCode(), t.getName()))
                .toList();
    }

    @GetMapping("/companies")
    public List<CompanyResponse> companies() {
        return companies.findAll().stream()
                .map(c -> new CompanyResponse(c.getId(), c.getName(), c.getCountry(), c.getEmail(), c.getPhone()))
                .toList();
    }

    @GetMapping("/ports")
    public List<PortResponse> ports() {
        return ports.findAll().stream()
                .map(p -> new PortResponse(p.getId(), p.getName(), p.getCountry(), p.getUnlocode()))
                .toList();
    }

    @GetMapping("/imo/{imo}/check")
    public ImoCheckResponse checkImo(@PathVariable String imo) {
        return new ImoCheckResponse(imo, Imo.isValid(imo));
    }
}
