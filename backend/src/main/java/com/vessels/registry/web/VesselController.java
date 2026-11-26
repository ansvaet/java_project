package com.vessels.registry.web;

import com.vessels.registry.domain.Vessel;
import com.vessels.registry.domain.VesselStatus;
import com.vessels.registry.service.DuplicateFieldException;
import com.vessels.registry.service.VesselForm;
import com.vessels.registry.service.VesselService;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class VesselController {

    private final VesselService vessels;

    public VesselController(VesselService vessels) {
        this.vessels = vessels;
    }

    @InitBinder
    void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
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
        } catch (DuplicateFieldException e) {
            errors.rejectValue(e.getField(), "duplicate", e.getMessage());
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
        } catch (DuplicateFieldException e) {
            errors.rejectValue(e.getField(), "duplicate", e.getMessage());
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
        return "vessels/form";
    }
}
