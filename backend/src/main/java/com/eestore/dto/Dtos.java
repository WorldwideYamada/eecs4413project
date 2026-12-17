package com.eestore.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    public record AddressDto(
            String street,
            String city,
            String province,
            String country,
            String zip,
            String phone) {}

    public record RegisterRequest(
            String username,
            String password,
            String firstName,
            String lastName,
            String email,
            AddressDto shippingAddress,
            AddressDto billingAddress,
            String cardNumber,
            String cardExpiry,
            String cardCvv) {}

    public record LoginRequest(String username, String password) {}

    public record AuthResponse(String token, UserProfileDto user) {}

    public record UserProfileDto(
            Long id,
            String username,
            String firstName,
            String lastName,
            String email,
            String role,
            AddressDto shippingAddress,
            AddressDto billingAddress,
            String cardNumber,
            String cardExpiry,
            String cardCvv,
            List<OrderSummaryDto> purchaseHistory) {}

    public record UpdateProfileRequest(
            String firstName,
            String lastName,
            String email,
            AddressDto shippingAddress,
            AddressDto billingAddress,
            String cardNumber,
            String cardExpiry,
            String cardCvv) {}

    public record ItemDto(
            String itemId,
            String name,
            String description,
            String category,
            String brand,
            String genre,
            String model,
            Integer minPlayers,
            Integer maxPlayers,
            Integer playTimeMinutes,
            BigDecimal price,
            Integer quantity,
            String imageUrl,
            boolean lowStock) {}

    public record CartItemDto(
            String itemId,
            String name,
            BigDecimal unitPrice,
            Integer quantity,
            Integer available,
            String imageUrl,
            BigDecimal lineTotal) {}

    public record CartDto(List<CartItemDto> items, BigDecimal total) {}

    public record CartMutationRequest(String itemId, Integer quantity) {}

    public record PaymentRequest(
            String cardNumber,
            String cardExpiry,
            String cardCvv,
            BigDecimal amount) {}

    public record PaymentResponse(boolean approved, String message, String paymentRef) {}

    public record CheckoutRequest(
            boolean useSavedInfo,
            AddressDto shippingAddress,
            String cardNumber,
            String cardExpiry,
            String cardCvv) {}

    public record OrderItemDto(
            String itemId,
            String itemName,
            BigDecimal unitPrice,
            Integer quantity) {}

    public record OrderSummaryDto(
            Long id,
            Instant orderDate,
            String status,
            BigDecimal totalAmount,
            String shippingStreet,
            String shippingCity,
            String shippingProvince,
            String shippingCountry,
            String shippingZip,
            String paymentRef,
            Long customerId,
            String customerUsername,
            List<OrderItemDto> items) {}

    public record ItemUpsertRequest(
            String itemId,
            String name,
            String description,
            String category,
            String brand,
            String genre,
            String model,
            Integer minPlayers,
            Integer maxPlayers,
            Integer playTimeMinutes,
            BigDecimal price,
            Integer quantity,
            String imageUrl) {}

    public record InventoryUpdateRequest(Integer quantity) {}

    public record ApiError(String message) {}

    public record ChatRequest(String message) {}

    /** A catalog link the help desk is allowed to offer. Item ids only — never a free-form URL. */
    public record ChatLink(String label, String itemId) {}

    public record ChatReply(String reply, List<String> suggestions, List<ChatLink> links) {
        public ChatReply {
            if (reply == null || reply.isBlank()) {
                reply = "I can help with the catalog and checkout. Pick a question below.";
            }
            suggestions = suggestions == null ? List.of() : List.copyOf(suggestions);
            links = links == null ? List.of() : List.copyOf(links);
        }
    }
}
