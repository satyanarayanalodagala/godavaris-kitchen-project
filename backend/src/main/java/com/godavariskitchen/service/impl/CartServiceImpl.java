package com.godavariskitchen.service.impl;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.godavariskitchen.dto.request.CartRequest;
import com.godavariskitchen.dto.request.CheckoutRequest;
import com.godavariskitchen.dto.request.SpecialInstructionsRequest;
import com.godavariskitchen.dto.response.CartIssueResponse;
import com.godavariskitchen.dto.response.CartItemResponse;
import com.godavariskitchen.dto.response.CartResponse;
import com.godavariskitchen.dto.response.CartValidationResponse;
import com.godavariskitchen.dto.response.OrderItemResponse;
import com.godavariskitchen.dto.response.OrderResponse;
import com.godavariskitchen.dto.response.OrderSummaryResponse;
import com.godavariskitchen.entity.Cart;
import com.godavariskitchen.entity.CartItem;
import com.godavariskitchen.entity.Coupon;
import com.godavariskitchen.entity.Menu;
import com.godavariskitchen.util.MenuAvailability;
import com.godavariskitchen.util.CheckoutAdvancePolicy;
import com.godavariskitchen.entity.Order;
import com.godavariskitchen.entity.OrderItem;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.enums.DiscountType;
import com.godavariskitchen.enums.OrderStatus;
import com.godavariskitchen.enums.PaymentMethod;
import com.godavariskitchen.enums.PaymentOrderType;
import com.godavariskitchen.enums.PaymentStatus;
import com.godavariskitchen.enums.Role;
import com.godavariskitchen.repository.CartItemRepository;
import com.godavariskitchen.repository.CartRepository;
import com.godavariskitchen.repository.CouponRepository;
import com.godavariskitchen.repository.MenuRepository;
import com.godavariskitchen.repository.OrderRepository;
import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.service.CartService;
import com.godavariskitchen.service.EmailService;
@Service
public class CartServiceImpl implements CartService {

    private static final BigDecimal GST_RATE = new BigDecimal("5.00");

    private static final BigDecimal CGST_RATE = new BigDecimal("2.50");

    private static final BigDecimal SGST_RATE = new BigDecimal("2.50");

    private static final BigDecimal HUNDRED = new BigDecimal("100.00");

    private static final BigDecimal DELIVERY_FEE = new BigDecimal("40.00");

    private static final BigDecimal FREE_DELIVERY_THRESHOLD = new BigDecimal("500.00");

    private final CartRepository cartRepository;

    private final CartItemRepository cartItemRepository;

    private final MenuRepository menuRepository;

    private final CouponRepository couponRepository;

    private final OrderRepository orderRepository;

