package com.vessels.registry.service;

import com.vessels.registry.domain.Company;
import com.vessels.registry.repository.CompanyRepository;
import com.vessels.registry.repository.VesselRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CompanyService {

    private final CompanyRepository companies;
    private final VesselRepository vessels;

    public CompanyService(CompanyRepository companies, VesselRepository vessels) {
        this.companies = companies;
        this.vessels = vessels;
    }

    public List<Company> findAll() {
        return companies.findAllByOrderByNameAsc();
    }

    public CompanyForm getForm(Long id) {
        return CompanyForm.from(getCompany(id));
    }

    @Transactional
    public Company create(CompanyForm form) {
        Company company = new Company(form.getName());
        apply(form, company);
        return companies.save(company);
    }

    @Transactional
    public Company update(Long id, CompanyForm form) {
        Company company = getCompany(id);
        apply(form, company);
        return company;
    }

    @Transactional
    public void delete(Long id) {
        Company company = getCompany(id);
        if (vessels.existsByOwnerId(id)) {
            throw new RuleViolationException(null,
                    "Нельзя удалить «" + company.getName() + "»: у компании есть суда");
        }
        companies.delete(company);
    }

    public Company get(Long id) {
        return getCompany(id);
    }

    private Company getCompany(Long id) {
        return companies.findById(id)
                .orElseThrow(() -> new NotFoundException("Компания с id " + id + " не найдена"));
    }

    private void apply(CompanyForm form, Company company) {
        company.setName(form.getName());
        company.setCountry(form.getCountry() == null ? null : form.getCountry().toUpperCase());
        company.setEmail(form.getEmail());
        company.setPhone(form.getPhone());
    }
}
