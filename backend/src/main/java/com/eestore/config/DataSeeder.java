package com.eestore.config;

import com.eestore.dao.ItemDao;
import com.eestore.dao.UserDao;
import com.eestore.model.Address;
import com.eestore.model.Item;
import com.eestore.model.Role;
import com.eestore.model.User;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedData(ItemDao itemDao, UserDao userDao, PasswordEncoder encoder) {
        return args -> {
            if (itemDao.count() == 0) {
                itemDao.saveAll(
                        List.of(
                                game("bg001", "Catan",
                                        "Trade, build, and settle the island of Catan.",
                                        "Board Game", "Catan Studio", "Strategy", "5th Edition",
                                        3, 4, 90, "59.99", 40,
                                        "/images/bg001.svg"),
                                game("bg002", "Ticket to Ride",
                                        "Collect train cards and claim railway routes across the map.",
                                        "Board Game", "Days of Wonder", "Family", "USA",
                                        2, 5, 60, "49.99", 55,
                                        "/images/bg002.svg"),
                                game("bg003", "Codenames",
                                        "Give one-word clues to help your team guess the right agents.",
                                        "Party Game", "Czech Games", "Party", "Base",
                                        2, 8, 30, "24.99", 80,
                                        "/images/bg003.svg"),
                                game("bg004", "Pandemic",
                                        "Work together to stop global outbreaks before time runs out.",
                                        "Board Game", "Z-Man Games", "Cooperative", "Base",
                                        2, 4, 45, "44.99", 35,
                                        "/images/bg004.svg"),
                                game("bg005", "Azul",
                                        "Draft colorful tiles and pattern your wall for the most points.",
                                        "Board Game", "Next Move", "Abstract", "Base",
                                        2, 4, 40, "39.99", 60,
                                        "/images/bg005.svg"),
                                game("bg006", "Wingspan",
                                        "Attract birds to your wildlife preserves in this engine builder.",
                                        "Board Game", "Stonemaier Games", "Strategy", "Base",
                                        1, 5, 70, "64.99", 28,
                                        "/images/bg006.svg"),
                                game("bg007", "Uno",
                                        "Classic colorful shedding card game for mixed ages.",
                                        "Card Game", "Mattel", "Family", "Standard",
                                        2, 10, 20, "12.99", 100,
                                        "/images/bg007.svg"),
                                game("bg008", "Gloomhaven: Jaws of the Lion",
                                        "Tactical dungeon-crawling campaign for a smaller group.",
                                        "Board Game", "Cephalofair", "Cooperative", "Standalone",
                                        1, 4, 120, "54.99", 8,
                                        "/images/bg008.svg"),
                                game("bg009", "Dixit",
                                        "Tell imaginative clues from dreamlike illustrated cards.",
                                        "Party Game", "Libellud", "Party", "Base",
                                        3, 8, 30, "34.99", 42,
                                        "/images/bg009.svg"),
                                game("bg010", "7 Wonders",
                                        "Draft cards to build your ancient civilization in three ages.",
                                        "Board Game", "Repos Production", "Strategy", "2nd Edition",
                                        3, 7, 30, "49.99", 33,
                                        "/images/bg010.svg")));
            }

            if (!userDao.existsByUsername("admin")) {
                User admin = new User();
                admin.setUsername("admin");
                admin.setPasswordHash(encoder.encode("admin123"));
                admin.setFirstName("Store");
                admin.setLastName("Admin");
                admin.setEmail("admin@tabletopvault.local");
                admin.setRole(Role.ADMIN);
                userDao.save(admin);
            }

            if (!userDao.existsByUsername("alice")) {
                User alice = new User();
                alice.setUsername("alice");
                alice.setPasswordHash(encoder.encode("password"));
                alice.setFirstName("Alice");
                alice.setLastName("Nguyen");
                alice.setEmail("alice@example.com");
                alice.setRole(Role.CUSTOMER);
                alice.setCardNumber("4111111111111111");
                alice.setCardExpiry("12/28");
                alice.setCardCvv("123");

                Address shipping = new Address();
                shipping.setStreet("567 Yonge St");
                shipping.setCity("Toronto");
                shipping.setProvince("ON");
                shipping.setCountry("Canada");
                shipping.setZip("M4Y 1Z2");
                shipping.setPhone("647-123-4567");
                alice.setShippingAddress(shipping);

                Address billing = new Address();
                billing.setStreet("567 Yonge St");
                billing.setCity("Toronto");
                billing.setProvince("ON");
                billing.setCountry("Canada");
                billing.setZip("M4Y 1Z2");
                billing.setPhone("647-123-4567");
                alice.setBillingAddress(billing);

                userDao.save(alice);
            }
        };
    }

    private static Item game(
            String id,
            String name,
            String description,
            String category,
            String brand,
            String genre,
            String model,
            int minPlayers,
            int maxPlayers,
            int playTimeMinutes,
            String price,
            int qty,
            String imageUrl) {
        Item item = new Item();
        item.setItemId(id);
        item.setName(name);
        item.setDescription(description);
        item.setCategory(category);
        item.setBrand(brand);
        item.setGenre(genre);
        item.setModel(model);
        item.setMinPlayers(minPlayers);
        item.setMaxPlayers(maxPlayers);
        item.setPlayTimeMinutes(playTimeMinutes);
        item.setPrice(new BigDecimal(price));
        item.setQuantity(qty);
        item.setImageUrl(imageUrl);
        return item;
    }
}