    private final EmailService emailService;
    public CartServiceImpl(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            MenuRepository menuRepository,
            CouponRepository couponRepository,
            OrderRepository orderRepository,
            EmailService emailService) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.menuRepository = menuRepository;
        this.couponRepository = couponRepository;
        this.orderRepository = orderRepository;
        this.emailService = emailService;
    }

    private User getAuthenticatedUser() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null ||
                !(authentication.getPrincipal() instanceof CustomUserDetails)) {
            throw new RuntimeException("Authenticated user not found");
        }
        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();
        User user = userDetails.getUser();
        if (user.getRole() != Role.CUSTOMER) {
            throw new RuntimeException("Only customers can access the cart");
        }
        return user;
    }

    @Override
    @Transactional
    public CartResponse addToCart(CartRequest request) {
        User user = getAuthenticatedUser();
        Menu menu = menuRepository.findById(request.getMenuItemId())
                .orElseThrow(() -> new RuntimeException("Menu item not found"));
        if (!MenuAvailability.orderable(menu, LocalDateTime.now())) {
            throw new RuntimeException("Menu item is not available");
        }
        Cart cart = cartRepository.findByUser(user)
                .orElseGet(() -> cartRepository.save(
                        Cart.builder()
                                .user(user)
                                .items(new ArrayList<>())
                                .discountAmount(BigDecimal.ZERO)
                                .build()
                ));
        CartItem cartItem = cartItemRepository
                .findByCartIdAndMenuId(cart.getId(), menu.getId())
                .orElse(null);
        if (cartItem != null) {
            cartItem.setQuantity(
                    cartItem.getQuantity() + request.getQuantity()
            );
            cartItem.setSavedForLater(false);
            cartItemRepository.save(cartItem);
        } else {
            CartItem newItem = CartItem.builder()
                    .cart(cart)
                    .menu(menu)
                    .quantity(request.getQuantity())
                    .savedForLater(false)
                    .build();
            cartItemRepository.save(newItem);
        }
        return getCartResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse getCart() {
        User user = getAuthenticatedUser();
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Cart not found"));
        return getCartResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse removeFromCart(Long menuItemId) {
        User user = getAuthenticatedUser();
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Cart not found"));
        CartItem cartItem = cartItemRepository
                .findByCartIdAndMenuId(cart.getId(), menuItemId)
                .orElseThrow(() -> new RuntimeException(
                        "Item not found in cart"
                ));
        if (Boolean.TRUE.equals(cartItem.getSavedForLater())) {
            throw new RuntimeException("Item is saved for later, not in cart");
        }
        cartItemRepository.delete(cartItem);
        return getCartResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse updateQuantity(CartRequest request) {
        User user = getAuthenticatedUser();
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Cart not found"));
        CartItem cartItem = cartItemRepository
                .findByCartIdAndMenuId(
                        cart.getId(),
                        request.getMenuItemId()
                )
                .orElseThrow(() -> new RuntimeException(
                        "Item not found in cart"
                ));
        if (Boolean.TRUE.equals(cartItem.getSavedForLater())) {
            throw new RuntimeException("Cannot update quantity of a saved item");
        }
        if (!MenuAvailability.orderable(cartItem.getMenu(), LocalDateTime.now())) {
            throw new RuntimeException("Menu item is not available");
        }
        cartItem.setQuantity(request.getQuantity());
        cartItemRepository.save(cartItem);
        return getCartResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse saveForLater(Long menuItemId) {
        User user = getAuthenticatedUser();
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Cart not found"));
        CartItem cartItem = cartItemRepository
                .findByCartIdAndMenuId(cart.getId(), menuItemId)
                .orElseThrow(() -> new RuntimeException(
                        "Item not found in cart"
                ));
        if (Boolean.TRUE.equals(cartItem.getSavedForLater())) {
            throw new RuntimeException("Item is already saved for later");
        }
        cartItem.setSavedForLater(true);
        cartItemRepository.save(cartItem);
        return getCartResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse moveToCart(Long menuItemId) {
        User user = getAuthenticatedUser();
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Cart not found"));
        CartItem cartItem = cartItemRepository
                .findByCartIdAndMenuId(cart.getId(), menuItemId)
                .orElseThrow(() -> new RuntimeException(
                        "Saved item not found"
                ));
        if (!Boolean.TRUE.equals(cartItem.getSavedForLater())) {
            throw new RuntimeException("Item is not saved for later");
        }
        Menu menu = cartItem.getMenu();
        if (!MenuAvailability.orderable(menu, LocalDateTime.now())) {
            throw new RuntimeException("Menu item is not available");
        }
        cartItem.setSavedForLater(false);
        cartItemRepository.save(cartItem);
        return getCartResponse(cart);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CartItemResponse> getSavedItems() {
        User user = getAuthenticatedUser();
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Cart not found"));
        List<CartItem> savedItems =
                cartItemRepository.findByCartIdAndSavedForLaterTrue(cart.getId());
        List<CartItemResponse> responses = new ArrayList<>();
        for (CartItem item : savedItems) {
            responses.add(buildCartItemResponse(item));
        }
        return responses;
    }

    @Override
    @Transactional
    public CartResponse applyCoupon(String couponCode) {
        User user = getAuthenticatedUser();
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Cart not found"));
        Coupon coupon = couponRepository.findByCodeIgnoreCase(couponCode.trim())
                .orElseThrow(() -> new RuntimeException("Coupon not found with code: " + couponCode));
        if (!Boolean.TRUE.equals(coupon.getActive())) {
            throw new RuntimeException("This coupon is inactive");
        }
        LocalDate today = LocalDate.now();
        if (coupon.getStartDate() != null && today.isBefore(coupon.getStartDate())) {
            throw new RuntimeException("Coupon is not valid yet");
        }
        if (coupon.getExpiryDate() != null && today.isAfter(coupon.getExpiryDate())) {
            throw new RuntimeException("Coupon has expired");
        }
        if (coupon.getUsageLimit() != null &&
                coupon.getUsedCount() != null &&
                coupon.getUsedCount() >= coupon.getUsageLimit()) {
            throw new RuntimeException("Coupon usage limit has been reached");
        }
        BigDecimal subtotal = calculateActiveSubtotal(cart.getId());
        if (subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Cart is empty. Add items before applying a coupon");
        }
        if (coupon.getMinimumOrderAmount() != null &&
                subtotal.compareTo(coupon.getMinimumOrderAmount()) < 0) {
            throw new RuntimeException(
                    "Minimum order amount of ₹" + coupon.getMinimumOrderAmount() +
                    " required to apply this coupon"
            );
        }
        BigDecimal discount = computeDiscount(coupon, subtotal);
        cart.setAppliedCoupon(coupon);
        cart.setDiscountAmount(discount);
        cartRepository.save(cart);
        return getCartResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse removeCoupon() {
        User user = getAuthenticatedUser();
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Cart not found"));
        if (cart.getAppliedCoupon() == null) {
            throw new RuntimeException("No coupon is currently applied to the cart");
        }
        cart.setAppliedCoupon(null);
        cart.setDiscountAmount(BigDecimal.ZERO);
        cartRepository.save(cart);
        return getCartResponse(cart);
    }

    @Override
    @Transactional
    public CartResponse updateSpecialInstructions(SpecialInstructionsRequest request) {
        User user = getAuthenticatedUser();
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Cart not found"));
        String cooking = request.getCookingInstructions() != null ? request.getCookingInstructions().trim() : null;
        String delivery = request.getDeliveryInstructions() != null ? request.getDeliveryInstructions().trim() : null;
        cart.setCookingInstructions(cooking != null && !cooking.isEmpty() ? cooking : null);
        cart.setDeliveryInstructions(delivery != null && !delivery.isEmpty() ? delivery : null);
        cartRepository.save(cart);
        return getCartResponse(cart);
    }

    @Override
    @Transactional
    public OrderSummaryResponse getOrderSummary() {
        User user = getAuthenticatedUser();
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Cart not found"));
        CartResponse cartResponse = getCartResponse(cart);
        if (cartResponse.getItems().isEmpty()) {
            throw new RuntimeException("Cart is empty. Cannot generate order summary");
        }
        String firstName = user.getFirstName() != null ? user.getFirstName().trim() : "";
        String lastName = user.getLastName() != null ? user.getLastName().trim() : "";
        String customerName = (firstName + " " + lastName).trim();
        if (customerName.isEmpty()) {
            customerName = user.getEmail();
        }
        return OrderSummaryResponse.builder()
                .customerId(user.getId())
                .customerName(customerName)
                .customerEmail(user.getEmail())
                .customerPhone(null)
                .cartId(cart.getId())
                .items(cartResponse.getItems())
                .totalItems(cartResponse.getTotalItems())
                .subtotal(cartResponse.getSubtotal())
                .couponCode(cartResponse.getCouponCode())
                .discountAmount(cartResponse.getDiscountAmount())
                .taxRate(cartResponse.getTaxRate())
                .cgst(cartResponse.getCgst())
                .sgst(cartResponse.getSgst())
                .taxAmount(cartResponse.getTaxAmount())
                .deliveryCharge(cartResponse.getDeliveryCharge())
                .cookingInstructions(cart.getCookingInstructions())
                .deliveryInstructions(cart.getDeliveryInstructions())
                .finalAmount(cartResponse.getFinalAmount())
                .estimatedDeliveryTime("35-45 mins")
                .generatedAt(LocalDateTime.now())
                .build();
    }

    @Override
    @Transactional
    public OrderResponse checkout(CheckoutRequest request) {
        User user = getAuthenticatedUser();

        // Repeated clicks must not create multiple orders from the same cart.
        // The write lock is held until this checkout transaction commits.
        Cart cart = cartRepository.findForCheckoutByUserId(user.getId())
                .orElseThrow(() -> new RuntimeException("Cart not found"));
        List<CartItem> cartItems = cartItemRepository.findByCartId(cart.getId());
        List<CartItem> activeItems = new ArrayList<>();
        for (CartItem item : cartItems) {
            if (!Boolean.TRUE.equals(item.getSavedForLater())) {
                activeItems.add(item);
            }
        }
        if (activeItems.isEmpty()) {
            throw new RuntimeException("Your cart is empty. Please add items before checking out.");
        }
        // CartItem identity IDs track addition order. Keep the saved order items
        // in that sequence so the first item's thumbnail survives refresh/login.
        activeItems.sort(Comparator.comparing(CartItem::getId));
        for (CartItem item : activeItems) {
            Menu menu = item.getMenu();
            if (!MenuAvailability.orderable(menu, LocalDateTime.now())) {
                throw new RuntimeException("Item '" + menu.getName() + "' is currently unavailable. Please update your cart.");
            }
        }
        CartResponse cartResponse = getCartResponse(cart);

        // The saved financial snapshot is authoritative. The client cannot
        // choose full COD or send its own total/advance amount.
        BigDecimal total = cartResponse.getFinalAmount()
                .setScale(2, RoundingMode.UNNECESSARY);
        BigDecimal requiredAdvance = CheckoutAdvancePolicy.requiredAdvance(total);
        BigDecimal balanceAfterAdvance = CheckoutAdvancePolicy.remainingBalance(total);

        // Both installments must meet this application's minimum payment amount.
        if (requiredAdvance.compareTo(BigDecimal.ONE) < 0
                || balanceAfterAdvance.compareTo(BigDecimal.ONE) < 0) {
            throw new IllegalStateException("Order total is too small for the advance payment plan.");
        }

        String datePrefix = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String shortId = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String orderNumber = "GK-" + datePrefix + "-" + shortId;
        Order order = Order.builder()
                .customerId(user.getId())
                .user(user)
                .orderNumber(orderNumber)
                .deliveryAddress(request.getDeliveryAddress().trim())
                .contactPhone(request.getContactPhone().trim())
                .subtotal(cartResponse.getSubtotal())
                .couponCode(cartResponse.getCouponCode())
                .discountAmount(cartResponse.getDiscountAmount())
                .taxRate(cartResponse.getTaxRate())
                .cgst(cartResponse.getCgst())
                .sgst(cartResponse.getSgst())
                .taxAmount(cartResponse.getTaxAmount())
                .deliveryCharge(cartResponse.getDeliveryCharge())
                .totalAmount(total)
                .status(OrderStatus.PLACED)
                // Deliberately not CASH_ON_DELIVERY: the existing admin
                // controller holds this order until its advance gate is added.
                .paymentMethod(PaymentMethod.RAZORPAY_ADVANCE_COD)
                .cookingInstructions(cart.getCookingInstructions())
                .deliveryInstructions(cart.getDeliveryInstructions())
                .orderDate(LocalDateTime.now())
                .items(new ArrayList<>())
                .build();
        List<OrderItemResponse> orderItemResponses = new ArrayList<>();
        for (CartItem ci : activeItems) {
            BigDecimal unitPrice = ci.getMenu().getPrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(ci.getQuantity()));
            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .menu(ci.getMenu())
                    .itemName(ci.getMenu().getName())
                    .unitPrice(unitPrice)
                    .quantity(ci.getQuantity())
                    .totalPrice(lineTotal)
                    .build();
            order.getItems().add(orderItem);
            orderItemResponses.add(OrderItemResponse.builder()
                    .orderItemId(null)
                    .menuItemId(ci.getMenu().getId())
                    .menuItemName(ci.getMenu().getName())
                    .unitPrice(unitPrice)
                    .quantity(ci.getQuantity())
                    .totalPrice(lineTotal)
                    .build());
        }
        Order savedOrder = orderRepository.save(order);
        if (cart.getAppliedCoupon() != null) {
            Coupon coupon = cart.getAppliedCoupon();
            int currentUsed = coupon.getUsedCount() != null ? coupon.getUsedCount() : 0;
            coupon.setUsedCount(currentUsed + 1);
            couponRepository.save(coupon);
        }
        cartItemRepository.deleteAll(activeItems);
        cart.setAppliedCoupon(null);
        cart.setDiscountAmount(BigDecimal.ZERO);
        cart.setCookingInstructions(null);
        cart.setDeliveryInstructions(null);
        cartRepository.save(cart);
        // This order is saved but its advance has not been verified.
        // Do not send an order-confirmation email at this point.
        // The confirmation notification belongs to the later verified
        // payment/admin confirmation workflow.
        String firstName = user.getFirstName() != null ? user.getFirstName().trim() : "";
        String lastName = user.getLastName() != null ? user.getLastName().trim() : "";
        String customerName = (firstName + " " + lastName).trim();
        if (customerName.isEmpty()) {
            customerName = user.getEmail();
        }
        return OrderResponse.builder()
                .orderId(savedOrder.getId())
                .orderNumber(savedOrder.getOrderNumber())
                .customerId(user.getId())
                .customerName(customerName)
                .customerEmail(user.getEmail())
                .contactPhone(savedOrder.getContactPhone())
                .deliveryAddress(savedOrder.getDeliveryAddress())
                .items(orderItemResponses)
                .totalItems(cartResponse.getTotalItems())
                .subtotal(savedOrder.getSubtotal())
                .couponCode(savedOrder.getCouponCode())
                .discountAmount(savedOrder.getDiscountAmount())
                .taxRate(savedOrder.getTaxRate())
                .cgst(savedOrder.getCgst())
                .sgst(savedOrder.getSgst())
                .taxAmount(savedOrder.getTaxAmount())
                .deliveryCharge(savedOrder.getDeliveryCharge())
                .totalAmount(savedOrder.getTotalAmount())
                .paymentOrderType(PaymentOrderType.CHECKOUT_ORDER)
                .paymentStatus(PaymentStatus.UNPAID)
                .requiredAdvanceAmount(requiredAdvance)
                .advancePaidAmount(BigDecimal.ZERO.setScale(2))
                .remainingBalanceAmount(savedOrder.getTotalAmount())
                .balanceAfterAdvance(balanceAfterAdvance)
                .status(savedOrder.getStatus())
                .paymentMethod(savedOrder.getPaymentMethod())
                .cookingInstructions(savedOrder.getCookingInstructions())
                .deliveryInstructions(savedOrder.getDeliveryInstructions())
                .orderDate(savedOrder.getOrderDate())
                .estimatedDeliveryTime("35-45 mins after confirmation")
                .build();
    }

    @Override
    @Transactional
    public CartResponse clearCart() {
        User user = getAuthenticatedUser();
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Cart not found"));
        List<CartItem> cartItems = cartItemRepository.findByCartId(cart.getId());
        List<CartItem> activeItems = new ArrayList<>();
        for (CartItem item : cartItems) {
            if (!Boolean.TRUE.equals(item.getSavedForLater())) {
                activeItems.add(item);
            }
        }
        if (!activeItems.isEmpty()) {
            cartItemRepository.deleteAll(activeItems);
        }
        cart.setAppliedCoupon(null);
        cart.setDiscountAmount(BigDecimal.ZERO);
        cart.setCookingInstructions(null);
        cart.setDeliveryInstructions(null);
        cartRepository.save(cart);
        return getCartResponse(cart);
    }
    // ==========================================
    // CART VALIDATION - FEATURE #83
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public CartValidationResponse validateCart() {
        User user = getAuthenticatedUser();
        Cart cart = cartRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Cart not found"));
        List<CartItem> cartItems = cartItemRepository.findByCartId(cart.getId());
        List<CartItem> activeItems = new ArrayList<>();
        for (CartItem item : cartItems) {
            if (!Boolean.TRUE.equals(item.getSavedForLater())) {
                activeItems.add(item);
            }
        }
        List<CartIssueResponse> itemIssues = new ArrayList<>();
        for (CartItem item : activeItems) {
            Menu menu = item.getMenu();
            if (!Boolean.TRUE.equals(menu.getActive())) {
                itemIssues.add(CartIssueResponse.builder()
                        .menuItemId(menu.getId())
                        .menuItemName(menu.getName())
                        .issueType("INACTIVE")
                        .message("This item is currently inactive and cannot be ordered.")
                        .build());
            } else if (!Boolean.TRUE.equals(menu.getAvailable())) {
                itemIssues.add(CartIssueResponse.builder()
                        .menuItemId(menu.getId())
                        .menuItemName(menu.getName())
                        .issueType("UNAVAILABLE")
                        .message("This item is currently unavailable.")
                        .build());
            } else if (Boolean.TRUE.equals(menu.getOutOfStock())) {
                itemIssues.add(CartIssueResponse.builder()
                        .menuItemId(menu.getId())
                        .menuItemName(menu.getName())
                        .issueType("OUT_OF_STOCK")
                        .message("This item is currently out of stock.")
                        .build());
            } else if (!MenuAvailability.orderable(menu, LocalDateTime.now())) {
                itemIssues.add(CartIssueResponse.builder()
                        .menuItemId(menu.getId())
                        .menuItemName(menu.getName())
                        .issueType("UNAVAILABLE")
                        .message("This item is outside its availability window or has no valid price.")
                        .build());
            }
        }
        boolean couponValid = true;
        String couponCode = null;
        String couponIssue = null;
        if (cart.getAppliedCoupon() != null) {
            Coupon coupon = cart.getAppliedCoupon();
            couponCode = coupon.getCode();
            LocalDate today = LocalDate.now();
            BigDecimal subtotal = calculateActiveSubtotal(cart.getId());
            if (!Boolean.TRUE.equals(coupon.getActive())) {
                couponValid = false;
                couponIssue = "Coupon is inactive.";
            } else if (coupon.getStartDate() != null && today.isBefore(coupon.getStartDate())) {
                couponValid = false;
                couponIssue = "Coupon is not valid yet.";
            } else if (coupon.getExpiryDate() != null && today.isAfter(coupon.getExpiryDate())) {
                couponValid = false;
                couponIssue = "Coupon has expired.";
            } else if (coupon.getUsageLimit() != null &&
                    coupon.getUsedCount() != null &&
                    coupon.getUsedCount() >= coupon.getUsageLimit()) {
                couponValid = false;
                couponIssue = "Coupon global usage limit reached.";
            } else if (coupon.getMinimumOrderAmount() != null &&
                    subtotal.compareTo(coupon.getMinimumOrderAmount()) < 0) {
                couponValid = false;
                couponIssue = "Cart subtotal is below minimum required amount of ₹" + coupon.getMinimumOrderAmount();
            }
        }
        boolean isValid = itemIssues.isEmpty() && couponValid && !activeItems.isEmpty();
        boolean canProceedToCheckout = itemIssues.isEmpty() && !activeItems.isEmpty();
        return CartValidationResponse.builder()
                .isValid(isValid)
                .canProceedToCheckout(canProceedToCheckout)
                .totalActiveItems(activeItems.size())
                .itemIssues(itemIssues)
                .couponValid(couponValid)
                .couponCode(couponCode)
                .couponIssue(couponIssue)
                .build();
    }

    private BigDecimal calculateActiveSubtotal(Long cartId) {
        List<CartItem> cartItems = cartItemRepository.findByCartId(cartId);
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem item : cartItems) {
            if (Boolean.TRUE.equals(item.getSavedForLater())) {
                continue;
            }
            BigDecimal itemTotal = item.getMenu().getPrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()));
            subtotal = subtotal.add(itemTotal);
        }
        return subtotal;
    }

    private BigDecimal computeDiscount(Coupon coupon, BigDecimal subtotal) {
        BigDecimal discount = BigDecimal.ZERO;
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = subtotal
                    .multiply(coupon.getDiscountValue())
                    .divide(HUNDRED, 2, RoundingMode.HALF_UP);
            if (coupon.getMaximumDiscount() != null &&
                    discount.compareTo(coupon.getMaximumDiscount()) > 0) {
                discount = coupon.getMaximumDiscount();
            }
        } else if (coupon.getDiscountType() == DiscountType.FIXED) {
            discount = coupon.getDiscountValue();
        }
        if (discount.compareTo(subtotal) > 0) {
            discount = subtotal;
        }
        return discount;
    }

    private CartItemResponse buildCartItemResponse(CartItem item) {
        BigDecimal unitPrice = item.getMenu().getPrice();
        BigDecimal totalPrice =
                unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()));
        return CartItemResponse.builder()
                .cartItemId(item.getId())
                .menuItemId(item.getMenu().getId())
                .menuItemName(item.getMenu().getName())
                .imageUrl(item.getMenu().getImageUrl())
                .unitPrice(unitPrice)
                .quantity(item.getQuantity())
                .totalPrice(totalPrice)
                .build();
    }

    private CartResponse getCartResponse(Cart cart) {
        List<CartItem> cartItems =
                cartItemRepository.findByCartId(cart.getId());
        List<CartItemResponse> itemResponses = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        int totalItems = 0;
        for (CartItem item : cartItems) {
            if (Boolean.TRUE.equals(item.getSavedForLater())) {
                continue;
            }
            CartItemResponse itemResponse = buildCartItemResponse(item);
            subtotal = subtotal.add(itemResponse.getTotalPrice());
            totalItems += item.getQuantity();
            itemResponses.add(itemResponse);
        }
        BigDecimal discount = BigDecimal.ZERO;
        String couponCode = null;
        if (cart.getAppliedCoupon() != null) {
            Coupon coupon = cart.getAppliedCoupon();
            couponCode = coupon.getCode();
            boolean minMet = (coupon.getMinimumOrderAmount() == null) ||
                    (subtotal.compareTo(coupon.getMinimumOrderAmount()) >= 0);
            if (minMet && subtotal.compareTo(BigDecimal.ZERO) > 0) {
                discount = computeDiscount(coupon, subtotal);
            } else {
                discount = BigDecimal.ZERO;
            }
            cart.setDiscountAmount(discount);
            cartRepository.save(cart);
        }
        BigDecimal taxableBase = subtotal.subtract(discount);
        if (taxableBase.compareTo(BigDecimal.ZERO) < 0) {
            taxableBase = BigDecimal.ZERO;
        }
        BigDecimal cgst = BigDecimal.ZERO;
        BigDecimal sgst = BigDecimal.ZERO;
        BigDecimal totalTax = BigDecimal.ZERO;
        if (taxableBase.compareTo(BigDecimal.ZERO) > 0) {
            cgst = taxableBase.multiply(CGST_RATE).divide(HUNDRED, 2, RoundingMode.HALF_UP);
            sgst = taxableBase.multiply(SGST_RATE).divide(HUNDRED, 2, RoundingMode.HALF_UP);
            totalTax = cgst.add(sgst);
        }
        BigDecimal deliveryCharge = BigDecimal.ZERO;
        if (subtotal.compareTo(BigDecimal.ZERO) > 0) {
            if (subtotal.compareTo(FREE_DELIVERY_THRESHOLD) < 0) {
                deliveryCharge = DELIVERY_FEE;
            } else {
                deliveryCharge = BigDecimal.ZERO;
            }
        }
        BigDecimal finalAmount = taxableBase.add(totalTax).add(deliveryCharge);
        return CartResponse.builder()
                .cartId(cart.getId())
                .userId(cart.getUser().getId())
                .items(itemResponses)
                .totalItems(totalItems)
                .subtotal(subtotal)
                .couponCode(couponCode)
                .discountAmount(discount)
                .taxRate(GST_RATE)
                .cgst(cgst)
                .sgst(sgst)
                .taxAmount(totalTax)
                .deliveryCharge(deliveryCharge)
                .cookingInstructions(cart.getCookingInstructions())
                .deliveryInstructions(cart.getDeliveryInstructions())
                .finalAmount(finalAmount)
                .createdAt(cart.getCreatedAt())
                .updatedAt(cart.getUpdatedAt())
                .build();
    }
}
