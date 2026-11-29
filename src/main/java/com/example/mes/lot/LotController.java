package com.example.mes.lot;

import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class LotController {

    private final LotRepository lotRepository;

    public LotController(LotRepository lotRepository) {
        this.lotRepository = lotRepository;
    }

    // 입력 폼에서 받은 LOT 번호로 추적 화면 주소를 만든다
    @GetMapping("/lots/search")
    public String search(@RequestParam String lotNo) {
        return "redirect:/lots/" + lotNo.trim() + "/trace";
    }

    @GetMapping("/lots/{lotNo}/trace")
    public String trace(@PathVariable String lotNo, Model model) {
        List<LotHeader> headers = lotRepository.findHeader(lotNo);
        model.addAttribute("lotNo", lotNo);
        if (headers.isEmpty()) {
            model.addAttribute("notFound", true);
            return "lot-trace";
        }
        model.addAttribute("header", headers.get(0));
        model.addAttribute("usages", lotRepository.findUsages(lotNo));
        return "lot-trace";
    }
}