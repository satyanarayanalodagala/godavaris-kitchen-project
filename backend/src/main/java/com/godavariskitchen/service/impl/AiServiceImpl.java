package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.AiChatRequest;
import com.godavariskitchen.dto.response.AiChatResponse;
import com.godavariskitchen.entity.Menu;
import com.godavariskitchen.entity.Order;
import com.godavariskitchen.entity.Reservation;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.repository.MenuRepository;
import com.godavariskitchen.repository.OrderRepository;
import com.godavariskitchen.repository.ReservationRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.service.AiService;
import com.openai.client.OpenAIClient;
import com.openai.models.responses.Response;
import com.openai.models.responses.ResponseCreateParams;

import lombok.RequiredArgsConstructor;

/**
 * GK Assistant — the restaurant AI agent (Module AI-1..AI-4 foundation).
 *
 * Agent = Brain + Eyes (tools) + Memory:
 *   Brain   : OpenAI model (gpt-4o-mini by default, env AI_MODEL)
 *   Eyes    : BEFORE answering, this service queries the real database —
 *             menu search by keyword, signature dishes, veg dishes,
 *             the logged-in customer's recent orders and reservations —
 *             and injects that live data into the AI prompt. The AI can
 *             therefore never be forced to invent dishes or prices.
 *   Memory  : the last chat turns sent by the frontend (history).
 *
 * Fallback: if OPENAI_API_KEY is not configured (or the OpenAI call fails),
 * a deterministic rule-based assistant answers from the same live data.
 * The chat endpoint therefore never breaks on Railway, with or without a key.
 *
 * Phase 2 (next step): OpenAI function calling so the agent can also
 * ACT — add items to cart, create a reservation — not just read.
 */
@Service
@RequiredArgsConstructor
public class AiServiceImpl implements AiService {

    private static final Logger log = LoggerFactory.getLogger(AiServiceImpl.class);

    private static final String RESTAURANT_FACTS = """
            Restaurant: Godavari's Kitchen, Pushkar Ghat, Mangalavaripeta,
            Rajamahendravaram, East Godavari, Andhra Pradesh - 533101.
            Style: authentic Andhra cuisine — biryanis, spicy starters, meals.
            Payments: secure online payment via Razorpay (UPI/cards), invoices by email.
            """;

    private final OpenAIClient openAIClient;
    private final UserRepository userRepository;
    private final MenuRepository menuRepository;
    private final OrderRepository orderRepository;
    private final ReservationRepository reservationRepository;

    @Value("${openai.api.key:}")
    private String apiKey;

    @Value("${ai.model:gpt-4o-mini}")
    private String aiModel;

    @Value("${ai.enabled:true}")
    private boolean aiEnabled;

    // readOnly transaction so lazy Order.items can be loaded while
    // building the live context. (Fine at demo scale; the external
    // OpenAI call inside the tx is a known phase-2 optimisation.)
    @Transactional(readOnly = true)
    @Override
    public AiChatResponse chat(String email, AiChatRequest request) {

        String message = request.getMessage() != null ? request.getMessage().trim() : "";
        long customerId = resolveCustomerId(email);

        // EYES: gather real data first — used by BOTH the AI and the fallback.
        LiveData live = buildLiveData(customerId, message);

        String reply = null;

        if (aiEnabled && apiKey != null && !apiKey.isBlank()) {
            try {
                reply = askOpenAI(message, request, live);
            } catch (RuntimeException ex) {
                log.warn("OpenAI call failed, using built-in assistant: {}", ex.getMessage());
            }
        }

        if (reply == null || reply.isBlank()) {
            reply = fallbackReply(message, live);
        }

        return AiChatResponse.builder().reply(reply).build();
    }

    // =====================================================================
    // BRAIN — OpenAI call with system prompt + live data + memory
    // =====================================================================

