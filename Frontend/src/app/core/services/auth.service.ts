import { Injectable, computed, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';

import {
  Observable,
  catchError,
  map,
  of,
  tap,
  throwError
} from 'rxjs';

import { environment } from '../../../environments/environment';

import {
  AuthSession,
  AuditLogItem,
  LoginHistoryItem,
  UserProfile,
  UserRole
} from '../models/auth.models';

const SESSION_KEY = 'gk_auth_session';

@Injectable({ providedIn: 'root' })
export class AuthService {

  private readonly baseUrl = environment.apiBaseUrl;

  private readonly sessionSignal = signal<AuthSession | null>(
    this.loadStoredSession()
  );

  readonly session = this.sessionSignal.asReadonly();

  readonly isAuthenticated = computed(() => {

    const session = this.sessionSignal();

    if (!session?.accessToken) {
      return false;
    }

    if (session.expiresAt && Date.now() >= session.expiresAt) {
      return false;
    }

    return true;
  });

  readonly role = computed<UserRole | null>(
    () => this.sessionSignal()?.role ?? null
  );

  readonly sessionExpiringSoon = computed(() => {

    const expiresAt = this.sessionSignal()?.expiresAt;

    if (!expiresAt) {
      return false;
    }

    const remaining = expiresAt - Date.now();

    return remaining > 0 && remaining <= 120000;
  });

  constructor(
    private http: HttpClient,
    private router: Router
  ) {}

  // ==================================================
  // TOKEN HELPERS
  // ==================================================

  getToken(): string | null {

    const session = this.sessionSignal();

    if (!session?.accessToken) {
      return null;
    }

    if (session.expiresAt && Date.now() >= session.expiresAt) {
      return null;
    }

    return session.accessToken;
  }

  getRefreshToken(): string | null {

    return this.sessionSignal()?.refreshToken ?? null;
  }

  isRemembered(): boolean {

    return !!localStorage.getItem(SESSION_KEY);
  }

  // ==================================================
  // CUSTOMER REGISTRATION
  // ==================================================

  registerCustomer(payload: {
    firstName: string;
    lastName: string;
    email: string;
    mobileNumber: string;
    password: string;
    confirmPassword: string;
  }): Observable<any> {

    return this.http.post(
      `${this.baseUrl}/api/customer/register`,
      payload
    );
  }

  // ==================================================
  // CUSTOMER EMAIL VERIFICATION
  // ==================================================

  verifyEmail(token: string): Observable<any> {

    return this.http.get(
      `${this.baseUrl}/api/customer/verify-email`,
      {
        params: { token }
      }
    );
  }

  // ==================================================
  // RESEND VERIFICATION
  // ==================================================

  resendVerification(_email: string): Observable<any> {

    return throwError(
      () => new Error(
        'Resending verification emails is not currently supported by the backend.'
      )
    );
  }

  // ==================================================
  // CUSTOMER LOGIN
  // ==================================================

  loginCustomer(payload: {
    email: string;
    password: string;
    rememberMe: boolean;
  }): Observable<AuthSession> {

    return this.http.post<any>(
      `${this.baseUrl}/api/customer/login`,
      {
        email: payload.email,
        password: payload.password,
        rememberMe: payload.rememberMe
      }
    ).pipe(

      map(response =>
        this.normalizeSession(
          response,
          payload.email
        )
      ),

      tap(session => {

        if (!session.accessToken) {

          throw new Error(
            'The backend did not return an access token.'
          );
        }

        this.persistSession(
          session,
          payload.rememberMe
        );
      })
    );
  }

  // ==================================================
  // GOOGLE CUSTOMER LOGIN
  // ==================================================

  loginWithGoogle(
    idToken: string,
    _rememberMe = true
  ): Observable<any> {

    return this.http.post<any>(
      `${this.baseUrl}/api/customer/google-login`,
      { idToken }
    );
  }

  // ==================================================
  // GOOGLE CUSTOMER REGISTRATION
  // ==================================================

  registerWithGoogle(
    idToken: string,
    mobileNumber: string,
    rememberMe = true
  ): Observable<AuthSession> {

    return this.http.post<any>(
      `${this.baseUrl}/api/customer/google-register`,
      {
        idToken,
        mobileNumber
      }
    ).pipe(

      map(response =>
        this.normalizeSession(response)
      ),

      tap(session => {

        if (!session.accessToken) {

          throw new Error(
            'The backend did not return an access token after Google registration.'
          );
        }

        this.persistSession(session, rememberMe);
      })
    );
  }

  // ==================================================
  // SAVE GOOGLE LOGIN SESSION
  // ==================================================

  saveGoogleLoginSession(
    loginResponse: any,
    rememberMe = true
  ): AuthSession {

    const session = this.normalizeSession(loginResponse);

    if (!session.accessToken) {

      throw new Error(
        'The backend did not return a valid access token.'
      );
    }

    this.persistSession(session, rememberMe);

    return session;
  }

  // ==================================================
  // STAFF PORTAL LOGIN
  // ADMIN / MANAGER / DELIVERY PARTNER
  // ==================================================

  loginRestaurantPortal(payload: {
    email: string;
    password: string;
    rememberMe: boolean;
  }): Observable<AuthSession> {

    const credentials = {

      email: payload.email.trim().toLowerCase(),

      password: payload.password

    };

    // FIRST CHECK ADMIN LOGIN

    return this.http.post<any>(
      `${this.baseUrl}/api/admin/login`,
      {
        ...credentials,
        rememberMe: payload.rememberMe
      }
    ).pipe(

      catchError(error => {

        const message = error?.error?.message;

        // ==========================================
        // MANAGER LOGIN
        // ==========================================

        if (
          error.status === 400 &&
          message === 'Access denied'
        ) {

          return this.http.post<any>(
            `${this.baseUrl}/api/manager/login`,
            credentials
          ).pipe(catchError(managerError => {
            const message = String(managerError?.error?.message ?? '');
            if ([400, 401, 403].includes(managerError.status) &&
                /^(Access denied(?:: User does not have Restaurant Manager privileges)?|Invalid email or password|Invalid manager credentials|Bad credentials)$/i.test(message)) {
              return this.http.post<any>(
                `${this.baseUrl}/api/delivery/login`,
                { identifier: credentials.email, password: credentials.password }
              );
            }
            return throwError(() => managerError);
          }));
        }

        // ==========================================
        // DELIVERY PARTNER LOGIN
        // ==========================================

        if (
          error.status === 400 &&
          message === 'Invalid email or password'
        ) {

          return this.http.post<any>(
            `${this.baseUrl}/api/delivery/login`,
            {
              identifier: credentials.email,
              password: credentials.password
            }
          );
        }

        // DO NOT RETRY LOCKED OR INACTIVE ACCOUNTS

        return throwError(() => error);
      }),

      // NORMALIZE BACKEND RESPONSE

      map(response =>
        this.normalizeSession(
          response,
          payload.email
        )
      ),

      tap(session => {

        if (!session.accessToken) {

          throw new Error(
            'The portal login response did not contain an access token.'
          );
        }

        // VALIDATE STAFF ROLE

        const role = String(session.role || '')
          .toUpperCase()
          .replace(/^ROLE_/, '');

        const allowedRoles = [
          'ADMIN',
          'MANAGER',
          'DELIVERY_PARTNER',
          'DELIVERY'
        ];

        if (!allowedRoles.includes(role)) {

          throw new Error('Access denied');
        }

        session.role = role as UserRole;

        // SAVE AUTHENTICATED SESSION

        this.persistSession(
          session,
          payload.rememberMe
        );
      })
    );
  }

  // ==================================================
  // REFRESH ACCESS TOKEN
  // ==================================================

  refreshAccessToken(): Observable<AuthSession | null> {

    const currentSession = this.sessionSignal();

    const refreshToken = currentSession?.refreshToken;

    if (!refreshToken) {

      return of(null);
    }

    const rememberMe = this.isRemembered();

    return this.http.post<any>(
      `${this.baseUrl}/api/customer/refresh`,
      { refreshToken }
    ).pipe(

      map(response => {

        const nextSession = this.normalizeSession(
          response,
          currentSession?.email
        );

        if (!nextSession.refreshToken) {

          nextSession.refreshToken = refreshToken;
        }

        if (!nextSession.role && currentSession?.role) {

          nextSession.role = currentSession.role;
        }

        if (!nextSession.fullName && currentSession?.fullName) {

          nextSession.fullName = currentSession.fullName;
        }

        if (!nextSession.firstName && currentSession?.firstName) {

          nextSession.firstName = currentSession.firstName;
        }

        if (!nextSession.lastName && currentSession?.lastName) {

          nextSession.lastName = currentSession.lastName;
        }

        if (!nextSession.accessToken) {

          throw new Error(
            'The refresh response did not contain a new access token.'
          );
        }

        return nextSession;
      }),

      tap(nextSession => {

        if (this.sessionSignal() !== currentSession) {

          throw new Error(
            'Session changed while refreshing.'
          );
        }

        this.persistSession(
          nextSession,
          rememberMe
        );
      }),

      catchError(error => {

        if (this.sessionSignal() === currentSession) {

          this.clearSession();
        }

        return throwError(() => error);
      })
    );
  }

  // ==================================================
  // CUSTOMER AND ADMIN LOGOUT
  // ==================================================

  logout(redirectTo = '/login'): void {
    const token = this.getToken();
    const refreshToken = this.getRefreshToken();
    const role = String(this.role() ?? '').toUpperCase().replace(/^ROLE_/, '');
    const isAdmin = role === 'ADMIN';
    const isCustomer = role === 'CUSTOMER';

    // The supplied backend exposes server-side logout only for ADMIN and CUSTOMER.
    // MANAGER and DELIVERY_PARTNER sessions are cleared locally because no matching
    // staff logout endpoint exists in this backend snapshot.
    if (token && refreshToken && (isAdmin || isCustomer)) {
      const path = isAdmin
        ? '/api/admin/dashboard/logout'
        : '/api/customer/logout';

      this.http.post(
        `${this.baseUrl}${path}`,
        { refreshToken },
        {
          headers: { Authorization: `Bearer ${token}` },
          responseType: 'text'
        }
      ).pipe(catchError(() => of(null))).subscribe();
    }

    this.clearSession();
    this.router.navigate([isAdmin || role === 'MANAGER' || role === 'DELIVERY_PARTNER' || role === 'DELIVERY'
      ? '/portal/login'
      : redirectTo]);
  }

  // ==================================================
  // FORGOT PASSWORD
  // ==================================================

  forgotPassword(email: string): Observable<any> {

    return this.http.post(
      `${this.baseUrl}/api/customer/forgot-password`,
      { email },
      { responseType: 'text' }
    );
  }

  // ==================================================
  // RESET PASSWORD
  // ==================================================

  resetPassword(payload: {
    token: string;
    newPassword: string;
    confirmPassword?: string;
  }): Observable<any> {

    if (!payload.confirmPassword) {

      return throwError(
        () => new Error(
          'Confirm password is required.'
        )
      );
    }

    return this.http.post(
      `${this.baseUrl}/api/customer/reset-password`,
      {
        token: payload.token,
        newPassword: payload.newPassword,
        confirmPassword: payload.confirmPassword
      },
      { responseType: 'text' }
    );
  }

  // ==================================================
  // CHANGE PASSWORD
  // ==================================================

  changePassword(payload: {
    currentPassword: string;
    newPassword: string;
    confirmPassword?: string;
  }): Observable<any> {

    if (!payload.confirmPassword) {

      return throwError(
        () => new Error(
          'Confirm password is required.'
        )
      );
    }

    return this.http.put(
      `${this.baseUrl}/api/customer/change-password`,
      {
        currentPassword: payload.currentPassword,
        newPassword: payload.newPassword,
        confirmPassword: payload.confirmPassword
      }
    );
  }

  // ==================================================
  // ACCOUNT UNLOCK
  // ==================================================

  requestAccountUnlock(_email: string): Observable<any> {

    return throwError(
      () => new Error(
        'Account unlock requests are not currently supported by the backend.'
      )
    );
  }

  // ==================================================
  // CUSTOMER PROFILE
  // ==================================================

  getProfile(): Observable<UserProfile> {

    return this.http.get<any>(
      `${this.baseUrl}/api/customer/profile`
    ).pipe(

      map(response =>
        this.normalizeProfile(response)
      )
    );
  }

  // ==================================================
  // UPDATE CUSTOMER PROFILE
  // ==================================================

  updateProfile(
    payload: Partial<UserProfile>
  ): Observable<UserProfile> {

    const names = this.splitFullName(
      payload.fullName
    );

    const requestBody = {

      firstName: payload.firstName ?? names.firstName,

      lastName: payload.lastName ?? names.lastName,

      mobileNumber: payload.mobileNumber ?? payload.phone

    };

    return this.http.put<any>(
      `${this.baseUrl}/api/customer/profile`,
      requestBody
    ).pipe(

      map(response =>
        this.normalizeProfile(response)
      ),

      tap(updated => {

        const current = this.sessionSignal();

        if (current) {

          this.persistSession(
            {
              ...current,

              firstName: updated.firstName,

              lastName: updated.lastName,

              fullName: [
                updated.firstName,
                updated.lastName
              ].filter(Boolean).join(' '),

              email: updated.email ?? current.email

            },
            this.isRemembered()
          );
        }
      })
    );
  }

  // ==================================================
  // CUSTOMER PROFILE PICTURE
  // ==================================================

  uploadProfilePicture(file: File): Observable<any> {

    const formData = new FormData();

    formData.append('file', file);

    return this.http.post(
      `${this.baseUrl}/api/customer/profile/picture`,
      formData
    );
  }

  // ==================================================
  // CUSTOMER LOGIN HISTORY
  // ==================================================

  getLoginHistory(): Observable<LoginHistoryItem[]> {

    return this.http.get<any>(
      `${this.baseUrl}/api/customer/login-history`
    ).pipe(

      map(response => {

        const result = response?.data ?? response;

        return Array.isArray(result) ? result : [];

      })
    );
  }

  // ==================================================
  // CUSTOMER AUDIT LOGS
  // ==================================================

  getAuditLogs(): Observable<AuditLogItem[]> {

    return this.http.get<any>(
      `${this.baseUrl}/api/customer/audit-logs`
    ).pipe(

      map(response => {

        const result = response?.data ?? response;

        return Array.isArray(result) ? result : [];

      })
    );
  }

  // ==================================================
  // ROLE CHECK
  // ==================================================

  hasAnyRole(allowedRoles: string[]): boolean {

    const currentRole = (this.role() || '')
      .toUpperCase()
      .replace('ROLE_', '');

    if (!currentRole) {

      return false;
    }

    return allowedRoles.some(role =>

      role.toUpperCase().replace('ROLE_', '') === currentRole

    );
  }

  // ==================================================
  // ROLE-BASED NAVIGATION
  // ==================================================

  routeByRole(role?: UserRole | null): void {

    const normalizedRole = (role || '')
      .toUpperCase()
      .replace('ROLE_', '');

    // ADMIN DASHBOARD

    if (normalizedRole === 'ADMIN') {

      this.router.navigate([
        '/admin/dashboard'
      ]);

    // MANAGER DASHBOARD

    } else if (normalizedRole === 'MANAGER') {

      this.router.navigate([
        '/manager/dashboard'
      ]);

    // DELIVERY PARTNER DASHBOARD

    } else if (
      normalizedRole === 'DELIVERY_PARTNER' ||
      normalizedRole === 'DELIVERY'
    ) {

      this.router.navigate([
        '/delivery/dashboard'
      ]);

    // CUSTOMER DASHBOARD

    } else {

      this.router.navigate([
        '/customer/dashboard'
      ]);
    }
  }

  // ==================================================
  // REMAINING SESSION TIME
  // ==================================================

  getRemainingSessionSeconds(): number {

    const expiresAt = this.sessionSignal()?.expiresAt;

    if (!expiresAt) {

      return 0;
    }

    return Math.max(
      0,
      Math.floor((expiresAt - Date.now()) / 1000)
    );
  }

  // ==================================================
  // NORMALIZE LOGIN RESPONSE
  //
  // SUPPORTS:
  // CUSTOMER LOGIN
  // ADMIN LOGIN
  // MANAGER LOGIN
  // DELIVERY PARTNER LOGIN
  // GOOGLE LOGIN
  // ==================================================

  private normalizeSession(
    raw: any,
    fallbackEmail?: string
  ): AuthSession {

    const outerPayload = raw?.data ?? raw ?? {};

    const payload =
      outerPayload?.loginResponse ??
      outerPayload;

    const user = payload?.user ?? {};

    const accessToken =
      payload?.accessToken ??
      payload?.token ??
      '';

    const firstName =
      user.firstName ??
      outerPayload.firstName;

    const lastName =
      user.lastName ??
      outerPayload.lastName;

    const fullName = [
      firstName,
      lastName
    ].filter(Boolean).join(' ');

    let expiresAt: number | undefined;

    // TOKEN EXPIRATION

    if (payload?.expiresAt) {

      const value = Number(payload.expiresAt);

      expiresAt = value < 1000000000000
        ? value * 1000
        : value;

    } else if (payload?.expiresIn) {

      expiresAt =
        Date.now() + Number(payload.expiresIn) * 1000;
    }

    // RETURN NORMALIZED AUTH SESSION

    return {

      accessToken,

      refreshToken: payload?.refreshToken,

      tokenType: payload?.tokenType ?? 'Bearer',

      role:
        user.role ??
        payload.role ??
        payload.userRole ??
        'CUSTOMER',

      email:
        user.email ??
        payload.email ??
        outerPayload.email ??
        fallbackEmail,

      firstName,

      lastName,

      fullName:
        user.fullName ??
        user.name ??
        payload.fullName ??
        payload.name ??
        payload.partnerProfile?.fullName ??
        fullName,

      expiresAt
    };
  }

  // ==================================================
  // NORMALIZE CUSTOMER PROFILE
  // ==================================================

  private normalizeProfile(raw: any): UserProfile {

    const profile = raw?.data ?? raw ?? {};

    const firstName = profile.firstName ?? '';

    const lastName = profile.lastName ?? '';

    return {

      id: profile.id,

      firstName,

      lastName,

      fullName:
        profile.fullName ??
        [firstName, lastName]
          .filter(Boolean)
          .join(' '),

      email: profile.email ?? '',

      mobileNumber: profile.mobileNumber ?? '',

      phone: profile.mobileNumber ?? '',

      profilePictureUrl: profile.profilePictureUrl,

      role: profile.role,

      active: profile.active

    };
  }

  // ==================================================
  // SPLIT FULL NAME
  // ==================================================

  private splitFullName(
    fullName?: string
  ): { firstName: string; lastName: string } {

    const parts = (fullName ?? '')
      .trim()
      .split(/\s+/)
      .filter(Boolean);

    return {

      firstName: parts[0] ?? '',

      lastName: parts.slice(1).join(' ')

    };
  }

  // ==================================================
  // SAVE SESSION
  // ==================================================

  private persistSession(
    session: AuthSession,
    rememberMe: boolean
  ): void {

    this.sessionSignal.set(session);

    const serialized = JSON.stringify(session);

    localStorage.removeItem(SESSION_KEY);

    sessionStorage.removeItem(SESSION_KEY);

    if (rememberMe) {

      localStorage.setItem(
        SESSION_KEY,
        serialized
      );

    } else {

      sessionStorage.setItem(
        SESSION_KEY,
        serialized
      );
    }
  }

  // ==================================================
  // CLEAR SESSION
  // ==================================================

  private clearSession(): void {

    this.sessionSignal.set(null);

    localStorage.removeItem(SESSION_KEY);

    sessionStorage.removeItem(SESSION_KEY);
  }

  // ==================================================
  // LOAD STORED SESSION
  // ==================================================

  private loadStoredSession(): AuthSession | null {

    try {

      const raw =
        sessionStorage.getItem(SESSION_KEY) ||
        localStorage.getItem(SESSION_KEY);

      if (!raw) {

        return null;
      }

      const parsed = JSON.parse(raw) as AuthSession;

      if (
        parsed.expiresAt &&
        Date.now() >= parsed.expiresAt
      ) {

        if (!parsed.refreshToken) {

          localStorage.removeItem(SESSION_KEY);

          sessionStorage.removeItem(SESSION_KEY);

          return null;
        }
      }

      return parsed;

    } catch {

      localStorage.removeItem(SESSION_KEY);

      sessionStorage.removeItem(SESSION_KEY);

      return null;
    }
  }
}