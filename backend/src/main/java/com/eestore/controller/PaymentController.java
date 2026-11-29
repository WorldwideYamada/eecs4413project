package com.eestore.controller;

import com.eestore.dto.Dtos.PaymentRequest;
import com.eestore.dto.Dtos.PaymentResponse;
import com.eestore.service.PaymentService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payment")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/authorize")
    public PaymentResponse authorize(@RequestBody PaymentRequest request) {
        return paymentService.process(request);
    }
}