    private String askOpenAI(String message, AiChatRequest request, LiveData live) {

        StringBuilder instructions = new StringBuilder();
        instructions.append("""
                You are "GK Assistant", the friendly AI assistant inside the
                Godavari's Kitchen customer dashboard app.

                STRICT RULES:
                1. Answer ONLY from the LIVE DATA provided below when talking
                   about dishes, prices, availability, the customer's orders
                   or reservations. NEVER invent a dish, price or order status.
                2. If the live data does not contain the answer, honestly say
                   you don't have that information and point the customer to
                   the right page (Menu, My Orders, Reservations, Support).
                3. You cannot place orders or book tables yourself yet — guide
                   the customer which page/button to use instead.
                4. Keep replies short (2-4 lines), warm, in simple English.
                   Use ₹ prices exactly as given in the live data.
                5. If the customer writes in Telugu/Hinglish mix, reply in the
                   same language style, simply.

                """);
        instructions.append(RESTAURANT_FACTS);
        instructions.append("\nLIVE DATA (from today's database):\n");
        instructions.append(live.describe());

        // MEMORY: replay the last few turns so follow-ups make sense.
        StringBuilder transcript = new StringBuilder();
        List<AiChatRequest.ChatTurn> history =
                request.getHistory() != null ? request.getHistory() : List.of();
        history.stream()
                .filter(t -> t.getContent() != null && !t.getContent().isBlank())
                .skip(Math.max(0, history.size() - 6))
                .forEach(t -> transcript.append("user".equalsIgnoreCase(t.getRole())
                        ? "Customer: " : "Assistant: ")
                        .append(t.getContent().trim()).append("\n"));
        transcript.append("Customer: ").append(message);

        ResponseCreateParams params = ResponseCreateParams.builder()
                .model(aiModel)
                .instructions(instructions.toString())
                .input(transcript.toString())
                .build();

        Response response = openAIClient.responses().create(params);

        return response.output()
                .stream()
                .flatMap(item -> item.message().stream())
                .flatMap(messageOutput -> messageOutput.content().stream())
                .flatMap(content -> content.outputText().stream())
                .map(outputText -> outputText.text())
                .findFirst()
                .orElse(null);
    }

    // =====================================================================
    // EYES — live database tools
    // =====================================================================

    private long resolveCustomerId(String email) {
        if (email == null) return -1L;
        return userRepository.findByEmailIgnoreCase(email)
                .map(User::getId)
                .orElse(-1L);
    }

    private LiveData buildLiveData(long customerId, String message) {
        LiveData live = new LiveData();
        String lower = message.toLowerCase();

        try {
            live.signatureDishes = menuRepository
                    .findBySignatureTrueAndActiveTrueAndAvailableTrueOrderByNameAsc()
                    .stream().limit(8).toList();
        } catch (RuntimeException ex) {
            log.debug("signature dishes lookup failed: {}", ex.getMessage());
        }

        // Keyword search: every meaningful word in the message is a menu search.
        Map<Long, Menu> matches = new LinkedHashMap<>();
        List<String> words = List.of(lower.split("[^a-z0-9 ]+")).stream()
                .map(String::trim)
                .filter(w -> w.length() >= 4)
                .distinct()
                .limit(4)
                .toList();
        for (String word : words) {
            try {
                menuRepository
                        .findByNameContainingIgnoreCaseAndActiveTrueAndAvailableTrueOrderByNameAsc(word)
                        .stream().limit(4)
                        .forEach(m -> matches.putIfAbsent(m.getId(), m));
            } catch (RuntimeException ex) {
                log.debug("menu search '{}' failed: {}", word, ex.getMessage());
            }
        }
        live.keywordMatches = new ArrayList<>(matches.values());

        // Pure-veg request (but not "non-veg")
        boolean wantsNonVeg = lower.contains("non-veg") || lower.contains("non veg")
                || lower.contains("chicken") || lower.contains("mutton") || lower.contains("fish");
        if (lower.contains("veg") && !wantsNonVeg) {
            try {
                live.vegDishes = menuRepository
                        .findByVegetarianTrueAndActiveTrueAndAvailableTrueOrderByNameAsc()
                        .stream().limit(8).toList();
            } catch (RuntimeException ex) {
                log.debug("veg lookup failed: {}", ex.getMessage());
            }
        }

        if (customerId > 0) {
            try {
                live.recentOrders = orderRepository
                        .findByCustomerIdOrderByOrderDateDesc(customerId)
                        .stream().limit(3).toList();
            } catch (RuntimeException ex) {
                log.debug("orders lookup failed: {}", ex.getMessage());
            }
            try {
                List<Reservation> all = reservationRepository
                        .findByCustomerIdOrderByReservationDateDesc(customerId);
                LocalDateTime now = LocalDateTime.now();
                live.reservations = all.stream()
                        .filter(r -> r.getReservationDate() != null
                                && r.getReservationDate().isAfter(now))
                        .limit(2)
                        .toList();
                if (live.reservations.isEmpty() && !all.isEmpty()) {
                    live.reservations = List.of(all.get(0));
                }
            } catch (RuntimeException ex) {
                log.debug("reservations lookup failed: {}", ex.getMessage());
            }
        }

        return live;
    }

