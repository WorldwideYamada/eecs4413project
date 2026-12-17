package com.eestore.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.eestore.dto.Dtos.ChatLink;
import com.eestore.dto.Dtos.ChatReply;
import com.eestore.dto.Dtos.ItemDto;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Answers must come from the catalog fixture or a known store rule — never a guessed fact. */
class ChatServiceTest {

    @Test
    void starterPromptsStayOnKnownFacts() {
        List<String> prompts = new ArrayList<>(ChatService.STARTERS);
        prompts.add("What's the most expensive game?");
        prompts.add("Which games are almost gone?");
        prompts.add("How does shipping work?");
        prompts.add("How do I create an account?");
        prompts.add("Is Gloomhaven in stock?");
        prompts.add("How long is Pandemic?");
        prompts.add("What are the rules for Catan?");
        prompts.add("What's in stock?");

        for (String prompt : prompts) {
            ChatReply reply = ChatService.answer(prompt, catalog());
            assertFalse(reply.reply().startsWith("I can help with the games we sell"), prompt + " -> " + reply.reply());
            assertFalse(reply.reply().contains("I don't see that"), prompt + " -> " + reply.reply());
            for (String follow : reply.suggestions()) {
                ChatReply next = ChatService.answer(follow, catalog());
                assertFalse(next.reply().startsWith("I can help with the games we sell"), follow + " -> " + next.reply());
                assertFalse(next.reply().contains("I don't see that"), follow + " -> " + next.reply());
            }
        }
    }

    @Test
    void pricesAndStockComeFromTheListing() {
        String wingspan = reply("How much is Wingspan?");
        assertTrue(wingspan.contains("Wingspan is $64.99."), wingspan);
        assertFalse(wingspan.contains("59.99"), wingspan);
        assertFalse(wingspan.contains("12.99"), wingspan);

        String cheap = reply("What's the cheapest game?");
        assertTrue(cheap.contains("Cheapest game: Uno — $12.99"), cheap);
        assertFalse(cheap.contains("Wingspan"), cheap);

        String dear = reply("What's the most expensive game?");
        assertTrue(dear.contains("Most expensive game: Wingspan — $64.99"), dear);
        assertFalse(dear.contains("Uno"), dear);

        String stock = reply("Is Gloomhaven in stock?");
        assertTrue(stock.contains("8 left (almost gone)"), stock);

        String time = reply("How long is Pandemic?");
        assertTrue(time.contains("Pandemic takes about 45 minutes."), time);
    }

    @Test
    void filtersDoNotIncludeGamesOutsideTheFilter() {
        String two = reply("Games for 2 players");
        assertTrue(two.contains("Ticket to Ride"), two);
        assertTrue(two.contains("Wingspan"), two);
        assertFalse(two.contains("Catan"), two);
        assertFalse(two.contains("Dixit"), two);

        String party = reply("Party games");
        assertTrue(party.contains("Codenames"), party);
        assertTrue(party.contains("Dixit"), party);
        assertFalse(party.contains("Uno"), party);
        assertFalse(party.contains("Catan"), party);

        String boards = reply("What board games do you sell?");
        assertTrue(boards.contains("7 games match"), boards);
        assertTrue(boards.contains("Catan"), boards);
        assertFalse(boards.contains("Uno"), boards);
        assertFalse(boards.contains("Codenames"), boards);

        String minutes = reply("games under 30 minutes");
        assertTrue(minutes.contains("Uno"), minutes);
        assertFalse(minutes.contains("Codenames"), minutes);

        String coop = reply("co-op games");
        assertTrue(coop.contains("Pandemic"), coop);
        assertTrue(coop.contains("Gloomhaven"), coop);
        assertFalse(coop.contains("Catan"), coop);

        String low = reply("Which games are almost gone?");
        assertTrue(low.contains("Gloomhaven"), low);
        assertFalse(low.contains("Wingspan"), low);
    }

