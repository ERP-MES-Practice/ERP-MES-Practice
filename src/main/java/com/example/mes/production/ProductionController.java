package com.example.mes.production;

import com.example.mes.workorder.WorkOrderRepository;
import java.math.BigDecimal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/work-orders/{id}/results")
public class ProductionController {

    private final ProductionService productionService;
    private final WorkOrderRepository workOrderRepository;

    public ProductionController(ProductionService productionService,
                                WorkOrderRepository workOrderRepository) {
        this.productionService = productionService;
        this.workOrderRepository = workOrderRepository;
    }

    @GetMapping("/new")
    public String form(@PathVariable int id, Model model) {
        model.addAttribute("workOrderId", id);
        model.addAttribute("materials", workOrderRepository.findRequiredMaterials(id));
        return "result-form";
    }

    @PostMapping
    public String register(@PathVariable int id,
                           @RequestParam BigDecimal actualQty,
                           RedirectAttributes redirectAttributes) {
        if (actualQty.signum() <= 0) {
            redirectAttributes.addFlashAttribute("errorMessage", "실제 생산 수량은 0보다 커야 합니다.");
            return "redirect:/work-orders/" + id + "/results/new";
        }
        try {
            String lotNo = productionService.registerResult(id, actualQty);
            redirectAttributes.addFlashAttribute("lotNo", lotNo);
            return "redirect:/work-orders";
        } catch (InsufficientStockException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/work-orders/" + id + "/results/new";
        }
    }
}