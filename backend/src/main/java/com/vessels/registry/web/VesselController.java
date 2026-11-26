package com.vessels.registry.web;

import com.vessels.registry.service.VesselService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class VesselController {

    private final VesselService vessels;

    public VesselController(VesselService vessels) {
        this.vessels = vessels;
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
}