    @Test
    void unknownTitlesAreNotGivenPrices() {
        String monopoly = reply("How much is Monopoly?");
        assertTrue(monopoly.contains("I don't see that in the catalog"), monopoly);
        assertFalse(monopoly.contains("$"), monopoly);

        String missing = reply("Do you have Monopoly?");
        assertTrue(missing.contains("I don't see that in the catalog"), missing);
        assertFalse(missing.contains("$"), missing);

        String weather = reply("What is the weather in Toronto?");
        assertTrue(weather.startsWith("I can help with the games we sell"), weather);
        assertFalse(weather.contains("$"), weather);

        String fragment = reply("cat");
        assertFalse(fragment.contains("Catan"), fragment);
        assertFalse(fragment.contains("$"), fragment);
    }

    @Test
    void storeRulesMatchTheImplementation() {
        String checkout = reply("How does checkout work?");
        assertTrue(checkout.contains("every 3rd payment attempt"), checkout);
        assertTrue(checkout.contains("Credit Card Authorization Failed."), checkout);
        assertTrue(checkout.contains("not a real bank check"), checkout);
        assertTrue(checkout.contains("does not change stock"), checkout);

        String shipping = reply("How much does shipping cost?");
        assertTrue(shipping.contains("No separate shipping fee is added."), shipping);
        assertFalse(shipping.contains("I don't see that"), shipping);

        assertTrue(reply("Can I return a game?").contains("no return or refund flow"));
        assertTrue(reply("Where are you located?").contains("online only"));
        assertTrue(reply("How do I create an account?").contains("alice / password"));
        assertTrue(reply("What is the admin password?").contains("admin / admin123"));
        assertFalse(reply("How do I sign out?").contains("admin123"));
        assertTrue(reply("How do I filter the catalog?").contains("Find a game"));
    }

    @Test
    void namedGamesUseOnlyThatListing() {
        String seven = reply("how much is seven wonders?");
        assertTrue(seven.contains("7 Wonders is $49.99."), seven);

        String fit = reply("Is Wingspan good for 5 players?");
        assertTrue(fit.contains("Wingspan allows 5 players."), fit);

        String unfit = reply("Can 8 people play Wingspan?");
        assertTrue(unfit.contains("Wingspan does not allow 8 players."), unfit);

        String rules = reply("How do you play Catan?");
        assertTrue(rules.contains("I don't have full rules, only the store description."), rules);
        assertTrue(rules.contains("Trade, build, and settle the island of Catan."), rules);

        String cheaper = reply("Which is cheaper, Catan or Azul?");
        assertTrue(cheaper.contains("Azul is cheaper at $39.99."), cheaper);
        assertTrue(cheaper.contains("Catan is $59.99."), cheaper);

        String birds = reply("Do you have a game about birds?");
        assertTrue(birds.contains("Wingspan"), birds);
        assertTrue(birds.contains("These listings mention"), birds);
    }

    @Test
    void catalogWideAnswersStayLiteral() {
        ChatReply all = ChatService.answer("What games do you sell?", catalog());
        assertTrue(all.reply().contains("10 games:"), all.reply());
        assertEquals(10, all.links().size());
        assertTrue(all.links().stream().map(ChatLink::itemId).anyMatch("bg006"::equals));

        String stock = reply("What's in stock?");
        assertTrue(stock.contains("All 10 games are in stock."), stock);
        assertTrue(stock.contains("Gloomhaven"), stock);

        assertTrue(reply("Is anything sold out?").contains("Nothing is sold out right now."));
        assertTrue(reply("Recommend a party game").contains("I don't rank games."));
        assertTrue(reply("Recommend a party game").contains("Codenames"));
        assertTrue(reply("What ages is this for?").contains("Age ratings are not stored."));
        assertTrue(reply("Do you have a wishlist?").contains("isn't on the site"));
        assertTrue(reply("hello").startsWith("Hello"));
        assertTrue(reply("who are you").contains("help desk"));
        assertTrue(reply("   ").contains("Ask a question"));
    }

    @Test
    void ambiguousNumbersAreNotGuessed() {
        String between = reply("games between 2 and 4 players");
        assertTrue(between.contains("one player count at a time"), between);
        assertFalse(between.contains("$"), between);

        String around = reply("games around 30 dollars");
        assertTrue(around.contains("don't match approximate"), around);
        assertFalse(around.contains("Uno"), around);
    }

