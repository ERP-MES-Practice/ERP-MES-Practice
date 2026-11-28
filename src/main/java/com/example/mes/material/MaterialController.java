package com.example.mes.material;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MaterialController {

    private final MaterialRepository materialRepository;

    public MaterialController(MaterialRepository materialRepository) {
        this.materialRepository = materialRepository;
    }

    /** 원료 재고 화면: GET /materials */
    @GetMapping("/materials")
    public String list(Model model) {
        model.addAttribute("materials", materialRepository.findAll());
        return "materials";
    }
}
