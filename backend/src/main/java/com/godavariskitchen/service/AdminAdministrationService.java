package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.*;
import com.godavariskitchen.dto.response.*;
import com.godavariskitchen.enums.*;
import java.time.LocalDate;
import java.util.List;

public interface AdminAdministrationService {

    // #199. User Management
    List<AdminUserResponse> getAllUsers(String role, Boolean active);
    AdminUserResponse getUserById(Long userId);
    AdminUserResponse updateUser(Long userId, AdminUserUpdateRequest request, String adminEmail);
    AdminUserResponse toggleUserStatus(Long userId, boolean active, String adminEmail);
    void deleteUser(Long userId, String adminEmail);

    // #200. Manager Management
    List<AdminUserResponse> getAllManagers();
    AdminUserResponse createManager(AdminCreateStaffRequest request, String adminEmail);
    AdminUserResponse toggleManagerStatus(Long managerId, boolean active, String adminEmail);

    // #201. Delivery Partner Management
    List<AdminUserResponse> getAllDeliveryPartners();
    AdminUserResponse createDeliveryPartner(AdminCreateStaffRequest request, String adminEmail);
    AdminUserResponse toggleDeliveryPartnerStatus(Long partnerId, boolean active, String adminEmail);

    // #202. Role Management
    List<AdminRoleResponse> getAllRoles();
    AdminRoleResponse createRole(AdminRoleRequest request, String adminEmail);
    AdminRoleResponse updateRole(Long roleId, AdminRoleRequest request, String adminEmail);
    AdminRoleResponse assignPermissionsToRole(Long roleId, List<Long> permissionIds, String adminEmail);
    void deleteRole(Long roleId, String adminEmail);

    // #203. Permission Management
    List<AdminPermissionResponse> getAllPermissions(AdminPermissionModule moduleName);
    AdminPermissionResponse createPermission(AdminPermissionRequest request, String adminEmail);
    void deletePermission(Long permissionId, String adminEmail);

    // #204. Restaurant Configuration
    RestaurantConfigResponse getRestaurantConfig();
    RestaurantConfigResponse updateRestaurantConfig(RestaurantConfigRequest request, String adminEmail);

    // #205. Business Rules
    List<BusinessRuleResponse> getAllBusinessRules(Boolean activeOnly);
    BusinessRuleResponse upsertBusinessRule(BusinessRuleRequest request, String adminEmail);
    BusinessRuleResponse toggleBusinessRuleStatus(Long ruleId, boolean active, String adminEmail);

    // #206. Audit Logs
    List<AdminAuditLogResponse> getAuditLogs(String action, String performedBy);

    // #207. Security Logs
    List<SecurityLogResponse> getSecurityLogs(SecurityEventType eventType, SecuritySeverity severity);
    SecurityLogResponse recordSecurityLog(SecurityLogRequest request);

    // #208. Reports
    AdminExecutiveReportResponse generateExecutiveReport(LocalDate startDate, LocalDate endDate);

    // #209. Analytics
    AdminPlatformAnalyticsResponse getPlatformAnalytics();

    // #210. Backup
    List<SystemBackupResponse> getAllBackups();
    SystemBackupResponse triggerBackup(SystemBackupRequest request, String adminEmail);
    SystemBackupResponse restoreBackup(Long backupId, String adminEmail);

    // #211. Settings
    List<SystemSettingResponse> getAllSettings(SystemSettingCategory category);
    SystemSettingResponse upsertSetting(SystemSettingRequest request, String adminEmail);
    void deleteSetting(String settingKey, String adminEmail);

    // #212. Announcement Management
    List<AdminAnnouncementResponse> getAllAnnouncements(Boolean activeOnly);
    AdminAnnouncementResponse createAnnouncement(AdminAnnouncementRequest request, String adminEmail);
    AdminAnnouncementResponse toggleAnnouncementStatus(Long announcementId, boolean active, String adminEmail);
    void deleteAnnouncement(Long announcementId, String adminEmail);

    // #213. Notification Management
    List<AdminNotificationResponse> getNotificationHistory();
    AdminNotificationResponse broadcastNotification(AdminNotificationRequest request, String adminEmail);

    // #214. System Health
    SystemHealthResponse getSystemHealth();

    // #215. Access Control
    List<AccessControlRuleResponse> getAccessControlRules(AccessControlRuleType ruleType, Boolean activeOnly);
    AccessControlRuleResponse createAccessControlRule(AccessControlRuleRequest request, String adminEmail);
    AccessControlRuleResponse toggleAccessControlRule(Long ruleId, boolean active, String adminEmail);
    void deleteAccessControlRule(Long ruleId, String adminEmail);

    // #216. CMS Management
    List<CmsContentResponse> getAllCmsContents(CmsContentType contentType, Boolean publishedOnly);
    CmsContentResponse getCmsContentBySlug(String slug);
    CmsContentResponse upsertCmsContent(CmsContentRequest request, String adminEmail);
    void deleteCmsContent(Long cmsId, String adminEmail);
}