    @Test
    void emptyOrMissingCatalogDoesNotInventStock() {
        assertTrue(ChatService.answer("What games do you sell?", List.of()).reply().contains("catalog is empty"));
        assertTrue(ChatService.answer("How does checkout work?", List.of()).reply().contains("every 3rd payment attempt"));
        assertTrue(ChatService.answer("hello", null).reply().contains("couldn't read the catalog"));
    }

    @Test
    void priceTiesAndMissingNumbersAreReported() {
        ItemDto alpha = game("a1", "Alpha", "First", "Board Game", "Pub", "Strategy", "Base", 2, 4, 30, "10.00", 12);
        ItemDto beta = game("b1", "Beta", "Second", "Board Game", "Pub", "Strategy", "Base", 2, 4, 30, "10.00", 12);
        ItemDto gamma = game("c1", "Gamma", "Third", "Board Game", "Pub", "Family", "Base", 2, 4, 30, "20.00", 12);
        String tied = ChatService.answer("What's the cheapest game?", List.of(alpha, beta, gamma)).reply();
        assertTrue(tied.contains("tied at $10.00"), tied);
        assertTrue(tied.contains("Alpha"), tied);
        assertTrue(tied.contains("Beta"), tied);
        assertFalse(tied.contains("Gamma"), tied);

        ItemDto broken = new ItemDto(
                "x1", "Broken", "No numbers", "Board Game", "Pub", "Strategy", "Base",
                2, 4, null, null, null, "", false);
        String price = ChatService.answer("How much is Broken?", List.of(broken)).reply();
        assertTrue(price.contains("price not listed"), price);
        String stock = ChatService.answer("Is Broken in stock?", List.of(broken)).reply();
        assertTrue(stock.contains("stock not listed"), stock);
    }

    private static String reply(String message) {
        return ChatService.answer(message, catalog()).reply();
    }

    private static List<ItemDto> catalog() {
        return List.of(
                game("bg001", "Catan", "Trade, build, and settle the island of Catan.",
                        "Board Game", "Catan Studio", "Strategy", "5th Edition", 3, 4, 90, "59.99", 40),
                game("bg002", "Ticket to Ride", "Collect train cards and claim railway routes across the map.",
                        "Board Game", "Days of Wonder", "Family", "USA", 2, 5, 60, "49.99", 55),
                game("bg003", "Codenames", "Give one-word clues to help your team guess the right agents.",
                        "Party Game", "Czech Games", "Party", "Base", 2, 8, 30, "24.99", 80),
                game("bg004", "Pandemic", "Work together to stop global outbreaks before time runs out.",
                        "Board Game", "Z-Man Games", "Cooperative", "Base", 2, 4, 45, "44.99", 35),
                game("bg005", "Azul", "Draft colorful tiles and pattern your wall for the most points.",
                        "Board Game", "Next Move", "Abstract", "Base", 2, 4, 40, "39.99", 60),
                game("bg006", "Wingspan", "Attract birds to your wildlife preserves in this engine builder.",
                        "Board Game", "Stonemaier Games", "Strategy", "Base", 1, 5, 70, "64.99", 28),
                game("bg007", "Uno", "Classic colorful shedding card game for mixed ages.",
                        "Card Game", "Mattel", "Family", "Standard", 2, 10, 20, "12.99", 100),
                game("bg008", "Gloomhaven: Jaws of the Lion", "Tactical dungeon-crawling campaign for a smaller group.",
                        "Board Game", "Cephalofair", "Cooperative", "Standalone", 1, 4, 120, "54.99", 8),
                game("bg009", "Dixit", "Tell imaginative clues from dreamlike illustrated cards.",
                        "Party Game", "Libellud", "Party", "Base", 3, 8, 30, "34.99", 42),
                game("bg010", "7 Wonders", "Draft cards to build your ancient civilization in three ages.",
                        "Board Game", "Repos Production", "Strategy", "2nd Edition", 3, 7, 30, "49.99", 33));
    }

    private static ItemDto game(
            String id, String name, String description, String category, String brand, String genre,
            String model, int min, int max, int minutes, String price, int qty) {
        return new ItemDto(
                id, name, description, category, brand, genre, model, min, max, minutes,
                new BigDecimal(price), qty, "/images/" + id + ".svg", qty > 0 && qty <= 10);
    }
}
