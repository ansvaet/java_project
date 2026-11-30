package com.vessels.registry.web;

import com.vessels.registry.service.IdentificationService;
import com.vessels.registry.service.IdentificationService.Result;
import com.vessels.registry.service.RuleViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/identify")
public class IdentifyController {

    private final IdentificationService identification;

    public IdentifyController(IdentificationService identification) {
        this.identification = identification;
    }

    @GetMapping
    public String form() {
        return "identify";
    }

    @PostMapping
    public String identify(@RequestParam(name = "file", required = false) MultipartFile file,
                           Model model,
                           RedirectAttributes redirect) {
        Result result;
        try {
            result = identification.identify(file);
        } catch (RuleViolationException e) {
            model.addAttribute("error", e.getMessage());
            return "identify";
        }
        if (result.vessel() != null) {
            redirect.addFlashAttribute("message", "Судно найдено по номеру IMO " + result.imo());
            return "redirect:/vessels/" + result.vessel().getId();
        }
        model.addAttribute("result", result);
        return "identify";
    }
}
