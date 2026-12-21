export type UserRole =
  | 'CUSTOMER'
  | 'ADMIN'
  | 'MANAGER'
  | 'DELIVERY_PARTNER'
  | string;

/**
 * Authentication session returned after successful login.
 */
export interface AuthSession {
  accessToken: string;
  refreshToken?: string;
  tokenType?: string;
  role: UserRole;
  email?: string;
  fullName?: string;
  firstName?: string;
  lastName?: string;
  expiresAt?: number;
}

/**
 * Customer profile.
 * Field names follow the backend UserResponse DTO.
 */
export interface UserProfile {
  id?: number | string;
  firstName?: string;
  lastName?: string;
  email: string;
  mobileNumber?: string;
  profilePictureUrl?: string;
  role?: UserRole;
  active?: boolean;

  // Compatibility fields used by existing dashboard code.
  fullName?: string;
  phone?: string;
}

/**
 * Customer login history.
 */
export interface LoginHistoryItem {
  id?: number | string;
  timestamp?: string;
  loginTime?: string;
  ipAddress?: string;
  device?: string;
  userAgent?: string;
  status?: string;
}

/**
 * Audit logs are retained for staff/admin functionality.
 */
export interface AuditLogItem {
  id?: number | string;
  actor?: string;
  action?: string;
  target?: string;
  timestamp?: string;
  details?: string;
}