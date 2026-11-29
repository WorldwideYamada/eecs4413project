package com.eestore.service;

import com.eestore.dao.OrderDao;
import com.eestore.dao.UserDao;
import com.eestore.dto.Dtos.AuthResponse;
import com.eestore.dto.Dtos.LoginRequest;
import com.eestore.dto.Dtos.RegisterRequest;
import com.eestore.dto.Dtos.UpdateProfileRequest;
import com.eestore.dto.Dtos.UserProfileDto;
import com.eestore.model.Role;
import com.eestore.model.User;
import com.eestore.security.TokenStore;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class IdentityService {

    private final UserDao userDao;
    private final OrderDao orderDao;
    private final PasswordEncoder passwordEncoder;
    private final TokenStore tokenStore;
    private final CartService cartService;

    public IdentityService(
            UserDao userDao,
            OrderDao orderDao,
            PasswordEncoder passwordEncoder,
            TokenStore tokenStore,
            CartService cartService) {
        this.userDao = userDao;
        this.orderDao = orderDao;
        this.passwordEncoder = passwordEncoder;
        this.tokenStore = tokenStore;
        this.cartService = cartService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request, String guestKey) {
        if (request.username() == null || request.username().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username is required");
        }
        if (request.password() == null || request.password().length() < 4) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 4 characters");
        }
        if (userDao.existsByUsername(request.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
        }

        User user = new User();
        user.setUsername(request.username().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setEmail(request.email());
        user.setRole(Role.CUSTOMER);
        user.setShippingAddress(Mapper.fromDto(request.shippingAddress()));
        user.setBillingAddress(Mapper.fromDto(request.billingAddress()));
        user.setCardNumber(request.cardNumber());
        user.setCardExpiry(request.cardExpiry());
        user.setCardCvv(request.cardCvv());
        userDao.save(user);

        if (guestKey != null && !guestKey.isBlank()) {
            cartService.mergeGuestCart(guestKey, user);
        }

        return new AuthResponse(tokenStore.issue(user.getId()), profile(user));
    }

    @Transactional
    public AuthResponse login(LoginRequest request, String guestKey) {
        User user =
                userDao
                        .findByUsername(request.username())
                        .orElseThrow(
                                () ->
                                        new ResponseStatusException(
                                                HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        if (guestKey != null && !guestKey.isBlank()) {
            cartService.mergeGuestCart(guestKey, user);
        }
        return new AuthResponse(tokenStore.issue(user.getId()), profile(user));
    }

    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            tokenStore.revoke(token);
        }
    }

    @Transactional(readOnly = true)
    public UserProfileDto getProfile(User user) {
        return profile(user);
    }

    @Transactional
    public UserProfileDto updateProfile(User user, UpdateProfileRequest request) {
        User managed =
                userDao
                        .findById(user.getId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        managed.setFirstName(request.firstName());
        managed.setLastName(request.lastName());
        managed.setEmail(request.email());
        managed.setCardNumber(request.cardNumber());
        managed.setCardExpiry(request.cardExpiry());
        managed.setCardCvv(request.cardCvv());

        if (request.shippingAddress() != null) {
            if (managed.getShippingAddress() == null) {
                managed.setShippingAddress(Mapper.fromDto(request.shippingAddress()));
            } else {
                Mapper.apply(managed.getShippingAddress(), request.shippingAddress());
            }
        }
        if (request.billingAddress() != null) {
            if (managed.getBillingAddress() == null) {
                managed.setBillingAddress(Mapper.fromDto(request.billingAddress()));
            } else {
                Mapper.apply(managed.getBillingAddress(), request.billingAddress());
            }
        }
        return profile(userDao.save(managed));
    }

    private UserProfileDto profile(User user) {
        var history =
                orderDao.findByCustomerOrderByOrderDateDesc(user).stream().map(Mapper::toDto).toList();
        return Mapper.toProfile(user, history);
    }
}
