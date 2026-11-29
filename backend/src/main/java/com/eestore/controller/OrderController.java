package com.eestore.controller;

import com.eestore.dto.Dtos.CheckoutRequest;
import com.eestore.dto.Dtos.OrderSummaryDto;
import com.eestore.service.OrderService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/checkout")
    public OrderSummaryDto checkout(@RequestBody CheckoutRequest request) {
        return orderService.checkout(AuthSupport.requireUser(), request);
    }

    @GetMapping("/mine")
    public List<OrderSummaryDto> mine() {
        return orderService.myOrders(AuthSupport.requireUser());
    }
}
