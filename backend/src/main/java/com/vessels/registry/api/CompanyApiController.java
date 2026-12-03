package com.vessels.registry.api;

import com.vessels.registry.domain.Company;
import com.vessels.registry.service.CompanyForm;
import com.vessels.registry.service.CompanyService;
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
@RequestMapping("/api/companies")
public class CompanyApiController {

    private final CompanyService companies;

    public CompanyApiController(CompanyService companies) {
        this.companies = companies;
    }

    public record CompanyResponse(Long id, String name, String country, String email, String phone) {

        static CompanyResponse from(Company c) {
            return new CompanyResponse(c.getId(), c.getName(), c.getCountry(), c.getEmail(), c.getPhone());
        }
    }

    @GetMapping
    public List<CompanyResponse> list() {
        return companies.findAll().stream().map(CompanyResponse::from).toList();
    }

    @GetMapping("/{id}")
    public CompanyResponse get(@PathVariable Long id) {
        return CompanyResponse.from(companies.get(id));
    }

    @PostMapping
    public ResponseEntity<CompanyResponse> create(@Valid @RequestBody CompanyForm form) {
        Company saved = companies.create(form);
        return ResponseEntity.created(URI.create("/api/companies/" + saved.getId())).body(CompanyResponse.from(saved));
    }

    @PutMapping("/{id}")
    public CompanyResponse update(@PathVariable Long id, @Valid @RequestBody CompanyForm form) {
        return CompanyResponse.from(companies.update(id, form));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        companies.delete(id);
        return ResponseEntity.noContent().build();
    }
}
