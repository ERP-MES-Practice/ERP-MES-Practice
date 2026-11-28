package com.example.mes.workorder;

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
@RequestMapping("/work-orders")
public class WorkOrderController {

    private final WorkOrderRepository workOrderRepository;

    public WorkOrderController(WorkOrderRepository workOrderRepository) {
        this.workOrderRepository = workOrderRepository;
    }



    @GetMapping
    public String list(Model model) {
        model.addAttribute("workOrders", workOrderRepository.findAll());
        return "work-orders";
    }

    @PostMapping
    public String create(@RequestParam String productCode,
                         @RequestParam BigDecimal planQty,
                         RedirectAttributes redirectAttributes) {
        String code = productCode.trim();

        if (planQty.signum() <= 0) {
            redirectAttributes.addFlashAttribute("errorMessage", "계획 수량은 0보다 커야 합니다.");
            return "redirect:/work-orders";
        }
        if (!workOrderRepository.existsProduct(code)) {
            redirectAttributes.addFlashAttribute("errorMessage", "존재하지 않는 제품 코드입니다: " + code);
            return "redirect:/work-orders";
        }

        workOrderRepository.insert(code, planQty);
        return "redirect:/work-orders";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable int id, Model model) {
        model.addAttribute("workOrderId", id);
        model.addAttribute("materials", workOrderRepository.findRequiredMaterials(id));
        return "work-order-detail";
    }
    
}