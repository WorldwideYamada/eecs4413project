package com.eestore.service;

import com.eestore.dto.Dtos.AddressDto;
import com.eestore.dto.Dtos.CartDto;
import com.eestore.dto.Dtos.CartItemDto;
import com.eestore.dto.Dtos.ItemDto;
import com.eestore.dto.Dtos.OrderItemDto;
import com.eestore.dto.Dtos.OrderSummaryDto;
import com.eestore.dto.Dtos.UserProfileDto;
import com.eestore.model.Address;
import com.eestore.model.Cart;
import com.eestore.model.CartItem;
import com.eestore.model.Item;
import com.eestore.model.OrderItem;
import com.eestore.model.PurchaseOrder;
import com.eestore.model.User;
import java.math.BigDecimal;
import java.util.List;

public final class Mapper {
    private Mapper() {}

    public static AddressDto toDto(Address address) {
        if (address == null) {
            return null;
        }
        return new AddressDto(
                address.getStreet(),
                address.getCity(),
                address.getProvince(),
                address.getCountry(),
                address.getZip(),
                address.getPhone());
    }

    public static Address fromDto(AddressDto dto) {
        if (dto == null) {
            return null;
        }
        Address address = new Address();
        apply(address, dto);
        return address;
    }

    public static void apply(Address address, AddressDto dto) {
        address.setStreet(dto.street());
        address.setCity(dto.city());
        address.setProvince(dto.province());
        address.setCountry(dto.country());
        address.setZip(dto.zip());
        address.setPhone(dto.phone());
    }

    public static ItemDto toDto(Item item) {
        return new ItemDto(
                item.getItemId(),
                item.getName(),
                item.getDescription(),
                item.getCategory(),
                item.getBrand(),
                item.getGenre(),
                item.getModel(),
                item.getMinPlayers(),
                item.getMaxPlayers(),
                item.getPlayTimeMinutes(),
                item.getPrice(),
                item.getQuantity(),
                item.getImageUrl(),
                item.getQuantity() <= 10);
    }

    public static CartItemDto toDto(CartItem cartItem) {
        Item item = cartItem.getItem();
        BigDecimal line =
                item.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
        return new CartItemDto(
                item.getItemId(),
                item.getName(),
                item.getPrice(),
                cartItem.getQuantity(),
                item.getQuantity(),
                item.getImageUrl(),
                line);
    }

    public static CartDto toDto(Cart cart) {
        List<CartItemDto> items = cart.getItems().stream().map(Mapper::toDto).toList();
        BigDecimal total =
                items.stream().map(CartItemDto::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartDto(items, total);
    }

    public static OrderItemDto toDto(OrderItem item) {
        return new OrderItemDto(item.getItemId(), item.getItemName(), item.getUnitPrice(), item.getQuantity());
    }

    public static OrderSummaryDto toDto(PurchaseOrder order) {
        return new OrderSummaryDto(
                order.getId(),
                order.getOrderDate(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getShippingStreet(),
                order.getShippingCity(),
                order.getShippingProvince(),
                order.getShippingCountry(),
                order.getShippingZip(),
                order.getPaymentRef(),
                order.getCustomer().getId(),
                order.getCustomer().getUsername(),
                order.getItems().stream().map(Mapper::toDto).toList());
    }

    public static UserProfileDto toProfile(User user, List<OrderSummaryDto> history) {
        return new UserProfileDto(
                user.getId(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRole().name(),
                toDto(user.getShippingAddress()),
                toDto(user.getBillingAddress()),
                user.getCardNumber(),
                user.getCardExpiry(),
                user.getCardCvv(),
                history);
    }
}
