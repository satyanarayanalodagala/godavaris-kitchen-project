package com.godavariskitchen.controller;

import com.godavariskitchen.dto.request.*;
import com.godavariskitchen.dto.response.*;
import com.godavariskitchen.enums.*;
import com.godavariskitchen.service.AdminAdministrationService;
import com.godavariskitchen.service.impl.ManagerAppointmentEmailService;
import com.godavariskitchen.service.impl.DeliveryPartnerAppointmentEmailService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminAdministrationController {

    private final AdminAdministrationService adminService;

    private final ManagerAppointmentEmailService managerAppointmentEmailService;

    private final DeliveryPartnerAppointmentEmailService deliveryPartnerAppointmentEmailService;

    // =========================================================================
    // #199. User Management
    // =========================================================================

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<AdminUserResponse>>> getAllUsers(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Boolean active) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Users fetched successfully",
                adminService.getAllUsers(role, active)
        ));
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<ApiResponse<AdminUserResponse>> getUserById(
            @PathVariable Long userId) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "User fetched successfully",
                adminService.getUserById(userId)
        ));
    }

    @PutMapping("/users/{userId}")
    public ResponseEntity<ApiResponse<AdminUserResponse>> updateUser(
            @PathVariable Long userId,
            @Valid @RequestBody AdminUserUpdateRequest request,
            Authentication auth) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "User updated successfully",
                adminService.updateUser(
                        userId,
                        request,
                        extractAdminEmail(auth)
                )
        ));
    }

    @PatchMapping("/users/{userId}/status")
    public ResponseEntity<ApiResponse<AdminUserResponse>> toggleUserStatus(
            @PathVariable Long userId,
            @RequestParam boolean active,
            Authentication auth) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "User status updated successfully",
                adminService.toggleUserStatus(
                        userId,
                        active,
                        extractAdminEmail(auth)
                )
        ));
    }

    @DeleteMapping("/users/{userId}")
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @PathVariable Long userId,
            Authentication auth) {

        adminService.deleteUser(
                userId,
                extractAdminEmail(auth)
        );

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "User deleted successfully",
                null
        ));
    }

    // =========================================================================
    // #200. Manager Management
    // =========================================================================

    @GetMapping("/managers")
    public ResponseEntity<ApiResponse<List<AdminUserResponse>>> getAllManagers() {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Managers fetched successfully",
                adminService.getAllManagers()
        ));
    }

    // =========================================================================
    // CREATE MANAGER AND SEND APPOINTMENT EMAIL
    // =========================================================================

    @PostMapping("/managers")
    public ResponseEntity<ApiResponse<AdminUserResponse>> createManager(
            @Valid @RequestBody AdminCreateStaffRequest request,
            Authentication auth) {

        AdminUserResponse manager =
                adminService.createManager(
                        request,
                        extractAdminEmail(auth)
                );

        boolean emailSent =
                managerAppointmentEmailService
                        .sendAppointmentEmail(manager);

        String message = emailSent
                ? "Manager created and appointment email sent successfully."
                : "Manager created successfully, but appointment email failed. Please resend the email.";

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                        true,
                        message,
                        manager
                ));
    }

    // =========================================================================
    // RESEND MANAGER APPOINTMENT EMAIL
    // =========================================================================

    @PostMapping("/managers/{managerId}/resend-appointment-email")
    public ResponseEntity<ApiResponse<Void>> resendManagerAppointmentEmail(
            @PathVariable Long managerId) {

        AdminUserResponse manager =
                adminService.getUserById(managerId);

        // Validate manager role

        if (!"MANAGER".equalsIgnoreCase(manager.getRole())
                && !"RESTAURANT_MANAGER"
                        .equalsIgnoreCase(manager.getRole())) {

            return ResponseEntity
                    .badRequest()
                    .body(new ApiResponse<>(
                            false,
                            "Selected user is not a manager.",
                            null
                    ));
        }

        // Validate manager account status

        if (!manager.isActive()) {

            return ResponseEntity
                    .badRequest()
                    .body(new ApiResponse<>(
                            false,
                            "Activate the manager account before sending the appointment email.",
                            null
                    ));
        }

        // Send appointment email

        boolean emailSent =
                managerAppointmentEmailService
                        .sendAppointmentEmail(manager);

        if (!emailSent) {

            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ApiResponse<>(
                            false,
                            "Unable to send appointment email. Please check SMTP configuration.",
                            null
                    ));
        }

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Manager appointment email sent successfully.",
                null
        ));
    }

    // =========================================================================
    // ACTIVATE OR DEACTIVATE MANAGER
    // =========================================================================

    @PatchMapping("/managers/{managerId}/status")
    public ResponseEntity<ApiResponse<AdminUserResponse>> toggleManagerStatus(
            @PathVariable Long managerId,
            @RequestParam boolean active,
            Authentication auth) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Manager status updated successfully",
                adminService.toggleManagerStatus(
                        managerId,
                        active,
                        extractAdminEmail(auth)
                )
        ));
    }

    // =========================================================================
    // #201. Delivery Partner Management
    // =========================================================================

    @GetMapping("/delivery-partners")
    public ResponseEntity<ApiResponse<List<AdminUserResponse>>> getAllDeliveryPartners() {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Delivery partners fetched successfully",
                adminService.getAllDeliveryPartners()
        ));
    }

    @PostMapping("/delivery-partners")
    public ResponseEntity<ApiResponse<AdminUserResponse>> createDeliveryPartner(
            @Valid @RequestBody AdminCreateStaffRequest request,
            Authentication auth) {

        AdminUserResponse partner = adminService.createDeliveryPartner(
                request, extractAdminEmail(auth));

        boolean emailSent = deliveryPartnerAppointmentEmailService
                .sendAppointmentEmail(partner);

        String message = emailSent
                ? "Delivery partner created and appointment email sent successfully."
                : "Delivery partner created successfully, but appointment email failed. Please resend the email.";

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, message, partner));
    }

    @PostMapping("/delivery-partners/{partnerId}/resend-appointment-email")
    public ResponseEntity<ApiResponse<Void>> resendDeliveryPartnerAppointmentEmail(
            @PathVariable Long partnerId) {

        AdminUserResponse partner = adminService.getUserById(partnerId);

        if (!"DELIVERY_PARTNER".equalsIgnoreCase(partner.getRole())
                && !"DELIVERY".equalsIgnoreCase(partner.getRole())) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse<>(false,
                            "Selected user is not a delivery partner.", null));
        }

        if (!partner.isActive()) {
            return ResponseEntity.badRequest()
                    .body(new ApiResponse<>(false,
                            "Activate the delivery partner account before sending the appointment email.", null));
        }

        boolean emailSent = deliveryPartnerAppointmentEmailService
                .sendAppointmentEmail(partner);

        if (!emailSent) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ApiResponse<>(false,
                            "Unable to send appointment email. Please check email configuration.", null));
        }

        return ResponseEntity.ok(new ApiResponse<>(true,
                "Delivery partner appointment email sent successfully.", null));
    }

    @PatchMapping("/delivery-partners/{partnerId}/status")
    public ResponseEntity<ApiResponse<AdminUserResponse>> toggleDeliveryPartnerStatus(
            @PathVariable Long partnerId,
            @RequestParam boolean active,
            Authentication auth) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Delivery partner status updated successfully",
                adminService.toggleDeliveryPartnerStatus(
                        partnerId,
                        active,
                        extractAdminEmail(auth)
                )
        ));
    }

    // =========================================================================
    // #202. Role Management
    // =========================================================================

    @GetMapping("/roles")
    public ResponseEntity<ApiResponse<List<AdminRoleResponse>>> getAllRoles() {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Roles fetched successfully",
                adminService.getAllRoles()
        ));
    }

    @PostMapping("/roles")
    public ResponseEntity<ApiResponse<AdminRoleResponse>> createRole(
            @Valid @RequestBody AdminRoleRequest request,
            Authentication auth) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                        true,
                        "Role created successfully",
                        adminService.createRole(
                                request,
                                extractAdminEmail(auth)
                        )
                ));
    }

    @PutMapping("/roles/{roleId}")
    public ResponseEntity<ApiResponse<AdminRoleResponse>> updateRole(
            @PathVariable Long roleId,
            @Valid @RequestBody AdminRoleRequest request,
            Authentication auth) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Role updated successfully",
                adminService.updateRole(
                        roleId,
                        request,
                        extractAdminEmail(auth)
                )
        ));
    }

    @PostMapping("/roles/{roleId}/permissions")
    public ResponseEntity<ApiResponse<AdminRoleResponse>> assignPermissionsToRole(
            @PathVariable Long roleId,
            @RequestBody List<Long> permissionIds,
            Authentication auth) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Permissions assigned to role successfully",
                adminService.assignPermissionsToRole(
                        roleId,
                        permissionIds,
                        extractAdminEmail(auth)
                )
        ));
    }

    @DeleteMapping("/roles/{roleId}")
    public ResponseEntity<ApiResponse<Void>> deleteRole(
            @PathVariable Long roleId,
            Authentication auth) {

        adminService.deleteRole(
                roleId,
                extractAdminEmail(auth)
        );

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Role deleted successfully",
                null
        ));
    }

    // =========================================================================
    // #203. Permission Management
    // =========================================================================

    @GetMapping("/permissions")
    public ResponseEntity<ApiResponse<List<AdminPermissionResponse>>> getAllPermissions(
            @RequestParam(required = false) AdminPermissionModule moduleName) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Permissions fetched successfully",
                adminService.getAllPermissions(moduleName)
        ));
    }

    @PostMapping("/permissions")
    public ResponseEntity<ApiResponse<AdminPermissionResponse>> createPermission(
            @Valid @RequestBody AdminPermissionRequest request,
            Authentication auth) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                        true,
                        "Permission created successfully",
                        adminService.createPermission(
                                request,
                                extractAdminEmail(auth)
                        )
                ));
    }

    @DeleteMapping("/permissions/{permissionId}")
    public ResponseEntity<ApiResponse<Void>> deletePermission(
            @PathVariable Long permissionId,
            Authentication auth) {

        adminService.deletePermission(
                permissionId,
                extractAdminEmail(auth)
        );

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Permission deleted successfully",
                null
        ));
    }

    // =========================================================================
    // #204. Restaurant Configuration
    // =========================================================================

    @GetMapping("/restaurant-config")
    public ResponseEntity<ApiResponse<RestaurantConfigResponse>> getRestaurantConfig() {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Restaurant configuration fetched successfully",
                adminService.getRestaurantConfig()
        ));
    }

    @PutMapping("/restaurant-config")
    public ResponseEntity<ApiResponse<RestaurantConfigResponse>> updateRestaurantConfig(
            @Valid @RequestBody RestaurantConfigRequest request,
            Authentication auth) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Restaurant configuration updated successfully",
                adminService.updateRestaurantConfig(
                        request,
                        extractAdminEmail(auth)
                )
        ));
    }

    // =========================================================================
    // #205. Business Rules
    // =========================================================================

    @GetMapping("/business-rules")
    public ResponseEntity<ApiResponse<List<BusinessRuleResponse>>> getAllBusinessRules(
            @RequestParam(required = false) Boolean activeOnly) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Business rules fetched successfully",
                adminService.getAllBusinessRules(activeOnly)
        ));
    }

    @PostMapping("/business-rules")
    public ResponseEntity<ApiResponse<BusinessRuleResponse>> upsertBusinessRule(
            @Valid @RequestBody BusinessRuleRequest request,
            Authentication auth) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Business rule saved successfully",
                adminService.upsertBusinessRule(
                        request,
                        extractAdminEmail(auth)
                )
        ));
    }

    @PatchMapping("/business-rules/{ruleId}/status")
    public ResponseEntity<ApiResponse<BusinessRuleResponse>> toggleBusinessRuleStatus(
            @PathVariable Long ruleId,
            @RequestParam boolean active,
            Authentication auth) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Business rule status updated successfully",
                adminService.toggleBusinessRuleStatus(
                        ruleId,
                        active,
                        extractAdminEmail(auth)
                )
        ));
    }

    // =========================================================================
    // #206. Audit Logs
    // =========================================================================

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<List<AdminAuditLogResponse>>> getAuditLogs(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String performedBy) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Audit logs fetched successfully",
                adminService.getAuditLogs(
                        action,
                        performedBy
                )
        ));
    }

    // =========================================================================
    // #207. Security Logs
    // =========================================================================

    @GetMapping("/security-logs")
    public ResponseEntity<ApiResponse<List<SecurityLogResponse>>> getSecurityLogs(
            @RequestParam(required = false) SecurityEventType eventType,
            @RequestParam(required = false) SecuritySeverity severity) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Security logs fetched successfully",
                adminService.getSecurityLogs(
                        eventType,
                        severity
                )
        ));
    }

    @PostMapping("/security-logs")
    public ResponseEntity<ApiResponse<SecurityLogResponse>> recordSecurityLog(
            @Valid @RequestBody SecurityLogRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                        true,
                        "Security event logged successfully",
                        adminService.recordSecurityLog(request)
                ));
    }

    // =========================================================================
    // #208. Reports
    // =========================================================================

    @GetMapping("/reports/executive")
    public ResponseEntity<ApiResponse<AdminExecutiveReportResponse>> generateExecutiveReport(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Executive report generated successfully",
                adminService.generateExecutiveReport(
                        startDate,
                        endDate
                )
        ));
    }

    // =========================================================================
    // #209. Analytics
    // =========================================================================

    @GetMapping("/analytics/platform")
    public ResponseEntity<ApiResponse<AdminPlatformAnalyticsResponse>> getPlatformAnalytics() {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Platform analytics fetched successfully",
                adminService.getPlatformAnalytics()
        ));
    }

    // =========================================================================
    // #210. Backup
    // =========================================================================

    @GetMapping("/backups")
    public ResponseEntity<ApiResponse<List<SystemBackupResponse>>> getAllBackups() {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Backup history fetched successfully",
                adminService.getAllBackups()
        ));
    }

    @PostMapping("/backups/trigger")
    public ResponseEntity<ApiResponse<SystemBackupResponse>> triggerBackup(
            @Valid @RequestBody SystemBackupRequest request,
            Authentication auth) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                        true,
                        "System backup triggered successfully",
                        adminService.triggerBackup(
                                request,
                                extractAdminEmail(auth)
                        )
                ));
    }

    @PostMapping("/backups/{backupId}/restore")
    public ResponseEntity<ApiResponse<SystemBackupResponse>> restoreBackup(
            @PathVariable Long backupId,
            Authentication auth) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Backup restored successfully",
                adminService.restoreBackup(
                        backupId,
                        extractAdminEmail(auth)
                )
        ));
    }

    // =========================================================================
    // #211. Settings
    // =========================================================================

    @GetMapping("/settings")
    public ResponseEntity<ApiResponse<List<SystemSettingResponse>>> getAllSettings(
            @RequestParam(required = false) SystemSettingCategory category) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "System settings fetched successfully",
                adminService.getAllSettings(category)
        ));
    }

    @PostMapping("/settings")
    public ResponseEntity<ApiResponse<SystemSettingResponse>> upsertSetting(
            @Valid @RequestBody SystemSettingRequest request,
            Authentication auth) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "System setting saved successfully",
                adminService.upsertSetting(
                        request,
                        extractAdminEmail(auth)
                )
        ));
    }

    @DeleteMapping("/settings/{settingKey}")
    public ResponseEntity<ApiResponse<Void>> deleteSetting(
            @PathVariable String settingKey,
            Authentication auth) {

        adminService.deleteSetting(
                settingKey,
                extractAdminEmail(auth)
        );

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "System setting deleted successfully",
                null
        ));
    }

    // =========================================================================
    // #212. Announcement Management
    // =========================================================================

    @GetMapping("/announcements")
    public ResponseEntity<ApiResponse<List<AdminAnnouncementResponse>>> getAllAnnouncements(
            @RequestParam(required = false) Boolean activeOnly) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Announcements fetched successfully",
                adminService.getAllAnnouncements(activeOnly)
        ));
    }

    @PostMapping("/announcements")
    public ResponseEntity<ApiResponse<AdminAnnouncementResponse>> createAnnouncement(
            @Valid @RequestBody AdminAnnouncementRequest request,
            Authentication auth) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                        true,
                        "Announcement created successfully",
                        adminService.createAnnouncement(
                                request,
                                extractAdminEmail(auth)
                        )
                ));
    }

    @PatchMapping("/announcements/{announcementId}/status")
    public ResponseEntity<ApiResponse<AdminAnnouncementResponse>> toggleAnnouncementStatus(
            @PathVariable Long announcementId,
            @RequestParam boolean active,
            Authentication auth) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Announcement status updated successfully",
                adminService.toggleAnnouncementStatus(
                        announcementId,
                        active,
                        extractAdminEmail(auth)
                )
        ));
    }

    @DeleteMapping("/announcements/{announcementId}")
    public ResponseEntity<ApiResponse<Void>> deleteAnnouncement(
            @PathVariable Long announcementId,
            Authentication auth) {

        adminService.deleteAnnouncement(
                announcementId,
                extractAdminEmail(auth)
        );

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Announcement deleted successfully",
                null
        ));
    }

    // =========================================================================
    // #213. Notification Management
    // =========================================================================

    @GetMapping("/notifications")
    public ResponseEntity<ApiResponse<List<AdminNotificationResponse>>> getNotificationHistory() {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Notification history fetched successfully",
                adminService.getNotificationHistory()
        ));
    }

    @PostMapping("/notifications/broadcast")
    public ResponseEntity<ApiResponse<AdminNotificationResponse>> broadcastNotification(
            @Valid @RequestBody AdminNotificationRequest request,
            Authentication auth) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                        true,
                        "Notification broadcasted successfully",
                        adminService.broadcastNotification(
                                request,
                                extractAdminEmail(auth)
                        )
                ));
    }

    // =========================================================================
    // #214. System Health
    // =========================================================================

    @GetMapping("/system-health")
    public ResponseEntity<ApiResponse<SystemHealthResponse>> getSystemHealth() {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "System health checked successfully",
                adminService.getSystemHealth()
        ));
    }

    // =========================================================================
    // #215. Access Control
    // =========================================================================

    @GetMapping("/access-control")
    public ResponseEntity<ApiResponse<List<AccessControlRuleResponse>>> getAccessControlRules(
            @RequestParam(required = false) AccessControlRuleType ruleType,
            @RequestParam(required = false) Boolean activeOnly) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Access control rules fetched successfully",
                adminService.getAccessControlRules(
                        ruleType,
                        activeOnly
                )
        ));
    }

    @PostMapping("/access-control")
    public ResponseEntity<ApiResponse<AccessControlRuleResponse>> createAccessControlRule(
            @Valid @RequestBody AccessControlRuleRequest request,
            Authentication auth) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                        true,
                        "Access control rule created successfully",
                        adminService.createAccessControlRule(
                                request,
                                extractAdminEmail(auth)
                        )
                ));
    }

    @PatchMapping("/access-control/{ruleId}/status")
    public ResponseEntity<ApiResponse<AccessControlRuleResponse>> toggleAccessControlRule(
            @PathVariable Long ruleId,
            @RequestParam boolean active,
            Authentication auth) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Access control rule updated successfully",
                adminService.toggleAccessControlRule(
                        ruleId,
                        active,
                        extractAdminEmail(auth)
                )
        ));
    }

    @DeleteMapping("/access-control/{ruleId}")
    public ResponseEntity<ApiResponse<Void>> deleteAccessControlRule(
            @PathVariable Long ruleId,
            Authentication auth) {

        adminService.deleteAccessControlRule(
                ruleId,
                extractAdminEmail(auth)
        );

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Access control rule deleted successfully",
                null
        ));
    }

    // =========================================================================
    // #216. CMS Management
    // =========================================================================

    @GetMapping("/cms")
    public ResponseEntity<ApiResponse<List<CmsContentResponse>>> getAllCmsContents(
            @RequestParam(required = false) CmsContentType contentType,
            @RequestParam(required = false) Boolean publishedOnly) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "CMS contents fetched successfully",
                adminService.getAllCmsContents(
                        contentType,
                        publishedOnly
                )
        ));
    }

    @GetMapping("/cms/{slug}")
    public ResponseEntity<ApiResponse<CmsContentResponse>> getCmsContentBySlug(
            @PathVariable String slug) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "CMS content fetched successfully",
                adminService.getCmsContentBySlug(slug)
        ));
    }

    @PostMapping("/cms")
    public ResponseEntity<ApiResponse<CmsContentResponse>> upsertCmsContent(
            @Valid @RequestBody CmsContentRequest request,
            Authentication auth) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "CMS content saved successfully",
                adminService.upsertCmsContent(
                        request,
                        extractAdminEmail(auth)
                )
        ));
    }

    @DeleteMapping("/cms/{cmsId}")
    public ResponseEntity<ApiResponse<Void>> deleteCmsContent(
            @PathVariable Long cmsId,
            Authentication auth) {

        adminService.deleteCmsContent(
                cmsId,
                extractAdminEmail(auth)
        );

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "CMS content deleted successfully",
                null
        ));
    }

    // =========================================================================
    // EXTRACT ADMIN EMAIL
    // =========================================================================

    private String extractAdminEmail(Authentication auth) {

        return (auth != null && auth.getName() != null)
                ? auth.getName()
                : "admin@godavariskitchen.com";
    }
}