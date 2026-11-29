package com.eestore.controller;

import com.eestore.dto.Dtos.CartDto;
import com.eestore.dto.Dtos.CartMutationRequest;
import com.eestore.service.CartService;
import com.eestore.service.CartService.CartResult;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ResponseEntity<CartDto> get(
            @RequestHeader(value = "X-Guest-Key", required = false) String guestKey) {
        return toResponse(cartService.getCart(AuthSupport.currentUserOrNull(), guestKey));
    }

    @PostMapping("/items")
    public ResponseEntity<CartDto> add(
            @RequestBody CartMutationRequest request,
            @RequestHeader(value = "X-Guest-Key", required = false) String guestKey) {
        int qty = request.quantity() == null ? 1 : request.quantity();
        return toResponse(
                cartService.addItem(AuthSupport.currentUserOrNull(), guestKey, request.itemId(), qty));
    }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<CartDto> update(
            @PathVariable String itemId,
            @RequestBody CartMutationRequest request,
            @RequestHeader(value = "X-Guest-Key", required = false) String guestKey) {
        int qty = request.quantity() == null ? 0 : request.quantity();
        return toResponse(cartService.updateItem(AuthSupport.currentUserOrNull(), guestKey, itemId, qty));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<CartDto> remove(
            @PathVariable String itemId,
            @RequestHeader(value = "X-Guest-Key", required = false) String guestKey) {
        return toResponse(cartService.removeItem(AuthSupport.currentUserOrNull(), guestKey, itemId));
    }

    private ResponseEntity<CartDto> toResponse(CartResult result) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (result.guestKey() != null) {
            builder.header("X-Guest-Key", result.guestKey());
            builder.header("Access-Control-Expose-Headers", "X-Guest-Key");
        }
        return builder.body(result.cart());
    }
}
