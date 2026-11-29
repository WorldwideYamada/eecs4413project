package com.eestore.dao;

import com.eestore.model.Item;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * DAO for catalog items (Spring Data repository fulfilling the required DAO pattern).
 * Filter string params are expected already lowercased from the service layer
 * (avoids Postgres LOWER(bytea) bind issues).
 */
public interface ItemDao extends JpaRepository<Item, String> {

    @Query("""
            SELECT i FROM Item i
            WHERE (:category IS NULL OR LOWER(i.category) = :category)
              AND (:brand IS NULL OR LOWER(i.brand) = :brand)
              AND (:genre IS NULL OR LOWER(i.genre) = :genre)
              AND (:players IS NULL OR (i.minPlayers <= :players AND i.maxPlayers >= :players))
              AND (
                   :q IS NULL OR
                   LOWER(i.name) LIKE :q OR
                   LOWER(i.description) LIKE :q OR
                   LOWER(i.brand) LIKE :q OR
                   LOWER(i.category) LIKE :q OR
                   LOWER(i.genre) LIKE :q OR
                   LOWER(COALESCE(i.model, '')) LIKE :q
              )
            """)
    List<Item> search(
            @Param("category") String category,
            @Param("brand") String brand,
            @Param("genre") String genre,
            @Param("players") Integer players,
            @Param("q") String q);

    @Query("SELECT DISTINCT i.category FROM Item i ORDER BY i.category")
    List<String> findDistinctCategories();

    @Query("SELECT DISTINCT i.brand FROM Item i ORDER BY i.brand")
    List<String> findDistinctBrands();

    @Query("SELECT DISTINCT i.genre FROM Item i ORDER BY i.genre")
    List<String> findDistinctGenres();

    Optional<Item> findByItemId(String itemId);
}
