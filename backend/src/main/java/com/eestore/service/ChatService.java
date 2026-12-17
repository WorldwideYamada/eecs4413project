package com.eestore.service;

import com.eestore.dto.Dtos.ChatLink;
import com.eestore.dto.Dtos.ChatReply;
import com.eestore.dto.Dtos.ItemDto;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Answers from the live catalog or from checkout rules in this codebase.
 * Anything else gets a fixed reply, so the demo cannot invent a price or a policy.
 */
@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    public static final List<String> STARTERS = List.of(
            "What games do you sell?",
            "What's the cheapest game?",
            "Games for 2 players",
            "Party games",
            "How much is Wingspan?",
            "How does checkout work?");

    private static final String OUT_OF_SCOPE =
            "I can help with the games we sell, prices, stock, play time, shipping, the cart, checkout, and accounts. Pick a question below if you like.";
    private static final String NOT_IN_CATALOG =
            "I don't see that in the catalog, so I don't have a price or stock count for it.";
    private static final String NO_RULES = "I don't have full rules, only the store description.";
    private static final String NO_RANK = "I don't rank games.";
    private static final String SHIPPING =
            "Checkout collects a shipping address (street, city, province, country, postal code). You can use the address on your account or enter a different one for that order. The total is the sum of the item prices. No separate shipping fee is added. Delivery times are not listed.";
    private static final String CHECKOUT =
            "Checkout is the button on the Cart page. You must be signed in (guests can still fill a cart). Use the card and shipping address saved on the account, or uncheck that option and enter temporary ones. If the quantity is higher than stock, checkout is rejected and the game is named. Any non-empty card number is accepted by the form; it is not a real bank check. The demo payment service declines every 3rd payment attempt the server receives and shows “Credit Card Authorization Failed.” Submit again or leave checkout. A decline keeps the cart and does not change stock. An approved payment shows an order summary, clears the cart, and reduces stock.";
    private static final String ACCOUNT =
            "Register is in the top bar. It asks for a username, password, first and last name, email, shipping address, billing address, and a card. Sign in is in the top bar. You need an account to check out. Browsing and the cart work without one. There is no password reset. Demo customer: alice / password. Demo admin: admin / admin123, then Admin in the top bar.";

    private static final Set<String> STOP = Set.of(
            "a", "an", "the", "of", "for", "to", "and", "or", "game", "games", "do", "you", "have",
            "sell", "what", "is", "are", "me", "please", "store", "about", "with", "from", "can", "i",
            "my", "your", "we", "it", "this", "that", "there", "any", "some", "show", "tell", "looking",
            "find", "search", "something", "like", "want", "need", "get", "buy", "our", "us", "on", "in",
            "at", "by", "how", "does", "did", "who", "where", "when", "why", "which", "just", "really",
            "very", "good", "best", "play", "playing", "played", "not", "see", "carry", "stock", "price",
            "cost", "much", "many", "long", "will", "would", "could", "should", "here", "into");

    private static final Pattern BOUND = Pattern.compile(
            "\\b(under|below|less than|cheaper than|over|above|more than|greater than)\\s+(\\d{1,4})(?!\\s+players?)(?:\\s+(dollars|dollar|minutes|minute|mins|min))?\\b");
    private static final Pattern BETWEEN = Pattern.compile(
            "\\bbetween\\s+(\\d{1,4})\\s+and\\s+(\\d{1,4})(?!\\s+players?)(?:\\s+(dollars|dollar|minutes|minute|mins|min))?\\b");
    private static final Pattern PLAYERS = Pattern.compile("\\b(\\d{1,2})\\s+(?:players?|people|persons?)\\b");
    private static final Pattern FOR_N = Pattern.compile("\\bfor\\s+(\\d{1,2})\\b");

    private final CatalogService catalogService;

    public ChatService(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    public ChatReply reply(String message) {
        try {
            return answer(message, catalogService.list(null, null, null, null, null, "name_asc"));
        } catch (RuntimeException ex) {
            log.warn("Chat catalog lookup failed", ex);
            return unavailable();
        }
    }

    static ChatReply answer(String message, List<ItemDto> items) {
        if (items == null) {
            return unavailable();
        }
        String q = norm(clip(message));
        if (q.isBlank()) {
            return say("Ask a question, or pick one below.");
        }

        List<ItemDto> catalog = items.stream().filter(java.util.Objects::nonNull).toList();
        List<ItemDto> named = findProducts(q, catalog);
        if (!named.isEmpty()) {
            return aboutProducts(q, named);
        }
        if (catalog.isEmpty()) {
            String policy = policy(q);
            return say(policy != null ? policy : "The catalog is empty right now.");
        }
        if (fuzzyPlayers(q)) {
            return say("I filter one player count at a time. Try “games for 4 players”, or name a game.");
        }
        if (Pattern.compile("\\b(?:around|about)\\s+\\d+").matcher(q).find()) {
            return say("I don't match approximate numbers. Try under, over, or between, or an exact player count such as “games for 4 players”.");
        }

        boolean noRank = has(q, "recommend", "recommendation", "favorite", "favourite", "best game", "the best", "should i");
        ChatReply filtered = catalogReply(noRank ? NO_RANK + " " : "", q, catalog);
        if (filtered != null) {
            return filtered;
        }
        if (noRank) {
            return say(NO_RANK + " Ask for a player count, a genre, a price, or a game name.");
        }
        if (has(q, "what do you sell", "what games", "which games", "what do you have", "full catalog", "list games", "show games", "everything you sell", "game list")) {
            return say(catalog.size() + " games:\n" + bullets(catalog), catalog.get(0), links(catalog));
        }

        String policy = policy(q);
        if (policy != null) {
            return say(policy);
        }
        if (asksPrice(q) || asksStock(q) || asksTime(q) || has(q, "player", "players")) {
            return say(contentWords(q).isEmpty() ? missingPrompt(q) : NOT_IN_CATALOG);
        }
        if (has(q, "who are you", "what are you", "your name", "are you a bot", "are you ai", "are you an ai")) {
            return say("I'm the Tabletop Vault help desk. Ask me about a game, the cart, or checkout.");
        }
        if (q.matches("hi|hello|hey|hiya|howdy|yo|good morning|good afternoon|good evening|hey there|hi there|hello there")) {
            return say("Hello. Ask about a game, or pick a question below.");
        }
        if (q.matches("thanks|thank you|ty|thank you very much")) {
            return say("You're welcome. Ask another question whenever you want.");
        }
        if (q.equals("help") || has(q, "what can you do", "what can you answer", "how can you help")) {
            return say("I can help with prices, stock, player counts, play time, the cart, checkout, shipping, and accounts.");
        }

        ChatReply mentioned = keywordReply(q, catalog);
        return mentioned != null ? mentioned : say(OUT_OF_SCOPE);
    }

    private static ChatReply aboutProducts(String q, List<ItemDto> products) {
        StringBuilder sb = new StringBuilder();
        if (products.size() >= 2 && has(q, "cheaper", "cheapest", "more expensive", "higher price")) {
            sb.append(comparePrices(products));
        } else if (products.size() == 1 && facetCount(q) == 1) {
            ItemDto item = products.get(0);
            if (asksPrice(q)) sb.append(item.name()).append(" is ").append(money(item.price())).append(".");
            else if (asksStock(q)) sb.append(item.name()).append(": ").append(stockText(item)).append(".");
            else if (has(q, "player", "players", "how many people")) sb.append(item.name()).append(" plays ").append(playerRange(item)).append(".");
            else sb.append(timeSentence(item));
        } else {
            for (int i = 0; i < products.size(); i++) {
                if (i > 0) sb.append("\n\n");
                sb.append(summary(products.get(i)));
            }
        }
        Integer count = playerCount(withoutNames(q, products));
        if (count != null) {
            sb.append("\n");
            for (ItemDto item : products) sb.append(fit(item, count)).append(" ");
        }
        if (has(q, "how do you play", "how to play", "rules", "rulebook")
                || (has(q, "how does") && has(q, "work") && !has(q, "checkout", "shipping", "payment", "cart"))) {
            sb.append("\n").append(NO_RULES);
        }
        return say(sb.toString().trim(), products.get(0), links(products));
    }

    private static String comparePrices(List<ItemDto> products) {
        List<ItemDto> priced = products.stream().filter(i -> i.price() != null).sorted(Comparator.comparing(ItemDto::price)).toList();
        if (priced.size() < products.size()) return "I can't compare them because a price is missing.";
        if (priced.get(0).price().compareTo(priced.get(priced.size() - 1).price()) == 0) {
            return "They are the same price, " + money(priced.get(0).price()) + ".";
        }
        StringBuilder sb = new StringBuilder(priced.get(0).name() + " is cheaper at " + money(priced.get(0).price()) + ".");
        for (int i = 1; i < priced.size(); i++) {
            sb.append(" ").append(priced.get(i).name()).append(" is ").append(money(priced.get(i).price())).append(".");
        }
        return sb.toString();
    }

    /** Null when the question is not a catalog filter, stock check, or price extreme. */
    private static ChatReply catalogReply(String preface, String q, List<ItemDto> catalog) {
        Integer players = playerCount(q);
        List<String> categories = matchingLabels(catalog, ItemDto::category, q);
        List<String> genres = matchingLabels(catalog, ItemDto::genre, q);
        List<String> brands = catalog.stream().map(ItemDto::brand).filter(b -> b != null && mentionsBrand(q, b)).distinct().toList();
        Bounds bounds = bounds(q);
        int stock = stockMode(q);
        int extreme = extreme(q);
        boolean active = players != null || !categories.isEmpty() || !genres.isEmpty() || !brands.isEmpty()
                || bounds.any() || stock != 0 || extreme != 0;
        if (!active) return null;

        List<ItemDto> matched = catalog.stream()
                .filter(i -> fits(i, players, categories, genres, brands, bounds))
                .sorted(byName())
                .toList();
        if (stock == 1) matched = matched.stream().filter(ChatService::inStock).toList();
        if (stock == 2) matched = matched.stream().filter(i -> i.quantity() != null && i.quantity() == 0).toList();
        if (stock == 3) matched = matched.stream().filter(ChatService::almostGone).toList();

        if (extreme != 0) return extremeReply(preface, extreme, matched);
        if (matched.isEmpty()) {
            if (stock == 3) return say(preface + "Nothing is almost gone right now (that mark is 10 or fewer left).");
            if (stock == 2) return say(preface + "Nothing is sold out right now.");
            return say(preface + "No current game matches that.");
        }
        if (stock == 1 && players == null && categories.isEmpty() && genres.isEmpty() && brands.isEmpty() && !bounds.any()
                && matched.size() == catalog.size()) {
            List<ItemDto> low = catalog.stream().filter(ChatService::almostGone).sorted(byName()).toList();
            String text = preface + "All " + catalog.size() + (catalog.size() == 1 ? " game is" : " games are") + " in stock.";
            if (!low.isEmpty()) text += " " + low.size() + (low.size() == 1 ? " is" : " are") + " almost gone (10 or fewer left):\n" + bullets(low);
            return say(text.trim(), low.isEmpty() ? null : low.get(0), links(low));
        }
        String noun = matched.size() == 1 ? " game matches:\n" : " games match:\n";
        return say(preface + matched.size() + noun + bullets(matched), matched.get(0), links(matched));
    }

    private static ChatReply extremeReply(String preface, int extreme, List<ItemDto> matched) {
        List<ItemDto> priced = matched.stream().filter(i -> i.price() != null).toList();
        if (priced.isEmpty()) return say(preface + "No prices are listed.");
        BigDecimal target = (extreme == 1
                        ? priced.stream().map(ItemDto::price).min(Comparator.naturalOrder())
                        : priced.stream().map(ItemDto::price).max(Comparator.naturalOrder()))
                .orElseThrow();
        List<ItemDto> ties = priced.stream().filter(i -> i.price().compareTo(target) == 0).sorted(byName()).toList();
        String label = extreme == 1 ? "Cheapest" : "Most expensive";
        if (ties.size() == 1) return say(preface + label + " game: " + line(ties.get(0)), ties.get(0), links(ties));
        return say(preface + label + " games, tied at " + money(target) + ":\n" + bullets(ties), ties.get(0), links(ties));
    }

    private static boolean fits(ItemDto item, Integer players, List<String> categories, List<String> genres, List<String> brands, Bounds bounds) {
        if (players != null && (item.minPlayers() == null || item.maxPlayers() == null || item.minPlayers() > players || item.maxPlayers() < players)) return false;
        if (!categories.isEmpty() && categories.stream().noneMatch(c -> c.equalsIgnoreCase(item.category()))) return false;
        if (!genres.isEmpty() && genres.stream().noneMatch(g -> g.equalsIgnoreCase(item.genre()))) return false;
        if (!brands.isEmpty() && brands.stream().noneMatch(b -> b.equalsIgnoreCase(item.brand()))) return false;
        if (!bounds.priceOk(item.price()) || !bounds.timeOk(item.playTimeMinutes())) return false;
        return true;
    }

    private static String policy(String q) {
        if (has(q, "sign out")) return "Sign out is in the top bar while you are signed in. It does not empty a signed-in cart; that cart is still there the next time you sign in.";
        if (has(q, "review", "reviews", "rating", "ratings", "wishlist", "wish list", "trailer")) return "That isn't on the site. I can help with the catalog, cart, checkout, and accounts.";
        if (has(q, "age", "ages", "kids", "children", "child")) return "Age ratings are not stored. I can filter by player count, play time, and genre.";
        if ((has(q, "sort", "filter", "search") && has(q, "how", "can i", "where")) || has(q, "sort by", "filter by")) {
            return "On the Games page, Find a game can search by keyword and filter by genre, player count, type, and publisher. Sort can be name A–Z or Z–A, price low or high, or player count. Keyword search runs when you press Search or Enter. The other filters apply as soon as you change them.";
        }
        if (has(q, "where are you", "store hours", "opening hours", "walk in", "location", "phone", "email", "contact", "are you open")) {
            return "Tabletop Vault is online only. There is no walk-in location, phone number, or store hours. The site does not send email. Orders are listed on your Profile page.";
        }
        if (has(q, "profile", "purchase history", "order history")) return "Profile is in the top bar after you sign in. You can update your name, email, shipping address, billing address, and card. Purchase history lists orders after payment is approved.";
        if (has(q, "return", "refund", "exchange", "cancel")) return "There is no return or refund flow on the site. Approved orders stay on your Profile page under purchase history. Stock is reduced only after payment is approved.";
        if (has(q, "shipping", "delivery")) return SHIPPING + (has(q, "tax") ? " Tax is not added at checkout. The total is the sum of the item prices." : "");
        if (has(q, "tax")) return "Tax is not added at checkout. The total is the sum of the item prices.";
        if (has(q, "checkout", "payment", "credit card", "debit", "card number", "cvv", "expiry", "expiration", "authorization", "declined", "denied", "pay")) return CHECKOUT;
        if (has(q, "cart", "basket", "continue shopping")) return "Add a game from the catalog or its product page. The Cart page changes quantity or removes a line, and the total updates immediately. Continue shopping leaves the cart as it is. Guests have a cart too, and it merges into the account when you sign in or register. Quantity cannot go above the number in stock. Signing out does not empty a signed-in cart. I can't see the cart you have open.";
        if (has(q, "admin", "account", "register", "sign in", "password", "username", "demo", "alice")) return ACCOUNT;
        return null;
    }

    private static String missingPrompt(String q) {
        if (asksPrice(q) && extreme(q) == 0) return "Which game? Tell me the name, or ask for the cheapest or most expensive.";
        if (asksStock(q)) return "Which game should I check? You can also ask which games are almost gone.";
        if (asksTime(q)) return "Name a game, or ask for games under a number of minutes.";
        return "Tell me a game name, a player count, a genre, or a price.";
    }

    private static ChatReply keywordReply(String q, List<ItemDto> catalog) {
        boolean searchy = has(q, "do you have", "do you sell", "do you carry", "looking for", "find me", "search for", "games about", "game about", "anything about");
        List<String> keys = contentWords(q);
        if (keys.isEmpty() || (!searchy && (keys.size() > 3 || q.split(" ").length > 6))) return null;
        List<ItemDto> hits = catalog.stream().filter(item -> keys.stream().allMatch(key -> mentions(hay(item), key))).sorted(byName()).toList();
        if (hits.isEmpty()) return searchy ? say(NOT_IN_CATALOG) : null;
        if (hits.size() > 4) return say("Several listings mention that. Name a game, or pick a genre or player count.");
        return say("These listings mention “" + String.join(" ", keys) + "”:\n" + bullets(hits), hits.get(0), links(hits));
    }

    private static List<ItemDto> findProducts(String q, List<ItemDto> items) {
        record Hit(ItemDto item, String phrase) {}
        List<Hit> hits = new ArrayList<>();
        for (ItemDto item : items) {
            if (item.name() == null || item.name().isBlank()) continue;
            String name = norm(item.name());
            hits.add(new Hit(item, name));
            if (name.contains("gloomhaven")) {
                hits.add(new Hit(item, "gloomhaven"));
                hits.add(new Hit(item, "jaws of the lion"));
            }
        }
        hits.sort(Comparator.comparingInt((Hit h) -> h.phrase().length()).reversed());
        String rest = " " + q + " ";
        LinkedHashMap<String, ItemDto> found = new LinkedHashMap<>();
        for (Hit hit : hits) {
            String token = " " + hit.phrase() + " ";
            if (!hit.phrase().isBlank() && rest.contains(token)) {
                found.putIfAbsent(hit.item().itemId() == null ? hit.phrase() : hit.item().itemId(), hit.item());
                rest = rest.replace(token, " ");
            }
        }
        return new ArrayList<>(found.values());
    }

    private static String withoutNames(String q, List<ItemDto> products) {
        String rest = " " + q + " ";
        for (ItemDto item : products) {
            if (item.name() != null) rest = rest.replace(" " + norm(item.name()) + " ", " ");
            rest = rest.replace(" gloomhaven ", " ").replace(" jaws of the lion ", " ").replace(" 7 wonders ", " ");
        }
        return rest.trim().replaceAll(" +", " ");
    }

    private static Integer playerCount(String q) {
        Matcher players = PLAYERS.matcher(q);
        if (players.find()) {
            int n = Integer.parseInt(players.group(1));
            if (n >= 1 && n <= 20) return n;
        }
        if (!has(q, "dollar", "dollars", "minute", "minutes", "mins")) {
            Matcher forN = FOR_N.matcher(q);
            if (forN.find() && has(q, "game", "games", "play", "people", "person", "group")) {
                int n = Integer.parseInt(forN.group(1));
                if (n >= 1 && n <= 20) return n;
            }
        }
        return null;
    }

    private static boolean fuzzyPlayers(String q) {
        return Pattern.compile("\\bbetween\\s+\\d{1,2}\\s+and\\s+\\d{1,2}\\s+players?\\b").matcher(q).find()
                || (has(q, "player", "players") && has(q, "at least", "or more", "or fewer", "up to", "more than", "less than", "between"));
    }

    private static Bounds bounds(String q) {
        Bounds b = new Bounds();
        Matcher bound = BOUND.matcher(q);
        if (bound.find()) {
            int n = Integer.parseInt(bound.group(2));
            boolean under = bound.group(1).equals("under") || bound.group(1).equals("below") || bound.group(1).equals("less than") || bound.group(1).equals("cheaper than");
            if (isTime(bound.group(3))) {
                if (under) b.timeLess = n;
                else b.timeGreater = n;
            } else if (under) b.priceLess = BigDecimal.valueOf(n);
            else b.priceGreater = BigDecimal.valueOf(n);
        }
        Matcher between = BETWEEN.matcher(q);
        if (between.find()) {
            int low = Math.min(Integer.parseInt(between.group(1)), Integer.parseInt(between.group(2)));
            int high = Math.max(Integer.parseInt(between.group(1)), Integer.parseInt(between.group(2)));
            if (isTime(between.group(3))) {
                b.timeAtLeast = low;
                b.timeAtMost = high;
            } else {
                b.priceAtLeast = BigDecimal.valueOf(low);
                b.priceAtMost = BigDecimal.valueOf(high);
            }
        }
        Matcher dollars = Pattern.compile("\\bfor\\s+(\\d{1,4})\\s+dollars?\\b").matcher(q);
        if (dollars.find()) b.priceAtMost = BigDecimal.valueOf(Integer.parseInt(dollars.group(1)));
        return b;
    }

    private static List<String> matchingLabels(List<ItemDto> items, Function<ItemDto, String> getter, String q) {
        LinkedHashMap<String, String> values = new LinkedHashMap<>();
        for (ItemDto item : items) {
            String value = getter.apply(item);
            if (value != null && !value.isBlank()) values.putIfAbsent(value.toLowerCase(Locale.ROOT), value);
        }
        return values.values().stream().filter(label -> mentionsLabel(q, label)).toList();
    }

    private static boolean mentionsLabel(String q, String label) {
        String n = norm(label);
        return !n.isBlank() && (has(q, n) || has(q, n + "s"));
    }

    private static boolean mentionsBrand(String q, String brand) {
        String b = norm(brand);
        if (b.isBlank() || has(q, b)) return has(q, b);
        String[] parts = b.split(" ");
        if (parts[0].length() >= 5 && !Set.of("games", "game", "studio").contains(parts[0]) && has(q, parts[0])) return true;
        return parts.length >= 2 && !parts[0].equals("days") && has(q, parts[0] + " " + parts[1]);
    }

    private static boolean mentions(String hay, String token) {
        return has(hay, token) || (token.endsWith("s") && token.length() > 4 && has(hay, token.substring(0, token.length() - 1)));
    }

    private static String hay(ItemDto item) {
        return norm(String.join(" ", nz(item.name()), nz(item.brand()), nz(item.genre()), nz(item.category()), nz(item.model()), nz(item.description())));
    }

    private static int facetCount(String q) {
        return (asksPrice(q) ? 1 : 0) + (asksStock(q) ? 1 : 0) + (has(q, "player", "players", "how many people") ? 1 : 0) + (asksTime(q) ? 1 : 0);
    }

    private static boolean asksPrice(String q) { return has(q, "how much", "price", "cost"); }
    private static boolean asksStock(String q) { return has(q, "stock", "in stock", "sold out", "out of stock", "inventory", "remaining", "how many left", "almost gone"); }
    private static boolean asksTime(String q) { return has(q, "how long", "play time", "playtime", "minutes", "minute", "duration"); }
    private static boolean isTime(String unit) { return unit != null && unit.startsWith("min"); }

    /** 0 any, 1 in stock, 2 sold out, 3 almost gone. */
    private static int stockMode(String q) {
        if (has(q, "almost gone", "low stock", "running low")) return 3;
        if (has(q, "sold out", "out of stock")) return 2;
        if (has(q, "in stock", "what is available", "availability")) return 1;
        return 0;
    }

    /** 0 none, 1 cheap, 2 expensive. */
    private static int extreme(String q) {
        if (has(q, "cheapest", "least expensive", "lowest price", "lowest priced", "cheap")) return 1;
        if (has(q, "most expensive", "highest price", "priciest")) return 2;
        return 0;
    }

    private static String fit(ItemDto item, int count) {
        if (item.minPlayers() == null || item.maxPlayers() == null) return "Player count isn't listed for " + item.name() + ".";
        String people = count == 1 ? "1 player" : count + " players";
        boolean ok = item.minPlayers() <= count && count <= item.maxPlayers();
        return ok ? item.name() + " allows " + people + "." : item.name() + " does not allow " + people + ".";
    }

    private static String summary(ItemDto item) {
        String edition = item.model() == null || item.model().isBlank() ? "" : " (" + item.model() + ")";
        return item.name() + " — " + money(item.price()) + "\n"
                + shown(item.genre()) + " " + shown(item.category()).toLowerCase(Locale.ROOT) + " by " + shown(item.brand()) + edition + ".\n"
                + cap(playerRange(item)) + ", " + timePhrase(item) + ".\n"
                + cap(stockText(item)) + ".\n"
                + shown(item.description());
    }

    private static String timeSentence(ItemDto item) {
        return item.playTimeMinutes() == null
                ? "Play time isn't listed for " + item.name() + "."
                : item.name() + " takes about " + item.playTimeMinutes() + " minutes.";
    }

    private static String line(ItemDto item) {
        return item.name() + " — " + money(item.price()) + ", " + playerRange(item) + ", " + timePhrase(item) + ", " + stockText(item);
    }

    private static String bullets(List<ItemDto> items) {
        StringBuilder sb = new StringBuilder();
        for (ItemDto item : items) sb.append("• ").append(line(item)).append("\n");
        return sb.toString().trim();
    }

    private static String money(BigDecimal price) {
        return price == null ? "price not listed" : "$" + price.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String playerRange(ItemDto item) {
        if (item.minPlayers() == null || item.maxPlayers() == null) return "player count not listed";
        if (item.minPlayers().equals(item.maxPlayers())) return item.minPlayers() + (item.minPlayers() == 1 ? " player" : " players");
        return item.minPlayers() + "–" + item.maxPlayers() + " players";
    }

    private static String timePhrase(ItemDto item) {
        return item.playTimeMinutes() == null ? "play time not listed" : "~" + item.playTimeMinutes() + " min";
    }

    private static String stockText(ItemDto item) {
        if (item.quantity() == null) return "stock not listed";
        if (item.quantity() <= 0) return "sold out";
        if (almostGone(item)) return item.quantity() + " left (almost gone)";
        return item.quantity() + " in stock";
    }

    private static boolean inStock(ItemDto item) { return item.quantity() != null && item.quantity() > 0; }
    private static boolean almostGone(ItemDto item) { return inStock(item) && item.quantity() <= 10; }

    private static String shown(String value) { return value == null || value.isBlank() ? "not listed" : value.trim(); }
    private static String nz(String value) { return value == null ? "" : value; }
    private static String cap(String value) {
        return value == null || value.isBlank() ? value : Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private static Comparator<ItemDto> byName() {
        return Comparator.comparing(i -> i.name() == null ? "" : i.name(), String.CASE_INSENSITIVE_ORDER);
    }

    private static List<ChatLink> links(List<ItemDto> items) {
        List<ChatLink> out = new ArrayList<>();
        for (ItemDto item : items) {
            if (item.itemId() == null || item.name() == null || !item.itemId().matches("[A-Za-z0-9_-]+")) continue;
            out.add(new ChatLink(item.name(), item.itemId()));
            if (out.size() == 12) break;
        }
        return List.copyOf(out);
    }

    private static ChatReply say(String text) { return say(text, null, List.of()); }

    private static ChatReply say(String text, ItemDto focus, List<ChatLink> links) {
        return new ChatReply(text, suggestions(focus), links);
    }

    private static List<String> suggestions(ItemDto focus) {
        List<String> out = new ArrayList<>();
        if (focus != null && focus.name() != null && !focus.name().isBlank()) {
            out.add("How much is " + focus.name() + "?");
            out.add("Is " + focus.name() + " in stock?");
        }
        for (String starter : STARTERS) {
            if (out.stream().noneMatch(s -> norm(s).equals(norm(starter)))) out.add(starter);
        }
        out.add("Which games are almost gone?");
        out.add("How does shipping work?");
        List<String> unique = new ArrayList<>();
        for (String s : out) {
            if (unique.stream().noneMatch(u -> norm(u).equals(norm(s)))) unique.add(s);
            if (unique.size() == 4) break;
        }
        return List.copyOf(unique);
    }

    private static String clip(String message) {
        if (message == null) return "";
        String trimmed = message.trim();
        return trimmed.length() > 500 ? trimmed.substring(0, 500) : trimmed;
    }

    static String norm(String raw) {
        if (raw == null) return "";
        String s = raw.toLowerCase(Locale.ROOT).replaceAll("['’‘]", "");
        s = s.replaceAll("[^a-z0-9]+", " ").trim().replaceAll(" +", " ");
        String[][] swaps = {
            {"whats", "what is"}, {"hows", "how is"}, {"isnt", "is not"}, {"dont", "do not"}, {"cant", "cannot"},
            {"check out", "checkout"}, {"log in", "sign in"}, {"login", "sign in"}, {"signin", "sign in"},
            {"sign up", "register"}, {"signup", "register"}, {"log out", "sign out"}, {"logout", "sign out"},
            {"co op", "cooperative"}, {"coop", "cooperative"}, {"seven wonders", "7 wonders"},
            {"wish list", "wishlist"}, {"single player", "1 player"}, {"solo", "1 player"}
        };
        for (String[] swap : swaps) s = swap(s, swap[0], swap[1]);
        String[] words = {"one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten"};
        for (int i = 0; i < words.length; i++) s = swap(s, words[i] + " player", (i + 1) + " player");
        return s;
    }

    private static String swap(String text, String target, String replacement) {
        return (" " + text + " ").replace(" " + target + " ", " " + replacement + " ").trim().replaceAll(" +", " ");
    }

    private static boolean has(String text, String... phrases) {
        if (text == null || text.isBlank()) return false;
        String padded = " " + text + " ";
        for (String phrase : phrases) {
            if (phrase != null && !phrase.isBlank() && padded.contains(" " + phrase + " ")) return true;
        }
        return false;
    }

    private static List<String> contentWords(String q) {
        List<String> keys = new ArrayList<>();
        for (String token : q.split(" ")) if (token.length() >= 4 && !STOP.contains(token)) keys.add(token);
        return keys;
    }

    private static ChatReply unavailable() {
        return new ChatReply("I couldn't read the catalog just now. Please ask again in a moment.", STARTERS, List.of());
    }

    private static final class Bounds {
        private BigDecimal priceLess;
        private BigDecimal priceGreater;
        private BigDecimal priceAtLeast;
        private BigDecimal priceAtMost;
        private Integer timeLess;
        private Integer timeGreater;
        private Integer timeAtLeast;
        private Integer timeAtMost;

        boolean any() {
            return priceLess != null || priceGreater != null || priceAtLeast != null || priceAtMost != null
                    || timeLess != null || timeGreater != null || timeAtLeast != null || timeAtMost != null;
        }

        boolean priceOk(BigDecimal price) {
            boolean constrained = priceLess != null || priceGreater != null || priceAtLeast != null || priceAtMost != null;
            if (!constrained) return true;
            if (price == null) return false;
            if (priceLess != null && price.compareTo(priceLess) >= 0) return false;
            if (priceGreater != null && price.compareTo(priceGreater) <= 0) return false;
            if (priceAtLeast != null && price.compareTo(priceAtLeast) < 0) return false;
            return priceAtMost == null || price.compareTo(priceAtMost) <= 0;
        }

        boolean timeOk(Integer minutes) {
            boolean constrained = timeLess != null || timeGreater != null || timeAtLeast != null || timeAtMost != null;
            if (!constrained) return true;
            if (minutes == null) return false;
            if (timeLess != null && minutes >= timeLess) return false;
            if (timeGreater != null && minutes <= timeGreater) return false;
            if (timeAtLeast != null && minutes < timeAtLeast) return false;
            return timeAtMost == null || minutes <= timeAtMost;
        }
    }
}
