package com.vessels.registry.web;

import com.vessels.registry.domain.Vessel;
import com.vessels.registry.domain.VesselStatus;
import com.vessels.registry.domain.VesselType;
import com.vessels.registry.service.CompanyService;
import com.vessels.registry.service.PortService;
import com.vessels.registry.service.RuleViolationException;
import com.vessels.registry.service.VesselForm;
import com.vessels.registry.service.VesselPhotoService;
import com.vessels.registry.service.VesselService;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class VesselController {

    private final VesselService vessels;
    private final CompanyService companies;
    private final PortService ports;
    private final VesselPhotoService photos;

    public VesselController(VesselService vessels, CompanyService companies, PortService ports,
                            VesselPhotoService photos) {
        this.vessels = vessels;
        this.companies = companies;
        this.ports = ports;
        this.photos = photos;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/vessels";
    }

    @GetMapping("/vessels")
    public String list(Model model) {
        model.addAttribute("vessels", vessels.findAll());
        return "vessels/list";
    }

    @GetMapping("/vessels/{id}")
    public String details(@PathVariable Long id, Model model) {
        Map<String, String> typeNames = vessels.findAllTypes().stream()
                .collect(Collectors.toMap(VesselType::getCode, VesselType::getName));
        model.addAttribute("vessel", vessels.getDetails(id));
        model.addAttribute("photos", photos.findByVessel(id));
        model.addAttribute("typeNames", typeNames);
        return "vessels/view";
    }

    @GetMapping("/vessels/new")
    public String newForm(Model model) {
        model.addAttribute("form", new VesselForm());
        return showForm(model, null);
    }

    @PostMapping("/vessels/new")
    public String create(@Valid @ModelAttribute("form") VesselForm form,
                         BindingResult errors,
                         Model model,
                         RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return showForm(model, null);
        }
        Vessel saved;
        try {
            saved = vessels.create(form);
        } catch (RuleViolationException e) {
            errors.rejectValue(e.getField(), "rule", e.getMessage());
            return showForm(model, null);
        }
        redirect.addFlashAttribute("message", "Судно «" + saved.getName() + "» добавлено");
        return "redirect:/vessels";
    }

    @GetMapping("/vessels/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", vessels.getForm(id));
        return showForm(model, id);
    }

    @PostMapping("/vessels/{id}/edit")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("form") VesselForm form,
                         BindingResult errors,
                         Model model,
                         RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return showForm(model, id);
        }
        Vessel saved;
        try {
            saved = vessels.update(id, form);
        } catch (RuleViolationException e) {
            errors.rejectValue(e.getField(), "rule", e.getMessage());
            return showForm(model, id);
        }
        redirect.addFlashAttribute("message", "Судно «" + saved.getName() + "» сохранено");
        return "redirect:/vessels";
    }

    @PostMapping("/vessels/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        vessels.delete(id);
        redirect.addFlashAttribute("message", "Судно удалено");
        return "redirect:/vessels";
    }

    private String showForm(Model model, Long vesselId) {
        model.addAttribute("vesselId", vesselId);
        model.addAttribute("types", vessels.findAllTypes());
        model.addAttribute("statuses", VesselStatus.values());
        model.addAttribute("companies", companies.findAll());
        model.addAttribute("ports", ports.findAll());
        return "vessels/form";
    }
}
