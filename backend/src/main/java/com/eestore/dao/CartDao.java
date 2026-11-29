package com.eestore.dao;

import com.eestore.model.Cart;
import com.eestore.model.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CartDao extends JpaRepository<Cart, Long> {
    Optional<Cart> findByUser(User user);
    Optional<Cart> findByGuestKey(String guestKey);
}
