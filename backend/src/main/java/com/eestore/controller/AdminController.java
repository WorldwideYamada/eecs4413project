package com.eestore.controller;

import com.eestore.dto.Dtos.InventoryUpdateRequest;
import com.eestore.dto.Dtos.ItemDto;
import com.eestore.dto.Dtos.ItemUpsertRequest;
import com.eestore.dto.Dtos.OrderSummaryDto;
import com.eestore.dto.Dtos.UpdateProfileRequest;
import com.eestore.dto.Dtos.UserProfileDto;
import com.eestore.service.AdminService;
import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/sales")
    public List<OrderSummaryDto> sales(
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) String itemId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        return adminService.sales(customerId, itemId, from, to);
    }

    @GetMapping("/users")
    public List<UserProfileDto> users() {
        return adminService.listUsers();
    }

    @PutMapping("/users/{userId}")
    public UserProfileDto updateUser(
            @PathVariable Long userId, @RequestBody UpdateProfileRequest request) {
        return adminService.updateUser(userId, request);
    }

    @GetMapping("/inventory")
    public List<ItemDto> inventory() {
        return adminService.inventory();
    }

    @PostMapping("/inventory")
    public ItemDto upsertItem(@RequestBody ItemUpsertRequest request) {
        return adminService.upsertItem(request);
    }

    @PutMapping("/inventory/{itemId}")
    public ItemDto updateQuantity(
            @PathVariable String itemId, @RequestBody InventoryUpdateRequest request) {
        return adminService.updateInventory(itemId, request.quantity());
    }
}