    // =====================================================================
    // FALLBACK — deterministic assistant (works without any API key)
    // =====================================================================

    private String fallbackReply(String message, LiveData live) {
        String lower = message.toLowerCase().trim();

        if (lower.matches("^(hi|hello|hey|namaste|vanakkam)[.! ]*$")) {
            return "Vanakkam! 🙏 I'm GK Assistant. Ask me about today's dishes, "
                    + "veg options, your last order, or your table booking.";
        }
        if (containsAny(lower, "track", "order status", "my order", "delivery", "where is")) {
            return orderReply(live);
        }
        if (containsAny(lower, "reserv", "table", "booking")) {
            return reservationReply(live);
        }
        if (containsAny(lower, "non-veg", "non veg")) {
            List<Menu> nonVeg = live.keywordMatches.stream()
                    .filter(m -> !Boolean.TRUE.equals(m.getVegetarian())).toList();
            if (!nonVeg.isEmpty()) return dishListReply("Non-veg dishes I found", nonVeg);
            return dishListReply("Popular non-veg/signature dishes",
                    live.signatureDishes.stream()
                            .filter(m -> !Boolean.TRUE.equals(m.getVegetarian())).toList());
        }
        if (lower.contains("veg")) {
            return dishListReply("Pure veg dishes available today",
                    live.vegDishes.isEmpty() ? live.keywordMatches : live.vegDishes);
        }
        if (containsAny(lower, "signature", "special", "recommend", "best", "popular", "chef")) {
            return dishListReply("Chef's signature dishes", live.signatureDishes);
        }
        if (!live.keywordMatches.isEmpty()) {
            return dishListReply("Dishes matching your search", live.keywordMatches);
        }
        if (containsAny(lower, "hour", "open", "close", "timing", "time")) {
            return "We're open daily — today's exact hours are shown on the home page "
                    + "and in the restaurant footer. Kitchen orders close a little earlier.";
        }
        if (containsAny(lower, "offer", "coupon", "discount")) {
            return "Offers and coupons appear on the home page and inside your cart — "
                    + "apply any code there before checkout and the discount shows instantly.";
        }
        if (containsAny(lower, "thank")) {
            return "You're most welcome! 🙏 Enjoy your meal at Godavari's Kitchen.";
        }
        if (containsAny(lower, "price", "cost", "rate")) {
            return "Tell me a dish name (e.g. \"Chicken Dum Biryani price\") and I'll "
                    + "check today's live price for you.";
        }
        return "I can help with: today's dishes & prices (try \"veg biryani\"), "
                + "chef specials, your last order status, and your table booking. "
                + "What would you like to know?";
    }

    private String orderReply(LiveData live) {
        if (live.recentOrders.isEmpty()) {
            return "You don't have any orders yet. Browse the Menu page and your "
                    + "first order will appear here with live status.";
        }
        Order o = live.recentOrders.get(0);
        String items = o.getItems() == null ? "" : o.getItems().stream()
                .map(i -> i.getItemName() + " x" + i.getQuantity())
                .collect(Collectors.joining(", "));
        return "Your latest order " + o.getOrderNumber() + " is " + o.getStatus()
                + (o.getTotalAmount() != null ? " · total ₹" + o.getTotalAmount() : "")
                + (items.isBlank() ? "" : " · " + items)
                + ". Full tracking is on the My Orders page.";
    }

