package com.eestore.controller;

import com.eestore.dto.Dtos.ItemDto;
import com.eestore.service.CatalogService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/catalog")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/items")
    public List<ItemDto> list(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) Integer players,
            @RequestParam(required = false) String q,
            @RequestParam(required = false, defaultValue = "name_asc") String sort) {
        return catalogService.list(category, brand, genre, players, q, sort);
    }

    @GetMapping("/items/{itemId}")
    public ItemDto get(@PathVariable String itemId) {
        return catalogService.get(itemId);
    }

    @GetMapping("/meta")
    public Map<String, List<String>> meta() {
        return Map.of(
                "categories", catalogService.categories(),
                "brands", catalogService.brands(),
                "genres", catalogService.genres());
    }
}
