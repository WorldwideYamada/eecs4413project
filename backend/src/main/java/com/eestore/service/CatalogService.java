package com.eestore.service;

import com.eestore.dao.ItemDao;
import com.eestore.dto.Dtos.ItemDto;
import com.eestore.dto.Dtos.ItemUpsertRequest;
import com.eestore.model.Item;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CatalogService {

    private final ItemDao itemDao;

    public CatalogService(ItemDao itemDao) {
        this.itemDao = itemDao;
    }

    @Transactional(readOnly = true)
    public List<ItemDto> list(
            String category, String brand, String genre, Integer players, String q, String sort) {
        // Lowercase in Java so JPQL never applies LOWER() to bind params (Postgres-safe)
        String categoryFilter = lowerOrNull(category);
        String brandFilter = lowerOrNull(brand);
        String genreFilter = lowerOrNull(genre);
        String query = blankToNull(q) == null ? null : "%" + q.trim().toLowerCase() + "%";

        List<Item> items = itemDao.search(categoryFilter, brandFilter, genreFilter, players, query);
        Comparator<Item> comparator =
                switch (sort == null ? "name_asc" : sort) {
                    case "price_asc" -> Comparator.comparing(Item::getPrice);
                    case "price_desc" -> Comparator.comparing(Item::getPrice).reversed();
                    case "name_desc" -> Comparator.comparing(Item::getName, String.CASE_INSENSITIVE_ORDER)
                            .reversed();
                    case "players_asc" -> Comparator.comparing(Item::getMinPlayers)
                            .thenComparing(Item::getMaxPlayers);
                    default -> Comparator.comparing(Item::getName, String.CASE_INSENSITIVE_ORDER);
                };
        return items.stream().sorted(comparator).map(Mapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ItemDto get(String itemId) {
        return Mapper.toDto(require(itemId));
    }

    @Transactional(readOnly = true)
    public List<String> categories() {
        return itemDao.findDistinctCategories();
    }

    @Transactional(readOnly = true)
    public List<String> brands() {
        return itemDao.findDistinctBrands();
    }

    @Transactional(readOnly = true)
    public List<String> genres() {
        return itemDao.findDistinctGenres();
    }

    @Transactional
    public ItemDto upsert(ItemUpsertRequest request) {
        String itemId = blankToNull(request.itemId());
        String name = blankToNull(request.name());
        if (itemId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Item ID is required");
        }
        if (name == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name is required");
        }
        if (request.price() == null || request.price().signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Price cannot be negative");
        }
        if (request.quantity() == null || request.quantity() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity cannot be negative");
        }

        Item item = itemDao.findById(itemId).orElseGet(Item::new);
        item.setItemId(itemId);
        item.setName(name);
        item.setDescription(request.description());
        item.setCategory(request.category());
        item.setBrand(request.brand());
        item.setGenre(request.genre());
        item.setModel(request.model());
        item.setMinPlayers(request.minPlayers());
        item.setMaxPlayers(request.maxPlayers());
        item.setPlayTimeMinutes(request.playTimeMinutes());
        item.setPrice(request.price());
        item.setQuantity(request.quantity());
        item.setImageUrl(request.imageUrl());
        return Mapper.toDto(itemDao.save(item));
    }

    @Transactional
    public ItemDto updateQuantity(String itemId, int quantity) {
        if (quantity < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity cannot be negative");
        }
        Item item = require(itemId);
        item.setQuantity(quantity);
        return Mapper.toDto(itemDao.save(item));
    }

    Item require(String itemId) {
        return itemDao
                .findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found"));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String lowerOrNull(String value) {
        String trimmed = blankToNull(value);
        return trimmed == null ? null : trimmed.toLowerCase();
    }
}

