package com.eestore.service;

import com.eestore.dao.UserDao;
import com.eestore.dto.Dtos.ItemDto;
import com.eestore.dto.Dtos.ItemUpsertRequest;
import com.eestore.dto.Dtos.OrderSummaryDto;
import com.eestore.dto.Dtos.UpdateProfileRequest;
import com.eestore.dto.Dtos.UserProfileDto;
import com.eestore.model.User;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminService {

    private final UserDao userDao;
    private final CatalogService catalogService;
    private final OrderService orderService;
    private final IdentityService identityService;

    public AdminService(
            UserDao userDao,
            CatalogService catalogService,
            OrderService orderService,
            IdentityService identityService) {
        this.userDao = userDao;
        this.catalogService = catalogService;
        this.orderService = orderService;
        this.identityService = identityService;
    }

    @Transactional(readOnly = true)
    public List<UserProfileDto> listUsers() {
        return userDao.findAll().stream().map(identityService::getProfile).toList();
    }

    @Transactional
    public UserProfileDto updateUser(Long userId, UpdateProfileRequest request) {
        User user =
                userDao
                        .findById(userId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return identityService.updateProfile(user, request);
    }

    public List<ItemDto> inventory() {
        return catalogService.list(null, null, null, null, null, "name_asc");
    }

    public ItemDto upsertItem(ItemUpsertRequest request) {
        return catalogService.upsert(request);
    }

    public ItemDto updateInventory(String itemId, int quantity) {
        return catalogService.updateQuantity(itemId, quantity);
    }

    public List<OrderSummaryDto> sales(Long customerId, String itemId, Instant from, Instant to) {
        return orderService.adminList(customerId, itemId, from, to);
    }
}
