package com.eestore.dao;

import com.eestore.model.PurchaseOrder;
import com.eestore.model.User;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderDao extends JpaRepository<PurchaseOrder, Long> {

    List<PurchaseOrder> findByCustomerOrderByOrderDateDesc(User customer);

    @Query("""
            SELECT o FROM PurchaseOrder o
            WHERE (:customerId IS NULL OR o.customer.id = :customerId)
              AND (cast(:fromDate as timestamp) IS NULL OR o.orderDate >= :fromDate)
              AND (cast(:toDate as timestamp) IS NULL OR o.orderDate <= :toDate)
            ORDER BY o.orderDate DESC
            """)
    List<PurchaseOrder> findFiltered(
            @Param("customerId") Long customerId,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate);

    @Query("""
            SELECT o FROM PurchaseOrder o
            JOIN o.items i
            WHERE (:itemId IS NULL OR i.itemId = :itemId)
            ORDER BY o.orderDate DESC
            """)
    List<PurchaseOrder> findByItemId(@Param("itemId") String itemId);
}
