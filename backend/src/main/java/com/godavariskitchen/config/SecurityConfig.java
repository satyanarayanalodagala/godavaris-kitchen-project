package com.godavariskitchen.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.godavariskitchen.security.JwtAccessDeniedHandler;
import com.godavariskitchen.security.JwtAuthenticationEntryPoint;
import com.godavariskitchen.security.JwtAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final JwtAccessDeniedHandler jwtAccessDeniedHandler;
    private final String allowedCorsOrigins;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint,
            JwtAccessDeniedHandler jwtAccessDeniedHandler,
            @Value("${app.cors.allowed-origins:http://localhost:4200,http://127.0.0.1:4200}") String allowedCorsOrigins) {

        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.jwtAuthenticationEntryPoint = jwtAuthenticationEntryPoint;
        this.jwtAccessDeniedHandler = jwtAccessDeniedHandler;
        this.allowedCorsOrigins = allowedCorsOrigins;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                .cors(Customizer.withDefaults())

                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth

                        // ==========================================
                        // MODULE 20: SWAGGER / OPENAPI DOCS (#305)
                        // ==========================================
                        .requestMatchers(
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html"
                        ).permitAll()
                        
                        
                     // ==========================================
                        // MODULE 20: HEALTH CHECK
                        // ==========================================
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/health/**"
                        ).permitAll()
                        // Public profile picture files
                        .requestMatchers(
                                "/uploads/profile-pictures/**"
                        ).permitAll()

                        // Public review image files
                        .requestMatchers(
                                "/uploads/review-images/**"
                        ).permitAll()

                        // ==========================================
                        // MODULE 15: REVIEWS & RATINGS
                        // ==========================================

                        // Public approved restaurant reviews and rating summary
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/reviews/restaurant",
                                "/api/reviews/restaurant/recent",
                                "/api/reviews/restaurant/average"
                        ).permitAll()

                        // Customer review history
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/reviews/restaurant/my-reviews"
                        ).hasRole("CUSTOMER")

                        // Customer restaurant review submission and update
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/reviews/restaurant"
                        ).hasRole("CUSTOMER")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/reviews/restaurant/*"
                        ).hasRole("CUSTOMER")

                        // Customer review image upload and deletion
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/reviews/menu/*/images",
                                "/api/reviews/restaurant/*/images"
                        ).hasRole("CUSTOMER")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/reviews/images/*"
                        ).hasRole("CUSTOMER")

                        // Manager replies
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/reviews/menu/*/reply",
                                "/api/reviews/restaurant/*/reply"
                        ).hasRole("MANAGER")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/reviews/replies/*"
                        ).hasRole("MANAGER")

                        // Customer likes and unlikes
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/reviews/menu/*/likes",
                                "/api/reviews/restaurant/*/likes"
                        ).hasRole("CUSTOMER")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/reviews/menu/*/likes",
                                "/api/reviews/restaurant/*/likes"
                        ).hasRole("CUSTOMER")

                        // Customer review reports
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/reviews/menu/*/reports",
                                "/api/reviews/restaurant/*/reports"
                        ).hasRole("CUSTOMER")

                        // Manager report and restaurant-review moderation
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/reviews/reports/*/status",
                                "/api/reviews/restaurant/*/status"
                        ).hasRole("MANAGER")


                     // Public customer authentication
                     .requestMatchers(
                             "/api/customer/register",
                             "/api/customer/login",
                             "/api/customer/google-login",
                             "/api/customer/google-register",
                             "/api/customer/verify-email",
                             "/api/customer/forgot-password",
                             "/api/customer/reset-password"
                     ).permitAll()


                        // Public token refresh
                        .requestMatchers(
                                "/api/customer/refresh"
                        ).permitAll()

                        // Public admin login
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/admin/login"
                        ).permitAll()

                        // Public delivery partner login (#164)
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/delivery/login"
                        ).permitAll()

                        // Public restaurant manager login (#179)
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/manager/login"
                        ).permitAll()

                        // ==========================================
                        // MODULE 14: CUSTOMER SUPPORT CENTER (#217 - #231)
                        // ==========================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/support/faqs",
                                "/api/support/faqs/active",
                                "/api/support/categories"
                        ).permitAll()

                        .requestMatchers(
                                "/api/admin/support/**"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers(
                                "/api/support/**"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        // ==========================================
                        // MODULE 17: REPORTS & ANALYTICS (#259 - #276)
                        // ==========================================
                        .requestMatchers(
                                "/api/admin/reports/**"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        // ==========================================
                        // MODULE 18: RESTAURANT CMS (#277 - #288)
                        // ==========================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/cms/**"
                        ).permitAll()

                        .requestMatchers(
                                "/api/admin/cms/**"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        // ==========================================
                        // MODULE 19: SYSTEM SETTINGS (#289 - #304)
                        // ==========================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/settings/public"
                        ).permitAll()

                        .requestMatchers(
                                "/api/admin/settings/**"
                        ).hasRole("ADMIN")

                        // ==========================================
                        // MODULE 13: ADMINISTRATION APIs (#199 - #216)
                        // ==========================================
                        .requestMatchers(
                                "/api/admin/**"
                        ).hasRole("ADMIN")

                        // MENU
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/menu/**"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/menu"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/menu/**"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/menu/**"
                        ).hasRole("ADMIN")

                        // FOOD CATEGORIES - FEATURE #52
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/menu-categories"
                        ).permitAll()

                        // HERO BANNER
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/hero-banners"
                        ).permitAll()

                        .requestMatchers(
                                "/api/hero-banners/**"
                        ).hasRole("ADMIN")

                        // RESTAURANT NAME
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/restaurant-name"
                        ).permitAll()

                        // TAGLINE
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/tagline"
                        ).permitAll()

                        // ==========================================
                        // MODULE 6: PUBLIC LOOKUPS (#84, #85, #87, #89, #90, #98, #101, #102)
                        // ==========================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/tables/available",
                                "/api/tables/vip",
                                "/api/tables/outdoor",
                                "/api/tables/*/validate-capacity",
                                "/api/reserve-table/time-slots"
                        ).permitAll()

                        // Capacity checks are available after login, matching the controller.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/reserve-table/capacity-check"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        // Permit guest validation for pre-booking inquiries
                        .requestMatchers(
                                "/api/reserve-table/validate-guests"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/tables/**"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/tables/**"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/tables/**"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/tables/**"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/tables/**"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        // ==========================================
                        // FEATURE #86: AUTO TABLE ALLOCATION
                        // ==========================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/reserve-table/*/auto-allocate"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        // ==========================================
                        // FEATURE #88: RESERVATION CALENDAR
                        // ==========================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/reserve-table/calendar"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        // ==========================================
                        // FEATURE #95: RESERVATION REMINDER
                        // ==========================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/reserve-table/send-reminders"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        // ==========================================
                        // FEATURE #96: WAITLIST MANAGEMENT
                        // ==========================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/waitlist"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/waitlist"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/waitlist/customer/**"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/waitlist/**"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/waitlist/*/cancel"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/waitlist/*/promote"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        // ==========================================
                        // RESERVE TABLE CRUD & FEATURE LIFECYCLES
                        // ==========================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/reserve-table"
                        ).hasAnyRole("CUSTOMER", "ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/reserve-table"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/reserve-table/customer/**"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/reserve-table/qr/scan"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/reserve-table/*/qr"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/reserve-table/**"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/reserve-table/*/confirm"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/reserve-table/*/cancel"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        // FEATURE #99: CHECK-IN
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/reserve-table/*/check-in"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        // FEATURE #100: DINING COMPLETION / CHECKOUT
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/reserve-table/*/complete"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        // FEATURE #103: SPECIAL REQUESTS
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/reserve-table/*/special-request"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/reserve-table/**"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/reserve-table/**"
                        ).hasRole("ADMIN")

                        // ==========================================
                        // MODULE 7: DINE-IN ORDER MANAGEMENT (#104 - #115)
                        // ==========================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/dine-in-orders/pre-order",
                                "/api/dine-in-orders",
                                "/api/dine-in-orders/*/feedback",
                                "/api/dine-in-orders/*/reorder"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        // Staff record offline remaining payments. Customers use verified online checkout.
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/dine-in-orders/*/pay-remaining"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/dine-in-orders/kitchen-queue"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/dine-in-orders/*/status",
                                "/api/dine-in-orders/*/invoice",
                                "/api/dine-in-orders/customer/**",
                                "/api/dine-in-orders/table/*/bill"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/dine-in-orders/*/ready",
                                "/api/dine-in-orders/*/serve"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        // ==========================================
                        // MODULE 8: HOME DELIVERY MANAGEMENT (#116 - #133)
                        // ==========================================
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/deliveries/zones",
                                "/api/deliveries/check-radius",
                                "/api/deliveries/calculate-charges"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/deliveries/zones"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/deliveries/addresses",
                                "/api/deliveries/dispatch",
                                "/api/deliveries/*/feedback",
                                "/api/deliveries/*/reorder",
                                "/api/deliveries/*/confirm-receipt"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/deliveries/addresses/*/default",
                                "/api/deliveries/*/schedule",
                                "/api/deliveries/*/reschedule",
                                "/api/deliveries/*/instructions",
                                "/api/deliveries/*/cancel"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/deliveries/*/assign-driver"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/deliveries/*/location"
                        ).hasAnyRole("DELIVERY_PARTNER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/deliveries/*/verify-otp"
                        ).hasAnyRole("DELIVERY_PARTNER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/deliveries/*/regenerate-otp"
                        ).hasAnyRole("CUSTOMER", "DELIVERY_PARTNER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/deliveries/addresses/customer/**",
                                "/api/deliveries/history/customer/**",
                                "/api/deliveries/*/track",
                                "/api/deliveries/*/eta",
                                "/api/deliveries/*/timeline",
                                "/api/deliveries/*/delivered-status",
                                "/api/deliveries/*/feedback",
                                "/api/deliveries/*/confirmation"
                        ).hasAnyRole("CUSTOMER", "DELIVERY_PARTNER", "ADMIN", "MANAGER")

                        // ==========================================
                        // MODULE 9: PAYMENT MANAGEMENT (#134 - #148)
                        // ==========================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/payments/webhook/razorpay"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/payments/*/refund",
                                "/api/payments/*/partial"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/payments/initiate",
                                "/api/payments/verify-signature",
                                "/api/payments/*/retry",
                                "/api/payments/*/record-failure",
                                "/api/payments/*/invoice/email",
                                "/api/payments/*/whatsapp-confirmation",
                                "/api/payments/*/whatsapp/confirm"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/payments/**"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        // ==========================================
                        // MODULE 11: DELIVERY PARTNER MANAGEMENT (#164 - #178)
                        // ==========================================
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/delivery/partners/register"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/delivery/assignments"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/delivery/assignments/*/rating"
                        ).hasAnyRole("CUSTOMER", "ADMIN", "MANAGER")

                        .requestMatchers(
                                "/api/delivery/**"
                        ).hasAnyRole("DELIVERY_PARTNER", "ADMIN", "MANAGER")

                        // ORDER ONLINE
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/order-online"
                        ).hasRole("CUSTOMER")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/order-online"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/order-online/*"
                        ).hasAnyRole("CUSTOMER", "ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/order-online/customer/**"
                        ).hasAnyRole("CUSTOMER", "ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/order-online/*"
                        ).hasRole("CUSTOMER")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/order-online/*/confirm"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/order-online/*/cancel"
                        ).hasAnyRole("CUSTOMER", "ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/order-online/**"
                        ).hasRole("ADMIN")

                        // WHY CHOOSE US - FEATURE #39
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/why-choose-us/active"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/why-choose-us"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/why-choose-us/*"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/why-choose-us"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/why-choose-us/**"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/why-choose-us/**"
                        ).hasRole("ADMIN")

                        // ABOUT RESTAURANT - FEATURE #44
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/about-restaurant/active"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/about-restaurant"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/about-restaurant/*"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/about-restaurant"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/about-restaurant/**"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/about-restaurant/**"
                        ).hasRole("ADMIN")

                        // RESTAURANT STORY - FEATURE #45
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/restaurant-stories/active"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/restaurant-stories"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/restaurant-stories/*"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/restaurant-stories"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/restaurant-stories/**"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/restaurant-stories/**"
                        ).hasRole("ADMIN")

                        // GALLERY PREVIEW - FEATURE #46
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/gallery-previews/active"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/gallery-previews"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/gallery-previews/*"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/gallery-previews"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/gallery-previews/**"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/gallery-previews/**"
                        ).hasRole("ADMIN")

                        // CUSTOMER TESTIMONIALS - FEATURE #47
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/customer-testimonials/active"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/customer-testimonials"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/customer-testimonials/*"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/customer-testimonials"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/customer-testimonials/**"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/customer-testimonials/**"
                        ).hasRole("ADMIN")

                        // RESTAURANT SERVICES - FEATURE #48
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/restaurant-services/active"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/restaurant-services"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/restaurant-services/*"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/restaurant-services"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/restaurant-services/**"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/restaurant-services/**"
                        ).hasRole("ADMIN")

                        // GOOGLE MAPS - FEATURE #49
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/google-maps/active"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/google-maps"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/google-maps/*"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/google-maps"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/google-maps/**"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/google-maps/**"
                        ).hasRole("ADMIN")

                        // OPENING HOURS - FEATURE #50
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/opening-hours/active"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/opening-hours"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/opening-hours/*"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/opening-hours"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/opening-hours/**"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/opening-hours/**"
                        ).hasRole("ADMIN")

                        // CONTACT INFORMATION / FOOTER - FEATURE #51
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/contact-information/active"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/contact-information"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/contact-information/*"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/contact-information"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/contact-information/**"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/contact-information/**"
                        ).hasRole("ADMIN")

                        // CUSTOMER APIs
                        .requestMatchers(
                                "/api/customer/**"
                        ).hasRole("CUSTOMER")

                        // MANAGER APIs (#179 - #198)
                        .requestMatchers(
                                "/api/manager/**"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        // EVERYTHING ELSE REQUIRES AUTHENTICATION
                        .anyRequest().authenticated()
                )

                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                        .accessDeniedHandler(jwtAccessDeniedHandler)
                )

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        // Origins come from CORS_ALLOWED_ORIGINS (comma-separated).
        // Production example: https://godavaris-kitchen.vercel.app,http://localhost:4200
        configuration.setAllowedOrigins(
                Arrays.stream(allowedCorsOrigins.split(","))
                        .map(String::trim)
                        .filter(origin -> !origin.isEmpty())
                        .toList());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Requested-With"));
        configuration.setExposedHeaders(List.of("Authorization"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration) throws Exception {

        return configuration.getAuthenticationManager();
    }
}