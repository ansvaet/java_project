package com.vessels.registry.web;

import com.vessels.registry.domain.Port;
import com.vessels.registry.service.PortForm;
import com.vessels.registry.service.PortService;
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
@RequestMapping("/ports")
public class PortController {

    private final PortService ports;

    public PortController(PortService ports) {
        this.ports = ports;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("ports", ports.findAll());
        return "ports/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("form", new PortForm());
        model.addAttribute("portId", null);
        return "ports/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") PortForm form,
                         BindingResult errors,
                         Model model,
                         RedirectAttributes redirect) {
        model.addAttribute("portId", null);
        if (errors.hasErrors()) {
            return "ports/form";
        }
        Port saved;
        try {
            saved = ports.create(form);
        } catch (RuleViolationException e) {
            errors.rejectValue(e.getField(), "rule", e.getMessage());
            return "ports/form";
        }
        redirect.addFlashAttribute("message", "Порт «" + saved.getName() + "» добавлен");
        return "redirect:/ports";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", ports.getForm(id));
        model.addAttribute("portId", id);
        return "ports/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("form") PortForm form,
                         BindingResult errors,
                         Model model,
                         RedirectAttributes redirect) {
        model.addAttribute("portId", id);
        if (errors.hasErrors()) {
            return "ports/form";
        }
        Port saved;
        try {
            saved = ports.update(id, form);
        } catch (RuleViolationException e) {
            errors.rejectValue(e.getField(), "rule", e.getMessage());
            return "ports/form";
        }
        redirect.addFlashAttribute("message", "Порт «" + saved.getName() + "» сохранён");
        return "redirect:/ports";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            ports.delete(id);
            redirect.addFlashAttribute("message", "Порт удалён");
        } catch (RuleViolationException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/ports";
    }
}
