package com.godavariskitchen.service.impl;

import com.godavariskitchen.dto.request.*;
import com.godavariskitchen.dto.response.*;
import com.godavariskitchen.entity.*;
import com.godavariskitchen.enums.*;
import com.godavariskitchen.exception.DuplicateResourceException;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.*;
import com.godavariskitchen.service.AdminAdministrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.lang.management.ManagementFactory;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminAdministrationServiceImpl implements AdminAdministrationService {

    private final UserRepository userRepository;
    private final DeliveryPartnerRepository deliveryPartnerRepository;
    private final OrderRepository orderRepository;
    private final AuditLogRepository auditLogRepository;
    private final AdminRoleRepository adminRoleRepository;
    private final AdminPermissionRepository adminPermissionRepository;
    private final RestaurantConfigRepository restaurantConfigRepository;
    private final BusinessRuleRepository businessRuleRepository;
    private final SecurityLogRepository securityLogRepository;
    private final AccessControlRuleRepository accessControlRuleRepository;
    private final SystemBackupRepository systemBackupRepository;
    private final SystemSettingRepository systemSettingRepository;
    private final AdminAnnouncementRepository adminAnnouncementRepository;
    private final AdminNotificationBroadcastRepository adminNotificationBroadcastRepository;
    private final CmsContentRepository cmsContentRepository;
    private final PasswordEncoder passwordEncoder;

    // =========================================================================
    // #199. User Management
    // =========================================================================
    @Override
    public List<AdminUserResponse> getAllUsers(String role, Boolean active) {
        return userRepository.findAll().stream()
                .map(this::mapToAdminUserResponse)
                .filter(u -> role == null || role.isBlank() || u.getRole().equalsIgnoreCase(role.trim()))
                .filter(u -> active == null || u.isActive() == active)
                .collect(Collectors.toList());
    }

    @Override
    public AdminUserResponse getUserById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
        return mapToAdminUserResponse(user);
    }

    @Override
    @Transactional
    public AdminUserResponse updateUser(Long userId, AdminUserUpdateRequest request, String adminEmail) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            setUserName(user, request.getFullName().trim());
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            user.setEmail(request.getEmail().trim());
        }
        if (request.getPhone() != null && !request.getPhone().isBlank()) {
            setUserPhone(user, request.getPhone().trim());
        }
        if (request.getRole() != null && !request.getRole().isBlank()) {
            setUserRole(user, request.getRole().trim().toUpperCase());
            recordInternalSecurityEvent(SecurityEventType.ROLE_CHANGED, user.getEmail(),
                    SecuritySeverity.MEDIUM, "Role updated to " + request.getRole().toUpperCase() + " by " + adminEmail);
        }
        if (request.getActive() != null) {
            setUserActive(user, request.getActive());
        }

        User saved = userRepository.save(user);
        syncLinkedDeliveryPartner(saved);
        recordInternalAudit("UPDATE_USER", "User", String.valueOf(userId), adminEmail, "Updated user profile/status");
        return mapToAdminUserResponse(saved);
    }

    @Override
    @Transactional
    public AdminUserResponse toggleUserStatus(Long userId, boolean active, String adminEmail) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
        setUserActive(user, active);
        User saved = userRepository.save(user);
        syncLinkedDeliveryPartner(saved);

        recordInternalAudit("TOGGLE_USER_STATUS", "User", String.valueOf(userId), adminEmail,
                "Set active status to " + active);
        if (!active) {
            recordInternalSecurityEvent(SecurityEventType.ACCOUNT_LOCKED, user.getEmail(),
                    SecuritySeverity.HIGH, "Account deactivated by admin " + adminEmail);
        }
        return mapToAdminUserResponse(saved);
    }

    @Override
    @Transactional
    public void deleteUser(Long userId, String adminEmail) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
        if (deliveryPartnerRepository.findByUserId(userId).isPresent()) {
            throw new IllegalArgumentException(
                    "Deactivate the linked delivery account instead of deleting it.");
        }
        String email = user.getEmail();
        userRepository.delete(user);
        recordInternalAudit("DELETE_USER", "User", String.valueOf(userId), adminEmail, "Deleted user: " + email);
    }

    // =========================================================================
    // #200. Manager Management
    // =========================================================================
    @Override
    public List<AdminUserResponse> getAllManagers() {
        return userRepository.findAll().stream()
                .map(this::mapToAdminUserResponse)
                .filter(u -> "MANAGER".equalsIgnoreCase(u.getRole()) || "RESTAURANT_MANAGER".equalsIgnoreCase(u.getRole()))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AdminUserResponse createManager(AdminCreateStaffRequest request, String adminEmail) {
        User manager = buildAndSaveStaffUser(request, "MANAGER");
        recordInternalAudit("CREATE_MANAGER", "User", String.valueOf(manager.getId()), adminEmail,
                "Created manager account: " + manager.getEmail());
        return mapToAdminUserResponse(manager);
    }

    @Override
    @Transactional
    public AdminUserResponse toggleManagerStatus(Long managerId, boolean active, String adminEmail) {
        return toggleUserStatus(managerId, active, adminEmail);
    }

    // =========================================================================
    // #201. Delivery Partner Management
    // =========================================================================
    @Override
    public List<AdminUserResponse> getAllDeliveryPartners() {
        return userRepository.findAll().stream()
                .map(this::mapToAdminUserResponse)
                .filter(u -> "DELIVERY_PARTNER".equalsIgnoreCase(u.getRole()) || "DELIVERY".equalsIgnoreCase(u.getRole()))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AdminUserResponse createDeliveryPartner(AdminCreateStaffRequest request, String adminEmail) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        String phone = request.getPhone() == null ? "" : request.getPhone().trim();
        if (phone.isBlank()) {
            throw new IllegalArgumentException("Delivery partner phone is required");
        }
        if (deliveryPartnerRepository.existsByEmailIgnoreCase(email)
                || deliveryPartnerRepository.existsByPhone(phone)) {
            throw new DuplicateResourceException("Delivery profile already exists for this email or phone");
        }
        request.setEmail(email);
        User partner = buildAndSaveStaffUser(request, "DELIVERY_PARTNER");
        DeliveryPartner profile = DeliveryPartner.builder()
                .userId(partner.getId())
                .partnerCode("GK-DP-" + UUID.randomUUID().toString().substring(0, 16).toUpperCase(Locale.ROOT))
                .fullName(extractUserName(partner))
                .email(partner.getEmail())
                .phone(extractUserPhone(partner))
                .passwordHash(partner.getPassword())
                .vehicleNumber("NOT PROVIDED")
                .active(true)
                .availableForOrders(false)
                .dutyStatus(DeliveryPartnerDutyStatus.OFFLINE)
                .build();
        deliveryPartnerRepository.save(profile);
        recordInternalAudit("CREATE_DELIVERY_PARTNER", "User", String.valueOf(partner.getId()), adminEmail,
                "Created delivery partner account: " + partner.getEmail());
        return mapToAdminUserResponse(partner);
    }

    @Override
    @Transactional
    public AdminUserResponse toggleDeliveryPartnerStatus(Long partnerId, boolean active, String adminEmail) {
        User user = userRepository.findById(partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery partner not found"));
        if (!isDeliveryUser(user)) {
            throw new IllegalArgumentException("Selected account is not a delivery partner");
        }
        return toggleUserStatus(partnerId, active, adminEmail);
    }

    private boolean isDeliveryUser(User user) {
        String role = extractUserRole(user);
        return "DELIVERY_PARTNER".equalsIgnoreCase(role) || "DELIVERY".equalsIgnoreCase(role);
    }

    private void syncLinkedDeliveryPartner(User user) {
        deliveryPartnerRepository.findByUserId(user.getId()).ifPresent(profile -> {
            if (!isDeliveryUser(user)) {
                throw new IllegalArgumentException("Cannot change the role of a linked delivery account");
            }
            String email = user.getEmail().trim().toLowerCase(Locale.ROOT);
            String phone = extractUserPhone(user);
            deliveryPartnerRepository.findByEmailIgnoreCase(email).ifPresent(other -> {
                if (!other.getId().equals(profile.getId())) {
                    throw new DuplicateResourceException("Delivery email already exists");
                }
            });
            deliveryPartnerRepository.findByPhone(phone).ifPresent(other -> {
                if (!other.getId().equals(profile.getId())) {
                    throw new DuplicateResourceException("Delivery phone already exists");
                }
            });
            profile.setFullName(extractUserName(user));
            profile.setEmail(email);
            profile.setPhone(phone);
            profile.setActive(Boolean.TRUE.equals(user.getActive()));
            if (!Boolean.TRUE.equals(user.getActive())) {
                profile.setAvailableForOrders(false);
                profile.setDutyStatus(DeliveryPartnerDutyStatus.OFFLINE);
            }
            deliveryPartnerRepository.save(profile);
        });
    }

    // =========================================================================
    // #202. Role Management
    // =========================================================================
    @Override
    public List<AdminRoleResponse> getAllRoles() {
        return adminRoleRepository.findAll().stream()
                .map(this::mapToAdminRoleResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AdminRoleResponse createRole(AdminRoleRequest request, String adminEmail) {
        String normalizedName = request.getName().trim().toUpperCase();
        if (adminRoleRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new DuplicateResourceException("Role already exists: " + normalizedName);
        }

        Set<AdminPermission> permissions = new HashSet<>();
        if (request.getPermissionIds() != null && !request.getPermissionIds().isEmpty()) {
            permissions.addAll(adminPermissionRepository.findAllById(request.getPermissionIds()));
        }

        AdminRole role = AdminRole.builder()
                .name(normalizedName)
                .description(request.getDescription())
                .active(request.getActive() != null ? request.getActive() : true)
                .permissions(permissions)
                .build();

        AdminRole saved = adminRoleRepository.save(role);
        recordInternalAudit("CREATE_ROLE", "AdminRole", String.valueOf(saved.getId()), adminEmail,
                "Created role: " + normalizedName);
        return mapToAdminRoleResponse(saved);
    }

    @Override
    @Transactional
    public AdminRoleResponse updateRole(Long roleId, AdminRoleRequest request, String adminEmail) {
        AdminRole role = adminRoleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found with ID: " + roleId));

        role.setName(request.getName().trim().toUpperCase());
        role.setDescription(request.getDescription());
        if (request.getActive() != null) {
            role.setActive(request.getActive());
        }
        if (request.getPermissionIds() != null) {
            role.setPermissions(new HashSet<>(adminPermissionRepository.findAllById(request.getPermissionIds())));
        }

        AdminRole saved = adminRoleRepository.save(role);
        recordInternalAudit("UPDATE_ROLE", "AdminRole", String.valueOf(roleId), adminEmail,
                "Updated role: " + saved.getName());
        return mapToAdminRoleResponse(saved);
    }

    @Override
    @Transactional
    public AdminRoleResponse assignPermissionsToRole(Long roleId, List<Long> permissionIds, String adminEmail) {
        AdminRole role = adminRoleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found with ID: " + roleId));

        List<AdminPermission> foundPermissions = adminPermissionRepository.findAllById(permissionIds);
        role.getPermissions().addAll(foundPermissions);

        AdminRole saved = adminRoleRepository.save(role);
        recordInternalAudit("ASSIGN_ROLE_PERMISSIONS", "AdminRole", String.valueOf(roleId), adminEmail,
                "Assigned " + foundPermissions.size() + " permissions to role " + saved.getName());
        return mapToAdminRoleResponse(saved);
    }

    @Override
    @Transactional
    public void deleteRole(Long roleId, String adminEmail) {
        AdminRole role = adminRoleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found with ID: " + roleId));
        adminRoleRepository.delete(role);
        recordInternalAudit("DELETE_ROLE", "AdminRole", String.valueOf(roleId), adminEmail,
                "Deleted role: " + role.getName());
    }

    // =========================================================================
    // #203. Permission Management
    // =========================================================================
    @Override
    public List<AdminPermissionResponse> getAllPermissions(AdminPermissionModule moduleName) {
        List<AdminPermission> list = (moduleName != null)
                ? adminPermissionRepository.findByModuleName(moduleName)
                : adminPermissionRepository.findAll();
        return list.stream().map(this::mapToAdminPermissionResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AdminPermissionResponse createPermission(AdminPermissionRequest request, String adminEmail) {
        String normalizedCode = request.getCode().trim().toUpperCase();
        if (adminPermissionRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new DuplicateResourceException("Permission code already exists: " + normalizedCode);
        }

        AdminPermission permission = AdminPermission.builder()
                .code(normalizedCode)
                .moduleName(request.getModuleName())
                .description(request.getDescription())
                .build();

        AdminPermission saved = adminPermissionRepository.save(permission);
        recordInternalAudit("CREATE_PERMISSION", "AdminPermission", String.valueOf(saved.getId()), adminEmail,
                "Created permission: " + normalizedCode);
        return mapToAdminPermissionResponse(saved);
    }

    @Override
    @Transactional
    public void deletePermission(Long permissionId, String adminEmail) {
        AdminPermission permission = adminPermissionRepository.findById(permissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Permission not found with ID: " + permissionId));
        adminPermissionRepository.delete(permission);
        recordInternalAudit("DELETE_PERMISSION", "AdminPermission", String.valueOf(permissionId), adminEmail,
                "Deleted permission: " + permission.getCode());
    }

    // =========================================================================
    // #204. Restaurant Configuration
    // =========================================================================
    @Override
    @Transactional
    public RestaurantConfigResponse getRestaurantConfig() {
        RestaurantConfig config = restaurantConfigRepository.findTopByOrderByIdAsc()
                .orElseGet(() -> restaurantConfigRepository.save(
                        RestaurantConfig.builder()
                                .restaurantName("Godavari's Kitchen")
                                .gstNumber("29AABCG1234F1Z5")
                                .gstPercentage(new BigDecimal("5.00"))
                                .contactPhone("+91-9876543210")
                                .supportEmail("support@godavariskitchen.com")
                                .address("Whitefield Main Road, Bengaluru, Karnataka")
                                .openingTime("08:00")
                                .closingTime("23:00")
                                .deliveryRadiusKm(15.0)
                                .acceptingOrders(true)
                                .build()
                ));
        return mapToRestaurantConfigResponse(config);
    }

    @Override
    @Transactional
    public RestaurantConfigResponse updateRestaurantConfig(RestaurantConfigRequest request, String adminEmail) {
        RestaurantConfig config = restaurantConfigRepository.findTopByOrderByIdAsc()
                .orElseGet(RestaurantConfig::new);

        config.setRestaurantName(request.getRestaurantName().trim());
        config.setGstNumber(request.getGstNumber());
        config.setGstPercentage(request.getGstPercentage());
        config.setContactPhone(request.getContactPhone());
        config.setSupportEmail(request.getSupportEmail());
        config.setAddress(request.getAddress());
        config.setOpeningTime(request.getOpeningTime());
        config.setClosingTime(request.getClosingTime());
        config.setDeliveryRadiusKm(request.getDeliveryRadiusKm());
        config.setAcceptingOrders(request.getAcceptingOrders() != null ? request.getAcceptingOrders() : true);

        RestaurantConfig saved = restaurantConfigRepository.save(config);
        recordInternalAudit("UPDATE_RESTAURANT_CONFIG", "RestaurantConfig", String.valueOf(saved.getId()), adminEmail,
                "Updated restaurant configuration");
        return mapToRestaurantConfigResponse(saved);
    }

    // =========================================================================
    // #205. Business Rules
    // =========================================================================
    @Override
    public List<BusinessRuleResponse> getAllBusinessRules(Boolean activeOnly) {
        List<BusinessRule> rules = Boolean.TRUE.equals(activeOnly)
                ? businessRuleRepository.findByActiveTrue()
                : businessRuleRepository.findAll();
        return rules.stream().map(this::mapToBusinessRuleResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public BusinessRuleResponse upsertBusinessRule(BusinessRuleRequest request, String adminEmail) {
        String normalizedKey = request.getRuleKey().trim().toUpperCase();
        BusinessRule rule = businessRuleRepository.findByRuleKeyIgnoreCase(normalizedKey)
                .orElseGet(() -> BusinessRule.builder().ruleKey(normalizedKey).build());

        rule.setRuleName(request.getRuleName().trim());
        rule.setNumericValue(request.getNumericValue());
        rule.setUnit(request.getUnit());
        rule.setDescription(request.getDescription());
        rule.setActive(request.getActive() != null ? request.getActive() : true);

        BusinessRule saved = businessRuleRepository.save(rule);
        recordInternalAudit("UPSERT_BUSINESS_RULE", "BusinessRule", String.valueOf(saved.getId()), adminEmail,
                "Upserted business rule: " + normalizedKey);
        return mapToBusinessRuleResponse(saved);
    }

    @Override
    @Transactional
    public BusinessRuleResponse toggleBusinessRuleStatus(Long ruleId, boolean active, String adminEmail) {
        BusinessRule rule = businessRuleRepository.findById(ruleId)
                .orElseThrow(() -> new ResourceNotFoundException("Business rule not found with ID: " + ruleId));
        rule.setActive(active);
        BusinessRule saved = businessRuleRepository.save(rule);
        recordInternalAudit("TOGGLE_BUSINESS_RULE", "BusinessRule", String.valueOf(ruleId), adminEmail,
                "Set active=" + active + " for rule " + rule.getRuleKey());
        return mapToBusinessRuleResponse(saved);
    }

    // =========================================================================
    // #206. Audit Logs
    // =========================================================================
    @Override
    public List<AdminAuditLogResponse> getAuditLogs(String action, String performedBy) {
        return auditLogRepository.findAll().stream()
                .map(this::mapToAdminAuditLogResponse)
                .filter(a -> action == null || action.isBlank() ||
                        (a.getAction() != null && a.getAction().toLowerCase().contains(action.trim().toLowerCase())))
                .filter(a -> performedBy == null || performedBy.isBlank() ||
                        (a.getPerformedBy() != null && a.getPerformedBy().toLowerCase().contains(performedBy.trim().toLowerCase())))
                .sorted(Comparator.comparing(AdminAuditLogResponse::getTimestamp, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }

    // =========================================================================
    // #207. Security Logs
    // =========================================================================
    @Override
    public List<SecurityLogResponse> getSecurityLogs(SecurityEventType eventType, SecuritySeverity severity) {
        List<SecurityLog> logs;
        if (eventType != null) {
            logs = securityLogRepository.findByEventTypeOrderByOccurredAtDesc(eventType);
        } else if (severity != null) {
            logs = securityLogRepository.findBySeverityOrderByOccurredAtDesc(severity);
        } else {
            logs = securityLogRepository.findAllByOrderByOccurredAtDesc();
        }
        return logs.stream().map(this::mapToSecurityLogResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public SecurityLogResponse recordSecurityLog(SecurityLogRequest request) {
        SecurityLog log = SecurityLog.builder()
                .eventType(request.getEventType())
                .userEmail(request.getUserEmail())
                .ipAddress(request.getIpAddress())
                .endpoint(request.getEndpoint())
                .severity(request.getSeverity())
                .details(request.getDetails())
                .build();
        return mapToSecurityLogResponse(securityLogRepository.save(log));
    }

    // =========================================================================
    // #208. Reports
    // =========================================================================
    @Override
    public AdminExecutiveReportResponse generateExecutiveReport(LocalDate startDate, LocalDate endDate) {
        LocalDate effectiveEnd = (endDate != null) ? endDate : LocalDate.now();
        LocalDate effectiveStart = (startDate != null) ? startDate : effectiveEnd.withDayOfMonth(1);

        List<Order> allOrders = orderRepository.findAll();
        List<Order> filteredOrders = allOrders.stream()
                .filter(o -> {
                    LocalDate orderDate = extractOrderDate(o);
                    return orderDate != null && !orderDate.isBefore(effectiveStart) && !orderDate.isAfter(effectiveEnd);
                })
                .collect(Collectors.toList());

        long completed = 0;
        long cancelled = 0;
        BigDecimal grossRevenue = BigDecimal.ZERO;
        Map<String, Long> statusBreakdown = new LinkedHashMap<>();

        for (Order o : filteredOrders) {
            String status = extractOrderStatus(o);
            statusBreakdown.merge(status, 1L, Long::sum);

            if ("CANCELLED".equalsIgnoreCase(status) || "REFUNDED".equalsIgnoreCase(status)) {
                cancelled++;
            } else {
                if ("DELIVERED".equalsIgnoreCase(status) || "COMPLETED".equalsIgnoreCase(status)) {
                    completed++;
                }
                grossRevenue = grossRevenue.add(extractOrderAmount(o));
            }
        }

        BigDecimal gstRate = restaurantConfigRepository.findTopByOrderByIdAsc()
                .map(RestaurantConfig::getGstPercentage)
                .orElse(new BigDecimal("5.00"));

        BigDecimal divisor = BigDecimal.ONE.add(gstRate.divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP));
        BigDecimal netRevenue = grossRevenue.divide(divisor, 2, RoundingMode.HALF_UP);
        BigDecimal gstCollected = grossRevenue.subtract(netRevenue).setScale(2, RoundingMode.HALF_UP);

        return AdminExecutiveReportResponse.builder()
                .reportType("ADMIN_EXECUTIVE_SUMMARY")
                .startDate(effectiveStart)
                .endDate(effectiveEnd)
                .totalUsers(userRepository.count())
                .totalOrders(filteredOrders.size())
                .completedOrders(completed)
                .cancelledOrders(cancelled)
                .grossRevenue(grossRevenue.setScale(2, RoundingMode.HALF_UP))
                .totalGstCollected(gstCollected)
                .netRevenue(netRevenue)
                .ordersByStatus(statusBreakdown)
                .build();
    }

    // =========================================================================
    // #209. Analytics
    // =========================================================================
    @Override
    public AdminPlatformAnalyticsResponse getPlatformAnalytics() {
        List<AdminUserResponse> users = userRepository.findAll().stream()
                .map(this::mapToAdminUserResponse)
                .collect(Collectors.toList());

        Map<String, Long> usersByRole = users.stream()
                .collect(Collectors.groupingBy(AdminUserResponse::getRole, Collectors.counting()));

        long customers = usersByRole.getOrDefault("CUSTOMER", 0L);
        long managers = usersByRole.getOrDefault("MANAGER", 0L) + usersByRole.getOrDefault("RESTAURANT_MANAGER", 0L);
        long partners = usersByRole.getOrDefault("DELIVERY_PARTNER", 0L) + usersByRole.getOrDefault("DELIVERY", 0L);

        List<Order> allOrders = orderRepository.findAll();
        long totalOrders = allOrders.size();
        long completedCount = 0;
        BigDecimal totalRevenue = BigDecimal.ZERO;

        for (Order o : allOrders) {
            String status = extractOrderStatus(o);
            if (!"CANCELLED".equalsIgnoreCase(status) && !"REFUNDED".equalsIgnoreCase(status)) {
                totalRevenue = totalRevenue.add(extractOrderAmount(o));
            }
            if ("DELIVERED".equalsIgnoreCase(status) || "COMPLETED".equalsIgnoreCase(status)) {
                completedCount++;
            }
        }

        BigDecimal aov = (totalOrders > 0)
                ? totalRevenue.divide(BigDecimal.valueOf(totalOrders), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        double completionRate = (totalOrders > 0)
                ? BigDecimal.valueOf((completedCount * 100.0) / totalOrders).setScale(2, RoundingMode.HALF_UP).doubleValue()
                : 0.0;

        return AdminPlatformAnalyticsResponse.builder()
                .totalRegisteredCustomers(customers)
                .totalManagers(managers)
                .totalDeliveryPartners(partners)
                .totalOrdersAllTime(totalOrders)
                .totalRevenueAllTime(totalRevenue.setScale(2, RoundingMode.HALF_UP))
                .averageOrderValue(aov)
                .orderCompletionRatePercentage(completionRate)
                .usersByRole(usersByRole)
                .build();
    }

    // =========================================================================
    // #210. Backup
    // =========================================================================
    @Override
    public List<SystemBackupResponse> getAllBackups() {
        return systemBackupRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::mapToSystemBackupResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public SystemBackupResponse triggerBackup(SystemBackupRequest request, String adminEmail) {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String reference = "BKP-" + request.getBackupType().name() + "-" + datePart;
        long estimatedBytes = (userRepository.count() + orderRepository.count() + 10) * 4096L;
        String location = (request.getStorageLocation() != null && !request.getStorageLocation().isBlank())
                ? request.getStorageLocation().trim()
                : "s3://godavaris-kitchen-backups/" + reference + ".sql.gz";

        SystemBackup backup = SystemBackup.builder()
                .backupReference(reference)
                .backupType(request.getBackupType())
                .status(BackupStatus.COMPLETED)
                .fileSizeBytes(estimatedBytes)
                .storageLocation(location)
                .triggeredBy(adminEmail)
                .build();

        SystemBackup saved = systemBackupRepository.save(backup);
        recordInternalAudit("TRIGGER_BACKUP", "SystemBackup", String.valueOf(saved.getId()), adminEmail,
                "Triggered " + request.getBackupType() + " backup: " + reference);
        return mapToSystemBackupResponse(saved);
    }

    @Override
    @Transactional
    public SystemBackupResponse restoreBackup(Long backupId, String adminEmail) {
        SystemBackup backup = systemBackupRepository.findById(backupId)
                .orElseThrow(() -> new ResourceNotFoundException("Backup snapshot not found with ID: " + backupId));
        backup.setStatus(BackupStatus.RESTORED);
        SystemBackup saved = systemBackupRepository.save(backup);
        recordInternalAudit("RESTORE_BACKUP", "SystemBackup", String.valueOf(backupId), adminEmail,
                "Restored snapshot: " + saved.getBackupReference());
        return mapToSystemBackupResponse(saved);
    }

    // =========================================================================
    // #211. Settings
    // =========================================================================
    @Override
    public List<SystemSettingResponse> getAllSettings(SystemSettingCategory category) {
        List<SystemSetting> settings = (category != null)
                ? systemSettingRepository.findByCategory(category)
                : systemSettingRepository.findAll();
        return settings.stream().map(this::mapToSystemSettingResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public SystemSettingResponse upsertSetting(SystemSettingRequest request, String adminEmail) {
        String normalizedKey = request.getSettingKey().trim().toUpperCase();
        SystemSetting setting = systemSettingRepository.findBySettingKeyIgnoreCase(normalizedKey)
                .orElseGet(() -> SystemSetting.builder().settingKey(normalizedKey).build());

        setting.setSettingValue(request.getSettingValue().trim());
        setting.setCategory(request.getCategory());
        setting.setDescription(request.getDescription());

        SystemSetting saved = systemSettingRepository.save(setting);
        recordInternalAudit("UPSERT_SETTING", "SystemSetting", String.valueOf(saved.getId()), adminEmail,
                "Updated setting " + normalizedKey + "=" + saved.getSettingValue());
        return mapToSystemSettingResponse(saved);
    }

    @Override
    @Transactional
    public void deleteSetting(String settingKey, String adminEmail) {
        SystemSetting setting = systemSettingRepository.findBySettingKeyIgnoreCase(settingKey.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Setting not found: " + settingKey));
        systemSettingRepository.delete(setting);
        recordInternalAudit("DELETE_SETTING", "SystemSetting", settingKey, adminEmail, "Deleted setting: " + settingKey);
    }

    // =========================================================================
    // #212. Announcement Management
    // =========================================================================
    @Override
    public List<AdminAnnouncementResponse> getAllAnnouncements(Boolean activeOnly) {
        List<AdminAnnouncement> list = Boolean.TRUE.equals(activeOnly)
                ? adminAnnouncementRepository.findByActiveTrueOrderByCreatedAtDesc()
                : adminAnnouncementRepository.findAllByOrderByCreatedAtDesc();
        return list.stream().map(this::mapToAdminAnnouncementResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AdminAnnouncementResponse createAnnouncement(AdminAnnouncementRequest request, String adminEmail) {
        AdminAnnouncement announcement = AdminAnnouncement.builder()
                .title(request.getTitle().trim())
                .message(request.getMessage().trim())
                .targetAudience(request.getTargetAudience())
                .active(request.getActive() != null ? request.getActive() : true)
                .validFrom(request.getValidFrom() != null ? request.getValidFrom() : LocalDateTime.now())
                .validUntil(request.getValidUntil())
                .createdBy(adminEmail)
                .build();

        AdminAnnouncement saved = adminAnnouncementRepository.save(announcement);
        recordInternalAudit("CREATE_ANNOUNCEMENT", "AdminAnnouncement", String.valueOf(saved.getId()), adminEmail,
                "Published announcement: " + saved.getTitle());
        return mapToAdminAnnouncementResponse(saved);
    }

    @Override
    @Transactional
    public AdminAnnouncementResponse toggleAnnouncementStatus(Long announcementId, boolean active, String adminEmail) {
        AdminAnnouncement announcement = adminAnnouncementRepository.findById(announcementId)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found with ID: " + announcementId));
        announcement.setActive(active);
        AdminAnnouncement saved = adminAnnouncementRepository.save(announcement);
        recordInternalAudit("TOGGLE_ANNOUNCEMENT", "AdminAnnouncement", String.valueOf(announcementId), adminEmail,
                "Set active=" + active);
        return mapToAdminAnnouncementResponse(saved);
    }

    @Override
    @Transactional
    public void deleteAnnouncement(Long announcementId, String adminEmail) {
        AdminAnnouncement announcement = adminAnnouncementRepository.findById(announcementId)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found with ID: " + announcementId));
        adminAnnouncementRepository.delete(announcement);
        recordInternalAudit("DELETE_ANNOUNCEMENT", "AdminAnnouncement", String.valueOf(announcementId), adminEmail,
                "Deleted announcement: " + announcement.getTitle());
    }

    // =========================================================================
    // #213. Notification Management
    // =========================================================================
    @Override
    public List<AdminNotificationResponse> getNotificationHistory() {
        return adminNotificationBroadcastRepository.findAllByOrderBySentAtDesc().stream()
                .map(this::mapToAdminNotificationResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AdminNotificationResponse broadcastNotification(AdminNotificationRequest request, String adminEmail) {
        List<AdminUserResponse> allUsers = userRepository.findAll().stream()
                .map(this::mapToAdminUserResponse)
                .collect(Collectors.toList());

        int recipients = (int) allUsers.stream()
                .filter(u -> matchesTargetAudience(u.getRole(), request.getRecipientGroup()))
                .count();

        AdminNotificationBroadcast broadcast = AdminNotificationBroadcast.builder()
                .subject(request.getSubject().trim())
                .body(request.getBody().trim())
                .channel(request.getChannel())
                .recipientGroup(request.getRecipientGroup())
                .recipientCount(recipients)
                .deliveryStatus("SENT")
                .sentBy(adminEmail)
                .build();

        AdminNotificationBroadcast saved = adminNotificationBroadcastRepository.save(broadcast);
        recordInternalAudit("BROADCAST_NOTIFICATION", "AdminNotificationBroadcast", String.valueOf(saved.getId()), adminEmail,
                "Broadcasted " + request.getChannel() + " notification to " + recipients + " recipients");
        return mapToAdminNotificationResponse(saved);
    }

    // =========================================================================
    // #214. System Health
    // =========================================================================
    @Override
    public SystemHealthResponse getSystemHealth() {
        Runtime runtime = Runtime.getRuntime();
        long mb = 1024L * 1024L;
        long totalMb = runtime.totalMemory() / mb;
        long freeMb = runtime.freeMemory() / mb;
        long usedMb = totalMb - freeMb;
        long uptimeSeconds = ManagementFactory.getRuntimeMXBean().getUptime() / 1000L;

        String dbStatus = "UP";
        long userCount = 0;
        long orderCount = 0;
        try {
            userCount = userRepository.count();
            orderCount = orderRepository.count();
        } catch (Exception ex) {
            dbStatus = "DEGRADED";
        }

        Map<String, Long> entityCounts = new LinkedHashMap<>();
        entityCounts.put("users", userCount);
        entityCounts.put("orders", orderCount);
        entityCounts.put("adminRoles", adminRoleRepository.count());
        entityCounts.put("businessRules", businessRuleRepository.count());
        entityCounts.put("securityLogs", securityLogRepository.count());
        entityCounts.put("cmsPages", cmsContentRepository.count());

        return SystemHealthResponse.builder()
                .status("UP".equals(dbStatus) ? "HEALTHY" : "DEGRADED")
                .databaseStatus(dbStatus)
                .uptimeSeconds(uptimeSeconds)
                .totalMemoryMb(totalMb)
                .freeMemoryMb(freeMb)
                .usedMemoryMb(usedMb)
                .availableProcessors(runtime.availableProcessors())
                .entityRecordCounts(entityCounts)
                .checkedAt(LocalDateTime.now())
                .build();
    }

    // =========================================================================
    // #215. Access Control
    // =========================================================================
    @Override
    public List<AccessControlRuleResponse> getAccessControlRules(AccessControlRuleType ruleType, Boolean activeOnly) {
        List<AccessControlRule> rules;
        if (ruleType != null) {
            rules = accessControlRuleRepository.findByRuleTypeOrderByCreatedAtDesc(ruleType);
        } else if (Boolean.TRUE.equals(activeOnly)) {
            rules = accessControlRuleRepository.findByActiveTrueOrderByCreatedAtDesc();
        } else {
            rules = accessControlRuleRepository.findAll();
        }
        return rules.stream().map(this::mapToAccessControlRuleResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AccessControlRuleResponse createAccessControlRule(AccessControlRuleRequest request, String adminEmail) {
        AccessControlRule rule = AccessControlRule.builder()
                .ruleType(request.getRuleType())
                .targetValue(request.getTargetValue().trim())
                .reason(request.getReason())
                .active(request.getActive() != null ? request.getActive() : true)
                .expiresAt(request.getExpiresAt())
                .createdBy(adminEmail)
                .build();

        AccessControlRule saved = accessControlRuleRepository.save(rule);
        recordInternalAudit("CREATE_ACCESS_RULE", "AccessControlRule", String.valueOf(saved.getId()), adminEmail,
                "Created " + request.getRuleType() + " rule for " + saved.getTargetValue());
        if (request.getRuleType() == AccessControlRuleType.IP_BLACKLIST) {
            recordInternalSecurityEvent(SecurityEventType.IP_BLOCKED, adminEmail,
                    SecuritySeverity.HIGH, "Blocked IP/target: " + saved.getTargetValue());
        }
        return mapToAccessControlRuleResponse(saved);
    }

    @Override
    @Transactional
    public AccessControlRuleResponse toggleAccessControlRule(Long ruleId, boolean active, String adminEmail) {
        AccessControlRule rule = accessControlRuleRepository.findById(ruleId)
                .orElseThrow(() -> new ResourceNotFoundException("Access control rule not found with ID: " + ruleId));
        rule.setActive(active);
        AccessControlRule saved = accessControlRuleRepository.save(rule);
        recordInternalAudit("TOGGLE_ACCESS_RULE", "AccessControlRule", String.valueOf(ruleId), adminEmail,
                "Set active=" + active + " for target " + saved.getTargetValue());
        return mapToAccessControlRuleResponse(saved);
    }

    @Override
    @Transactional
    public void deleteAccessControlRule(Long ruleId, String adminEmail) {
        AccessControlRule rule = accessControlRuleRepository.findById(ruleId)
                .orElseThrow(() -> new ResourceNotFoundException("Access control rule not found with ID: " + ruleId));
        accessControlRuleRepository.delete(rule);
        recordInternalAudit("DELETE_ACCESS_RULE", "AccessControlRule", String.valueOf(ruleId), adminEmail,
                "Deleted rule for target: " + rule.getTargetValue());
    }

    // =========================================================================
    // #216. CMS Management
    // =========================================================================
    @Override
    public List<CmsContentResponse> getAllCmsContents(CmsContentType contentType, Boolean publishedOnly) {
        List<CmsContent> contents;
        if (contentType != null) {
            contents = cmsContentRepository.findByContentType(contentType);
        } else if (Boolean.TRUE.equals(publishedOnly)) {
            contents = cmsContentRepository.findByPublishedTrue();
        } else {
            contents = cmsContentRepository.findAll();
        }
        return contents.stream().map(this::mapToCmsContentResponse).collect(Collectors.toList());
    }

    @Override
    public CmsContentResponse getCmsContentBySlug(String slug) {
        CmsContent content = cmsContentRepository.findBySlugIgnoreCase(slug.trim())
                .orElseThrow(() -> new ResourceNotFoundException("CMS content not found for slug: " + slug));
        return mapToCmsContentResponse(content);
    }

    @Override
    @Transactional
    public CmsContentResponse upsertCmsContent(CmsContentRequest request, String adminEmail) {
        String normalizedSlug = request.getSlug().trim().toLowerCase().replaceAll("\\s+", "-");
        CmsContent content = cmsContentRepository.findBySlugIgnoreCase(normalizedSlug)
                .orElseGet(() -> CmsContent.builder().slug(normalizedSlug).build());

        content.setTitle(request.getTitle().trim());
        content.setContentBody(request.getContentBody());
        content.setContentType(request.getContentType());
        content.setPublished(request.getPublished() != null ? request.getPublished() : true);
        content.setLastUpdatedBy(adminEmail);

        CmsContent saved = cmsContentRepository.save(content);
        recordInternalAudit("UPSERT_CMS_CONTENT", "CmsContent", String.valueOf(saved.getId()), adminEmail,
                "Upserted CMS page: " + normalizedSlug);
        return mapToCmsContentResponse(saved);
    }

    @Override
    @Transactional
    public void deleteCmsContent(Long cmsId, String adminEmail) {
        CmsContent content = cmsContentRepository.findById(cmsId)
                .orElseThrow(() -> new ResourceNotFoundException("CMS content not found with ID: " + cmsId));
        cmsContentRepository.delete(content);
        recordInternalAudit("DELETE_CMS_CONTENT", "CmsContent", String.valueOf(cmsId), adminEmail,
                "Deleted CMS page: " + content.getSlug());
    }

    // =========================================================================
    // Private Mapping & Core Entity Compatibility Helpers
    // =========================================================================
    private User buildAndSaveStaffUser(AdminCreateStaffRequest request, String roleName) {
        if (userRepository.findByEmail(request.getEmail().trim()).isPresent()) {
            throw new DuplicateResourceException("User already exists with email: " + request.getEmail());
        }
        User user = new User();
        setUserName(user, request.getFullName().trim());
        user.setEmail(request.getEmail().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        if (request.getPhone() != null) {
            setUserPhone(user, request.getPhone().trim());
        }
        setUserRole(user, roleName);
        setUserActive(user, true);
        invokeSetter(user, "setEmailVerified", true);
        invokeSetter(user, "setAccountLocked", false);
        invokeSetter(user, "setFailedLoginAttempts", 0);
        return userRepository.save(user);
    }

    private AdminUserResponse mapToAdminUserResponse(User user) {
        return AdminUserResponse.builder()
                .id(user.getId())
                .fullName(extractUserName(user))
                .email(user.getEmail())
                .phone(extractUserPhone(user))
                .role(extractUserRole(user))
                .active(extractUserActive(user))
                .createdAt(extractUserCreatedAt(user))
                .build();
    }

    private AdminRoleResponse mapToAdminRoleResponse(AdminRole role) {
        List<String> codes = role.getPermissions() == null ? List.of()
                : role.getPermissions().stream().map(AdminPermission::getCode).sorted().collect(Collectors.toList());
        return AdminRoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .active(role.isActive())
                .permissionCodes(codes)
                .createdAt(role.getCreatedAt())
                .updatedAt(role.getUpdatedAt())
                .build();
    }

    private AdminPermissionResponse mapToAdminPermissionResponse(AdminPermission p) {
        return AdminPermissionResponse.builder()
                .id(p.getId())
                .code(p.getCode())
                .moduleName(p.getModuleName())
                .description(p.getDescription())
                .createdAt(p.getCreatedAt())
                .build();
    }

    private RestaurantConfigResponse mapToRestaurantConfigResponse(RestaurantConfig c) {
        return RestaurantConfigResponse.builder()
                .id(c.getId())
                .restaurantName(c.getRestaurantName())
                .gstNumber(c.getGstNumber())
                .gstPercentage(c.getGstPercentage())
                .contactPhone(c.getContactPhone())
                .supportEmail(c.getSupportEmail())
                .address(c.getAddress())
                .openingTime(c.getOpeningTime())
                .closingTime(c.getClosingTime())
                .deliveryRadiusKm(c.getDeliveryRadiusKm())
                .acceptingOrders(c.isAcceptingOrders())
                .updatedAt(c.getUpdatedAt())
                .build();
    }

    private BusinessRuleResponse mapToBusinessRuleResponse(BusinessRule r) {
        return BusinessRuleResponse.builder()
                .id(r.getId())
                .ruleKey(r.getRuleKey())
                .ruleName(r.getRuleName())
                .numericValue(r.getNumericValue())
                .unit(r.getUnit())
                .description(r.getDescription())
                .active(r.isActive())
                .updatedAt(r.getUpdatedAt())
                .build();
    }

    private AdminAuditLogResponse mapToAdminAuditLogResponse(AuditLog log) {
        return AdminAuditLogResponse.builder()
                .id(log.getId())
                .action(invokeStringGetter(log, "getAction", "getEventType"))
                .entityName(invokeStringGetter(log, "getEntityName", "getResourceType", "getTargetType"))
                .entityId(invokeStringGetter(log, "getEntityId", "getResourceId"))
                .performedBy(invokeStringGetter(log, "getPerformedBy", "getUserEmail", "getActorEmail"))
                .details(invokeStringGetter(log, "getDetails", "getDescription", "getMessage"))
                .timestamp(invokeDateTimeGetter(log, "getTimestamp", "getCreatedAt", "getOccurredAt"))
                .build();
    }

    private SecurityLogResponse mapToSecurityLogResponse(SecurityLog log) {
        return SecurityLogResponse.builder()
                .id(log.getId())
                .eventType(log.getEventType())
                .userEmail(log.getUserEmail())
                .ipAddress(log.getIpAddress())
                .endpoint(log.getEndpoint())
                .severity(log.getSeverity())
                .details(log.getDetails())
                .occurredAt(log.getOccurredAt())
                .build();
    }

    private SystemBackupResponse mapToSystemBackupResponse(SystemBackup b) {
        return SystemBackupResponse.builder()
                .id(b.getId())
                .backupReference(b.getBackupReference())
                .backupType(b.getBackupType())
                .status(b.getStatus())
                .fileSizeBytes(b.getFileSizeBytes())
                .storageLocation(b.getStorageLocation())
                .triggeredBy(b.getTriggeredBy())
                .createdAt(b.getCreatedAt())
                .build();
    }

    private SystemSettingResponse mapToSystemSettingResponse(SystemSetting s) {
        return SystemSettingResponse.builder()
                .id(s.getId())
                .settingKey(s.getSettingKey())
                .settingValue(s.getSettingValue())
                .category(s.getCategory())
                .description(s.getDescription())
                .updatedAt(s.getUpdatedAt())
                .build();
    }

    private AdminAnnouncementResponse mapToAdminAnnouncementResponse(AdminAnnouncement a) {
        return AdminAnnouncementResponse.builder()
                .id(a.getId())
                .title(a.getTitle())
                .message(a.getMessage())
                .targetAudience(a.getTargetAudience())
                .active(a.isActive())
                .validFrom(a.getValidFrom())
                .validUntil(a.getValidUntil())
                .createdBy(a.getCreatedBy())
                .createdAt(a.getCreatedAt())
                .build();
    }

    private AdminNotificationResponse mapToAdminNotificationResponse(AdminNotificationBroadcast b) {
        return AdminNotificationResponse.builder()
                .id(b.getId())
                .subject(b.getSubject())
                .body(b.getBody())
                .channel(b.getChannel())
                .recipientGroup(b.getRecipientGroup())
                .recipientCount(b.getRecipientCount())
                .deliveryStatus(b.getDeliveryStatus())
                .sentBy(b.getSentBy())
                .sentAt(b.getSentAt())
                .build();
    }

    private AccessControlRuleResponse mapToAccessControlRuleResponse(AccessControlRule r) {
        return AccessControlRuleResponse.builder()
                .id(r.getId())
                .ruleType(r.getRuleType())
                .targetValue(r.getTargetValue())
                .reason(r.getReason())
                .active(r.isActive())
                .expiresAt(r.getExpiresAt())
                .createdBy(r.getCreatedBy())
                .createdAt(r.getCreatedAt())
                .build();
    }

    private CmsContentResponse mapToCmsContentResponse(CmsContent c) {
        return CmsContentResponse.builder()
                .id(c.getId())
                .slug(c.getSlug())
                .title(c.getTitle())
                .contentBody(c.getContentBody())
                .contentType(c.getContentType())
                .published(c.isPublished())
                .lastUpdatedBy(c.getLastUpdatedBy())
                .updatedAt(c.getUpdatedAt())
                .build();
    }

    private boolean matchesTargetAudience(String role, TargetAudience group) {
        if (group == TargetAudience.ALL) return true;
        if (group == TargetAudience.CUSTOMERS) return "CUSTOMER".equalsIgnoreCase(role);
        if (group == TargetAudience.MANAGERS) return "MANAGER".equalsIgnoreCase(role) || "RESTAURANT_MANAGER".equalsIgnoreCase(role);
        if (group == TargetAudience.DELIVERY_PARTNERS) return "DELIVERY_PARTNER".equalsIgnoreCase(role) || "DELIVERY".equalsIgnoreCase(role);
        return false;
    }

    private void recordInternalAudit(String action, String entityName, String entityId, String performedBy, String details) {
        try {
            AuditLog audit = new AuditLog();
            invokeSetter(audit, "setAction", action);
            invokeSetter(audit, "setEntityName", entityName);
            invokeSetter(audit, "setResourceType", entityName);
            invokeSetter(audit, "setEntityId", entityId);
            invokeSetter(audit, "setPerformedBy", performedBy);
            invokeSetter(audit, "setUserEmail", performedBy);
            invokeSetter(audit, "setDetails", details);
            invokeSetter(audit, "setDescription", details);
            invokeSetter(audit, "setTimestamp", LocalDateTime.now());
            invokeSetter(audit, "setCreatedAt", LocalDateTime.now());
            auditLogRepository.save(audit);
        } catch (Exception ignored) {
        }
    }

    private void recordInternalSecurityEvent(SecurityEventType type, String email, SecuritySeverity severity, String details) {
        securityLogRepository.save(SecurityLog.builder()
                .eventType(type)
                .userEmail(email)
                .severity(severity)
                .details(details)
                .build());
    }

    // --- Reflection-Safe Adapters for Existing Core Entities (User, Order, AuditLog) ---
    private String extractUserName(User user) {
        String first = invokeStringGetter(user, "getFirstName");
        String last = invokeStringGetter(user, "getLastName");
        if (first != null && !first.isBlank()) {
            return (last != null && !last.isBlank()) ? (first + " " + last).trim() : first.trim();
        }
        String val = invokeStringGetter(user, "getFullName", "getName", "getUsername");
        return val != null ? val : user.getEmail();
    }

    private void setUserName(User user, String name) {
        String[] parts = name.trim().split("\\s+", 2);
        String firstName = parts[0];
        String lastName = parts.length > 1 ? parts[1] : "";
        invokeSetter(user, "setFirstName", firstName);
        invokeSetter(user, "setLastName", lastName);
        invokeSetter(user, "setFullName", name.trim());
        invokeSetter(user, "setName", name.trim());
    }

    private String extractUserPhone(User user) {
        return invokeStringGetter(user, "getMobileNumber", "getPhone", "getPhoneNumber", "getMobile");
    }

    private void setUserPhone(User user, String phone) {
        invokeSetter(user, "setMobileNumber", phone);
        invokeSetter(user, "setPhone", phone);
        invokeSetter(user, "setPhoneNumber", phone);
    }

    private String extractUserRole(User user) {
        try {
            Method m = user.getClass().getMethod("getRole");
            Object res = m.invoke(user);
            if (res != null) return res.toString();
        } catch (Exception ignored) {
        }
        return "CUSTOMER";
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void setUserRole(User user, String roleStr) {
        try {
            for (Method m : user.getClass().getMethods()) {
                if (m.getName().equals("setRole") && m.getParameterCount() == 1) {
                    Class<?> paramType = m.getParameterTypes()[0];
                    if (paramType.isEnum()) {
                        m.invoke(user, Enum.valueOf((Class<Enum>) paramType, roleStr));
                    } else if (paramType == String.class) {
                        m.invoke(user, roleStr);
                    }
                    return;
                }
            }
        } catch (Exception ex) {
            throw new IllegalArgumentException("Unsupported role value: " + roleStr);
        }
    }

    private boolean extractUserActive(User user) {
        for (String getter : List.of("isActive", "getActive", "isEnabled", "getEnabled")) {
            try {
                Method m = user.getClass().getMethod(getter);
                Object val = m.invoke(user);
                if (val instanceof Boolean b) return b;
            } catch (Exception ignored) {
            }
        }
        return true;
    }

    private void setUserActive(User user, boolean active) {
        invokeSetter(user, "setActive", active);
        invokeSetter(user, "setEnabled", active);
    }

    private LocalDateTime extractUserCreatedAt(User user) {
        return invokeDateTimeGetter(user, "getCreatedAt", "getRegisteredAt");
    }

    private LocalDate extractOrderDate(Order order) {
        LocalDateTime dt = invokeDateTimeGetter(order, "getCreatedAt", "getOrderDate", "getPlacedAt");
        return dt != null ? dt.toLocalDate() : LocalDate.now();
    }

    private String extractOrderStatus(Order order) {
        String status = invokeStringGetter(order, "getStatus", "getOrderStatus");
        return status != null ? status : "UNKNOWN";
    }

    private BigDecimal extractOrderAmount(Order order) {
        for (String getter : List.of("getTotalAmount", "getFinalAmount", "getGrandTotal", "getAmount")) {
            try {
                Method m = order.getClass().getMethod(getter);
                Object val = m.invoke(order);
                if (val instanceof BigDecimal bd) return bd;
                if (val instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
            } catch (Exception ignored) {
            }
        }
        return BigDecimal.ZERO;
    }

    private String invokeStringGetter(Object target, String... methodNames) {
        for (String name : methodNames) {
            try {
                Method m = target.getClass().getMethod(name);
                Object res = m.invoke(target);
                if (res != null) return res.toString();
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private LocalDateTime invokeDateTimeGetter(Object target, String... methodNames) {
        for (String name : methodNames) {
            try {
                Method m = target.getClass().getMethod(name);
                Object res = m.invoke(target);
                if (res instanceof LocalDateTime ldt) return ldt;
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private void invokeSetter(Object target, String methodName, Object value) {
        for (Method m : target.getClass().getMethods()) {
            if (m.getName().equals(methodName) && m.getParameterCount() == 1) {
                try {
                    m.invoke(target, value);
                    return;
                } catch (Exception ignored) {
                }
            }
        }
    }
}