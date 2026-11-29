package com.eestore.service;

import com.eestore.dao.CartDao;
import com.eestore.dao.ItemDao;
import com.eestore.dto.Dtos.CartDto;
import com.eestore.model.Cart;
import com.eestore.model.CartItem;
import com.eestore.model.Item;
import com.eestore.model.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CartService {

    public record CartResult(CartDto cart, String guestKey) {}

    private final CartDao cartDao;
    private final ItemDao itemDao;

    public CartService(CartDao cartDao, ItemDao itemDao) {
        this.cartDao = cartDao;
        this.itemDao = itemDao;
    }

    @Transactional
    public CartResult getCart(User user, String guestKey) {
        Cart cart = resolveCart(user, guestKey, true);
        return new CartResult(Mapper.toDto(cart), cart.getGuestKey());
    }

    @Transactional
    public CartResult addItem(User user, String guestKey, String itemId, int quantity) {
        if (quantity <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be positive");
        }
        Cart cart = resolveCart(user, guestKey, true);
        Item item =
                itemDao
                        .findById(itemId)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found"));

        Optional<CartItem> existing =
                cart.getItems().stream().filter(ci -> ci.getItem().getItemId().equals(itemId)).findFirst();
        int newQty = existing.map(ci -> ci.getQuantity() + quantity).orElse(quantity);
        if (newQty > item.getQuantity()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Not enough inventory for " + item.getName());
        }
        if (existing.isPresent()) {
            existing.get().setQuantity(newQty);
        } else {
            CartItem cartItem = new CartItem();
            cartItem.setCart(cart);
            cartItem.setItem(item);
            cartItem.setQuantity(quantity);
            cart.getItems().add(cartItem);
        }
        Cart saved = cartDao.save(cart);
        return new CartResult(Mapper.toDto(saved), saved.getGuestKey());
    }

    @Transactional
    public CartResult updateItem(User user, String guestKey, String itemId, int quantity) {
        Cart cart = resolveCart(user, guestKey, true);
        CartItem cartItem =
                cart.getItems().stream()
                        .filter(ci -> ci.getItem().getItemId().equals(itemId))
                        .findFirst()
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart item not found"));
        if (quantity <= 0) {
            cart.getItems().remove(cartItem);
        } else {
            if (quantity > cartItem.getItem().getQuantity()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Not enough inventory for " + cartItem.getItem().getName());
            }
            cartItem.setQuantity(quantity);
        }
        Cart saved = cartDao.save(cart);
        return new CartResult(Mapper.toDto(saved), saved.getGuestKey());
    }

    @Transactional
    public CartResult removeItem(User user, String guestKey, String itemId) {
        return updateItem(user, guestKey, itemId, 0);
    }

    @Transactional
    public void clear(Cart cart) {
        cart.getItems().clear();
        cartDao.save(cart);
    }

    @Transactional
    public void mergeGuestCart(String guestKey, User user) {
        Optional<Cart> guestCart = cartDao.findByGuestKey(guestKey);
        if (guestCart.isEmpty()) {
            return;
        }
        Cart userCart = resolveCart(user, null, true);
        for (CartItem guestItem : guestCart.get().getItems()) {
            Optional<CartItem> existing =
                    userCart.getItems().stream()
                            .filter(ci -> ci.getItem().getItemId().equals(guestItem.getItem().getItemId()))
                            .findFirst();
            if (existing.isPresent()) {
                existing.get().setQuantity(existing.get().getQuantity() + guestItem.getQuantity());
            } else {
                CartItem copy = new CartItem();
                copy.setCart(userCart);
                copy.setItem(guestItem.getItem());
                copy.setQuantity(guestItem.getQuantity());
                userCart.getItems().add(copy);
            }
        }
        cartDao.save(userCart);
        cartDao.delete(guestCart.get());
    }

    @Transactional
    public Cart requireUserCart(User user) {
        return resolveCart(user, null, true);
    }

    private Cart resolveCart(User user, String guestKey, boolean create) {
        if (user != null) {
            return cartDao
                    .findByUser(user)
                    .orElseGet(
                            () -> {
                                if (!create) {
                                    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart not found");
                                }
                                Cart cart = new Cart();
                                cart.setUser(user);
                                return cartDao.save(cart);
                            });
        }

        String key = (guestKey == null || guestKey.isBlank()) ? UUID.randomUUID().toString() : guestKey;
        return cartDao
                .findByGuestKey(key)
                .orElseGet(
                        () -> {
                            if (!create) {
                                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart not found");
                            }
                            Cart cart = new Cart();
                            cart.setGuestKey(key);
                            return cartDao.save(cart);
                        });
    }
}
