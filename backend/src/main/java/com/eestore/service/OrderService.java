package com.eestore.service;

import com.eestore.dao.ItemDao;
import com.eestore.dao.OrderDao;
import com.eestore.dto.Dtos.AddressDto;
import com.eestore.dto.Dtos.CheckoutRequest;
import com.eestore.dto.Dtos.OrderSummaryDto;
import com.eestore.dto.Dtos.PaymentRequest;
import com.eestore.dto.Dtos.PaymentResponse;
import com.eestore.model.Cart;
import com.eestore.model.CartItem;
import com.eestore.model.Item;
import com.eestore.model.OrderItem;
import com.eestore.model.PurchaseOrder;
import com.eestore.model.User;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {

    private final CartService cartService;
    private final PaymentService paymentService;
    private final OrderDao orderDao;
    private final ItemDao itemDao;

    public OrderService(
            CartService cartService,
            PaymentService paymentService,
            OrderDao orderDao,
            ItemDao itemDao) {
        this.cartService = cartService;
        this.paymentService = paymentService;
        this.orderDao = orderDao;
        this.itemDao = itemDao;
    }

    @Transactional
    public OrderSummaryDto checkout(User user, CheckoutRequest request) {
        Cart cart = cartService.requireUserCart(user);
        if (cart.getItems().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart is empty");
        }

        for (CartItem cartItem : cart.getItems()) {
            Item item = cartItem.getItem();
            if (cartItem.getQuantity() > item.getQuantity()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Not enough inventory for " + item.getName() + " (available: " + item.getQuantity() + ")");
            }
        }

        BigDecimal total =
                cart.getItems().stream()
                        .map(ci -> ci.getItem().getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

        String cardNumber;
        String cardExpiry;
        String cardCvv;
        AddressDto shipping;

        if (request.useSavedInfo()) {
            cardNumber = user.getCardNumber();
            cardExpiry = user.getCardExpiry();
            cardCvv = user.getCardCvv();
            shipping = Mapper.toDto(user.getShippingAddress());
        } else {
            cardNumber = request.cardNumber();
            cardExpiry = request.cardExpiry();
            cardCvv = request.cardCvv();
            shipping = request.shippingAddress();
        }

        if (shipping == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Shipping address is required");
        }

        PaymentResponse payment =
                paymentService.process(new PaymentRequest(cardNumber, cardExpiry, cardCvv, total));
        if (!payment.approved()) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, payment.message());
        }

        PurchaseOrder order = new PurchaseOrder();
        order.setCustomer(user);
        order.setOrderDate(Instant.now());
        order.setStatus("PAID");
        order.setTotalAmount(total);
        order.setShippingStreet(shipping.street());
        order.setShippingCity(shipping.city());
        order.setShippingProvince(shipping.province());
        order.setShippingCountry(shipping.country());
        order.setShippingZip(shipping.zip());
        order.setPaymentRef(payment.paymentRef());

        List<OrderItem> orderItems = new ArrayList<>();
        for (CartItem cartItem : new ArrayList<>(cart.getItems())) {
            Item item = cartItem.getItem();
            item.setQuantity(item.getQuantity() - cartItem.getQuantity());
            itemDao.save(item);

            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setItemId(item.getItemId());
            oi.setItemName(item.getName());
            oi.setUnitPrice(item.getPrice());
            oi.setQuantity(cartItem.getQuantity());
            orderItems.add(oi);
        }
        order.setItems(orderItems);
        PurchaseOrder saved = orderDao.save(order);
        cartService.clear(cart);
        return Mapper.toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderSummaryDto> myOrders(User user) {
        return orderDao.findByCustomerOrderByOrderDateDesc(user).stream().map(Mapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderSummaryDto> adminList(Long customerId, String itemId, Instant from, Instant to) {
        List<PurchaseOrder> orders = orderDao.findFiltered(customerId, from, to);
        if (itemId != null && !itemId.isBlank()) {
            String wanted = itemId.trim();
            orders =
                    orders.stream()
                            .filter(
                                    o ->
                                            o.getItems().stream()
                                                    .anyMatch(i -> wanted.equalsIgnoreCase(i.getItemId())))
                            .toList();
        }
        return orders.stream().map(Mapper::toDto).toList();
    }
}
