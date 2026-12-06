package com.example.tpe.livraison.controller.rest;

import com.example.tpe.livraison.dto.request.TariffRequest;
import com.example.tpe.livraison.dto.response.TariffResponse;
import com.example.tpe.livraison.service.PricingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tariffs")
public class TariffRestController {

    private final PricingService pricingService;

    public TariffRestController(PricingService pricingService) {
        this.pricingService = pricingService;
    }

    @GetMapping
    public TariffResponse current() {
        return TariffResponse.from(pricingService.current());
    }

    @PutMapping
    public TariffResponse update(@Valid @RequestBody TariffRequest request) {
        return TariffResponse.from(pricingService.update(request));
    }
}
