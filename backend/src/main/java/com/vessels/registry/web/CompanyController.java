package com.vessels.registry.web;

import com.vessels.registry.domain.Company;
import com.vessels.registry.service.CompanyForm;
import com.vessels.registry.service.CompanyService;
import com.vessels.registry.service.RuleViolationException;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/companies")
public class CompanyController {

    private final CompanyService companies;

    public CompanyController(CompanyService companies) {
        this.companies = companies;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("companies", companies.findAll());
        return "companies/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("form", new CompanyForm());
        model.addAttribute("companyId", null);
        return "companies/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") CompanyForm form,
                         BindingResult errors,
                         Model model,
                         RedirectAttributes redirect) {
        model.addAttribute("companyId", null);
        if (errors.hasErrors()) {
            return "companies/form";
        }
        Company saved = companies.create(form);
        redirect.addFlashAttribute("message", "Компания «" + saved.getName() + "» добавлена");
        return "redirect:/companies";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", companies.getForm(id));
        model.addAttribute("companyId", id);
        return "companies/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("form") CompanyForm form,
                         BindingResult errors,
                         Model model,
                         RedirectAttributes redirect) {
        model.addAttribute("companyId", id);
        if (errors.hasErrors()) {
            return "companies/form";
        }
        Company saved = companies.update(id, form);
        redirect.addFlashAttribute("message", "Компания «" + saved.getName() + "» сохранена");
        return "redirect:/companies";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            companies.delete(id);
            redirect.addFlashAttribute("message", "Компания удалена");
        } catch (RuleViolationException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/companies";
    }
}