    private String reservationReply(LiveData live) {
        if (live.reservations.isEmpty()) {
            return "You have no upcoming table booking. Reserve one in under a minute "
                    + "from the Reservations page — you'll get a QR code instantly.";
        }
        Reservation r = live.reservations.get(0);
        return "Your booking: " + r.getReservationDate() + " for " + r.getNumberOfGuests()
                + " guests (status " + r.getStatus() + "). "
                + "You can modify/cancel it or pre-order food from the Reservations page.";
    }

    private String dishListReply(String heading, List<Menu> dishes) {
        if (dishes == null || dishes.isEmpty()) {
            return heading + ": nothing found right now. Please check the Menu page — "
                    + "the kitchen updates availability during the day.";
        }
        StringBuilder sb = new StringBuilder(heading).append(":\n");
        dishes.stream().limit(6).forEach(m -> sb.append("• ").append(dishLine(m)).append("\n"));
        sb.append("Open the Menu page to add any of these to your cart.");
        return sb.toString().trim();
    }

    private String dishLine(Menu m) {
        String veg = Boolean.TRUE.equals(m.getVegetarian()) ? "Veg" : "Non-veg";
        return m.getName() + " — ₹" + m.getPrice() + " (" + veg
                + (m.getPreparationTime() != null ? ", ~" + m.getPreparationTime() + " min" : "")
                + ")";
    }

    private boolean containsAny(String text, String... keys) {
        for (String k : keys) if (text.contains(k)) return true;
        return false;
    }

    // =====================================================================
    // Live-data snapshot (shared by AI prompt + fallback)
    // =====================================================================

    private static class LiveData {
        List<Menu> signatureDishes = List.of();
        List<Menu> keywordMatches = List.of();
        List<Menu> vegDishes = List.of();
        List<Order> recentOrders = List.of();
        List<Reservation> reservations = List.of();

        String describe() {
            StringBuilder sb = new StringBuilder();
            sb.append("- Signature dishes available now: ");
            sb.append(signatureDishes.isEmpty() ? "(none listed)"
                    : signatureDishes.stream().map(LiveData::shortDish)
                            .collect(Collectors.joining("; ")));
            sb.append("\n- Dishes matching the customer's words: ");
            sb.append(keywordMatches.isEmpty() ? "(none)"
                    : keywordMatches.stream().map(LiveData::shortDish)
                            .collect(Collectors.joining("; ")));
            if (!vegDishes.isEmpty()) {
                sb.append("\n- Pure veg options: ");
                sb.append(vegDishes.stream().map(LiveData::shortDish)
                        .collect(Collectors.joining("; ")));
            }
            sb.append("\n- Customer's recent orders: ");
            sb.append(recentOrders.isEmpty() ? "(no orders yet)"
                    : recentOrders.stream().map(LiveData::shortOrder)
                            .collect(Collectors.joining(" | ")));
            sb.append("\n- Customer's reservations (upcoming first): ");
            sb.append(reservations.isEmpty() ? "(no bookings)"
                    : reservations.stream().map(LiveData::shortReservation)
                            .collect(Collectors.joining(" | ")));
            return sb.toString();
        }

        private static String shortDish(Menu m) {
            return m.getName() + " ₹" + m.getPrice()
                    + (Boolean.TRUE.equals(m.getVegetarian()) ? " (veg)" : " (non-veg)");
        }

        private static String shortOrder(Order o) {
            String items = o.getItems() == null ? "" : o.getItems().stream()
                    .map(i -> i.getItemName() + " x" + i.getQuantity())
                    .collect(Collectors.joining(", "));
            return o.getOrderNumber() + " status=" + o.getStatus()
                    + " total=₹" + o.getTotalAmount()
                    + (items.isBlank() ? "" : " items=[" + items + "]");
        }

        private static String shortReservation(Reservation r) {
            return r.getReservationDate() + " guests=" + r.getNumberOfGuests()
                    + " status=" + r.getStatus();
        }
    }
}
