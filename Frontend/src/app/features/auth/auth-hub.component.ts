import { Component, OnInit, OnDestroy, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import { AuthService } from '../../core/services/auth.service';
import { environment } from '../../../environments/environment';

// Google Identity Services is loaded from src/index.html.
declare const google: any;

type AuthMode =
  | 'customer-login'
  | 'register'
  | 'portal-login'
  | 'verify'
  | 'recovery';

@Component({
  selector: 'app-auth-hub',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './auth-hub.component.html',
  styleUrl: './auth-hub.component.css'
})
export class AuthHubComponent implements OnInit, OnDestroy {

  // =========================================
  // AUTHENTICATION MODE
  // =========================================

  mode: AuthMode = 'customer-login';

  // =========================================
  // PASSWORD VISIBILITY
  // =========================================

  showLoginPassword = signal(false);
  showRegPassword = signal(false);
  showConfirmPassword = signal(false);
  showPortalPassword = signal(false);

  // RESET PASSWORD VISIBILITY

  showResetPassword = signal(false);
  showResetConfirmPassword = signal(false);

  // =========================================
  // LOADING AND MESSAGES
  // =========================================

  loading = signal(false);
  statusMsg = signal<string | null>(null);
  errorMsg = signal<string | null>(null);

  private notificationTimer: ReturnType<typeof setTimeout> | null = null;
  private destroyed = false;
  private resetRedirectTimer: ReturnType<typeof setTimeout> | null = null;

  // =========================================
  // CUSTOMER LOGIN
  // =========================================

  loginForm = {
    email: '',
    password: '',
    rememberMe: true
  };

  // =========================================
  // STAFF PORTAL LOGIN
  // =========================================

  portalForm = {
    email: '',
    password: '',
    rememberMe: true
  };

  // =========================================
  // CUSTOMER REGISTRATION
  // =========================================

  regForm = {
    firstName: '',
    lastName: '',
    email: '',
    mobileNumber: '',
    password: ''
  };

  confirmPassword = '';

  // =========================================
  // EMAIL VERIFICATION
  // =========================================

  verifyForm = {
    email: '',
    token: ''
  };

  // =========================================
  // PASSWORD RECOVERY
  // =========================================

  forgotEmail = '';

  unlockEmail = '';

  resetForm = {
    token: '',
    newPassword: '',
    confirmPassword: ''
  };

  constructor(
    public auth: AuthService,
    private route: ActivatedRoute,
    private router: Router
  ) {}

  // =========================================
  // INITIALIZATION
  // =========================================

  ngOnInit(): void {

    const currentUrl = this.router.url;
    const path = this.route.snapshot.routeConfig?.path || '';
    const queryParams = this.route.snapshot.queryParamMap;

    const token = queryParams.get('token');

    if (token) {
      this.resetForm.token = token;
      this.verifyForm.token = token;
    }

    const email = queryParams.get('email');

    if (email) {
      this.verifyForm.email = email;
      this.forgotEmail = email;
      this.loginForm.email = email;
    }

    if (queryParams.get('registered') === 'true') {
      this.notify(
        'Account created successfully! Please check your email for verification.'
      );
    }

    if (currentUrl.startsWith('/portal/login')) {
      this.mode = 'portal-login';
      return;
    }

    switch (path) {

      case 'register':
        this.mode = 'register';
        break;

      case 'verify-email':
        this.mode = 'verify';
        break;

      case 'forgot-password':
      case 'reset-password':
        this.mode = 'recovery';
        break;

      default:
        this.mode = 'customer-login';
    }
  }

  // =========================================
  // NAVIGATION
  // =========================================

  goToRegister(): void {

    this.clearMessages();

    this.router.navigate(['/register']);
  }

  goToLogin(): void {

    this.clearMessages();

    this.router.navigate(['/login']);
  }

  goToPortalLogin(): void {

    this.clearMessages();

    this.router.navigate(['/portal/login']);
  }

  openForgotWithEmail(email?: string): void {

    if (email) {
      this.forgotEmail = email.trim();
    }

    this.clearMessages();

    this.router.navigate(['/forgot-password'], {
      queryParams: this.forgotEmail
        ? { email: this.forgotEmail }
        : {}
    });
  }

  openVerify(): void {

    this.clearMessages();

    this.router.navigate(['/verify-email'], {
      queryParams: this.verifyForm.token
        ? { token: this.verifyForm.token }
        : {}
    });
  }

  // =========================================
  // MESSAGE HELPERS
  // =========================================

  private notify(
    message: string,
    isError = false
  ): void {

    if (this.destroyed) return;

    this.clearMessages();

    this.statusMsg.set(
      isError ? null : message
    );

    this.errorMsg.set(
      isError ? message : null
    );

    this.notificationTimer = setTimeout(() => {
      this.clearMessages();
    }, 5000);
  }

  private clearMessages(): void {

    if (this.notificationTimer !== null) {
      clearTimeout(this.notificationTimer);
      this.notificationTimer = null;
    }

    this.statusMsg.set(null);
    this.errorMsg.set(null);
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    if (this.resetRedirectTimer !== null) {
      clearTimeout(this.resetRedirectTimer);
      this.resetRedirectTimer = null;
    }
    this.clearMessages();
  }

  // =========================================
  // GOOGLE LOGIN
  // =========================================

  signInWithGoogle(): void {

    if (this.loading()) {
      return;
    }

    this.clearMessages();

    if (
      typeof google === 'undefined' ||
      !google.accounts?.id
    ) {

      this.notify(
        'Google Sign-In could not load. Refresh the page and try again.',
        true
      );

      return;
    }

    if (!environment.googleClientId) {

      this.notify(
        'Google Client ID is missing from the Angular environment configuration.',
        true
      );

      return;
    }

    try {

      google.accounts.id.initialize({

        client_id: environment.googleClientId,

        callback: (credentialResponse: any) => {

          const idToken = credentialResponse?.credential;

          if (!idToken) {

            this.notify(
              'Google did not return an ID token. Please try again.',
              true
            );

            return;
          }

          this.continueGoogleAuthentication(idToken);
        }
      });

      google.accounts.id.prompt((notification: any) => {

        if (
          notification?.isNotDisplayed?.() ||
          notification?.isSkippedMoment?.()
        ) {

          this.notify(
            'Google sign-in was not displayed. Check your browser sign-in settings and try again.',
            true
          );
        }
      });

    } catch (error) {

      console.error(
        'Google Identity Services initialization failed:',
        error
      );

      this.notify(
        'Unable to start Google Sign-In. Please try again.',
        true
      );
    }
  }

  // =========================================
  // GOOGLE AUTHENTICATION
  // =========================================

  private continueGoogleAuthentication(
    idToken: string
  ): void {

    this.loading.set(true);
    this.clearMessages();

    this.auth.loginWithGoogle(
      idToken,
      this.loginForm.rememberMe
    ).subscribe({

      next: (response: any) => {

        const result = response?.data ?? response;

        if (result?.registrationRequired === true) {

          this.loading.set(false);

          this.completeGoogleRegistration(idToken);

          return;
        }

        const loginResponse = result?.loginResponse;

        if (!loginResponse?.accessToken) {

          this.loading.set(false);

          this.notify(
            'Google login response did not contain a valid login session.',
            true
          );

          return;
        }

        try {

          const session = this.auth.saveGoogleLoginSession(
            loginResponse,
            this.loginForm.rememberMe
          );

          this.loading.set(false);

          this.notify('Google sign-in successful.');

          this.finishLogin(
            session.role || 'CUSTOMER'
          );

        } catch (error) {

          this.loading.set(false);

          console.error(
            'Google session could not be saved:',
            error
          );

          this.notify(
            'Google sign-in succeeded, but a valid login session could not be created.',
            true
          );
        }
      },

      error: (error: any) => {

        this.loading.set(false);

        console.error(
          'Google login request failed:',
          error
        );

        this.notify(
          error?.error?.message ||
          'Google sign-in failed. Please try again.',
          true
        );
      }
    });
  }

  // =========================================
  // GOOGLE REGISTRATION
  // =========================================

  private completeGoogleRegistration(
    idToken: string
  ): void {

    const mobileNumber = window.prompt(
      'Your Google account is not registered yet. Enter your 10-digit Indian mobile number to create your customer account:'
    );

    if (mobileNumber === null) {

      this.notify(
        'Google registration was cancelled.'
      );

      return;
    }

    const normalizedMobile = mobileNumber.trim();

    if (!/^[6-9]\d{9}$/.test(normalizedMobile)) {

      this.notify(
        'Enter a valid 10-digit Indian mobile number.',
        true
      );

      return;
    }

    this.loading.set(true);
    this.clearMessages();

    this.auth.registerWithGoogle(
      idToken,
      normalizedMobile,
      this.loginForm.rememberMe
    ).subscribe({

      next: (session) => {

        this.loading.set(false);

        this.notify(
          'Your account was created successfully with Google.'
        );

        this.finishLogin(
          session.role || 'CUSTOMER'
        );
      },

      error: (error: any) => {

        this.loading.set(false);

        console.error(
          'Google registration request failed:',
          error
        );

        this.notify(
          error?.error?.message ||
          error?.message ||
          'Google registration failed. Please try again.',
          true
        );
      }
    });
  }

  // =========================================
  // LOGIN REDIRECTION
  // =========================================

  private finishLogin(role?: string): void {

    const returnUrl =
      this.route.snapshot.queryParamMap.get('returnUrl');

    if (
      returnUrl &&
      returnUrl.startsWith('/') &&
      !returnUrl.startsWith('//')
    ) {

      this.router.navigateByUrl(returnUrl);

      return;
    }

    this.auth.routeByRole(role || 'CUSTOMER');
  }

  // =========================================
  // CUSTOMER LOGIN
  // =========================================

  submitCustomerLogin(): void {

    if (this.loading()) {
      return;
    }

    const email =
      this.loginForm.email.trim().toLowerCase();

    const password =
      this.loginForm.password;

    if (!email || !password) {

      this.notify(
        'Enter your email address and password.',
        true
      );

      return;
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {

      this.notify(
        'Enter a valid email address.',
        true
      );

      return;
    }

    this.loginForm.email = email;

    this.loading.set(true);
    this.clearMessages();

    this.auth.loginCustomer(
      this.loginForm
    ).subscribe({

      next: (session) => {

        this.loading.set(false);

        this.finishLogin(
          session.role || 'CUSTOMER'
        );
      },

      error: (error) => {

        this.loading.set(false);

        this.notify(
          error?.error?.message ||
          error?.message ||
          'Login failed. Check your email and password.',
          true
        );
      }
    });
  }

  // =========================================
  // STAFF PORTAL LOGIN
  // =========================================

  submitPortalLogin(): void {

    if (this.loading()) {
      return;
    }

    const email =
      this.portalForm.email.trim().toLowerCase();

    const password =
      this.portalForm.password;

    if (!email || !password) {

      this.notify(
        'Enter your staff email and password.',
        true
      );

      return;
    }

    this.portalForm.email = email;

    this.loading.set(true);
    this.clearMessages();

    this.auth.loginRestaurantPortal(
      this.portalForm
    ).subscribe({

      next: (session) => {

        this.loading.set(false);

        this.finishLogin(session.role);
      },

      error: (error) => {

        this.loading.set(false);

        this.notify(
          error?.error?.message ||
          error?.message ||
          'Staff portal login failed. Please check your credentials.',
          true
        );
      }
    });
  }

  // =========================================
  // CUSTOMER REGISTRATION
  // =========================================

  submitRegister(): void {

    if (this.loading()) {
      return;
    }

    this.clearMessages();

    const firstName =
      this.regForm.firstName.trim();

    const lastName =
      this.regForm.lastName.trim();

    const email =
      this.regForm.email.trim().toLowerCase();

    const mobileNumber =
      this.regForm.mobileNumber.trim();

    const password =
      this.regForm.password;

    const confirmPassword =
      this.confirmPassword;

    if (!firstName || firstName.length > 50) {

      this.notify(
        'First name is required and must not exceed 50 characters.',
        true
      );

      return;
    }

    if (!lastName || lastName.length > 50) {

      this.notify(
        'Last name is required and must not exceed 50 characters.',
        true
      );

      return;
    }

    if (
      !email ||
      email.length > 100 ||
      !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)
    ) {

      this.notify(
        'Please enter a valid email address.',
        true
      );

      return;
    }

    if (!/^[6-9]\d{9}$/.test(mobileNumber)) {

      this.notify(
        'Enter a valid 10-digit Indian mobile number.',
        true
      );

      return;
    }

    if (
      password.length < 8 ||
      password.length > 100
    ) {

      this.notify(
        'Password must contain between 8 and 100 characters.',
        true
      );

      return;
    }

    if (
      !confirmPassword ||
      confirmPassword.length > 100
    ) {

      this.notify(
        'Please confirm your password.',
        true
      );

      return;
    }

    if (password !== confirmPassword) {

      this.notify(
        'Password and Confirm Password do not match.',
        true
      );

      return;
    }

    const registrationPayload = {
      firstName,
      lastName,
      email,
      mobileNumber,
      password,
      confirmPassword
    };

    this.loading.set(true);

    this.auth.registerCustomer(
      registrationPayload
    ).subscribe({

      next: () => {

        this.loading.set(false);

        this.regForm.password = '';
        this.confirmPassword = '';

        this.router.navigate(['/login'], {

          queryParams: {
            registered: 'true',
            email
          }
        });
      },

      error: (error) => {

        this.loading.set(false);

        this.notify(
          error?.error?.message ||
          'Registration failed. Please try again.',
          true
        );
      }
    });
  }

  // =========================================
  // EMAIL VERIFICATION
  // Backend accepts token only.
  // =========================================

  submitVerify(): void {

    if (this.loading()) {
      return;
    }

    const token =
      this.verifyForm.token.trim();

    if (!token) {

      this.notify(
        'Enter your email verification token.',
        true
      );

      return;
    }

    this.loading.set(true);
    this.clearMessages();

    this.auth.verifyEmail(token).subscribe({

      next: (response: any) => {

        this.loading.set(false);

        const result = response?.data ?? response;

        if (result?.success === false) {

          this.notify(
            result?.message ||
            'Email verification failed.',
            true
          );

          return;
        }

        this.notify(
          result?.message ||
          'Email verified successfully.'
        );
      },

      error: (error) => {

        this.loading.set(false);

        this.notify(
          error?.error?.message ||
          'Email verification failed.',
          true
        );
      }
    });
  }

  // =========================================
  // RESEND VERIFICATION
  // Backend endpoint is not available.
  // =========================================

  submitResend(): void {

    this.notify(
      'Resending verification emails is not currently available. Please use the verification link already sent to your email.',
      true
    );
  }

  // =========================================
  // FORGOT PASSWORD
  // =========================================

  submitForgot(): void {

    if (this.loading()) {
      return;
    }

    const email =
      this.forgotEmail.trim().toLowerCase();

    if (!email) {

      this.notify(
        'Enter your registered email address.',
        true
      );

      return;
    }

    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {

      this.notify(
        'Enter a valid email address.',
        true
      );

      return;
    }

    this.forgotEmail = email;

    this.loading.set(true);
    this.clearMessages();

    this.auth.forgotPassword(email).subscribe({

      next: (response: any) => {

        this.loading.set(false);

        const result = response?.data ?? response;

        this.notify(
          result?.message ||
          'If an account exists with this email, password reset instructions have been sent.'
        );
      },

      error: (error) => {

        this.loading.set(false);

        this.notify(
          error?.error?.message ||
          'Could not send password reset instructions.',
          true
        );
      }
    });
  }

  // =========================================
  // RESET PASSWORD
  // Backend requires confirmPassword.
  // =========================================

  submitReset(): void {

    if (this.loading()) {
      return;
    }

    const token =
      this.resetForm.token.trim();

    const newPassword =
      this.resetForm.newPassword;

    const confirmPassword =
      this.resetForm.confirmPassword;

    if (!token) {

      this.notify(
        'Reset token is required.',
        true
      );

      return;
    }

    if (
      !newPassword ||
      newPassword.length < 8 ||
      newPassword.length > 100
    ) {

      this.notify(
        'Password must contain between 8 and 100 characters.',
        true
      );

      return;
    }

    if (!confirmPassword) {

      this.notify(
        'Please confirm your new password.',
        true
      );

      return;
    }

    if (newPassword !== confirmPassword) {

      this.notify(
        'New password and confirm password do not match.',
        true
      );

      return;
    }

    this.loading.set(true);
    this.clearMessages();

    this.auth.resetPassword({
      token,
      newPassword,
      confirmPassword
    }).subscribe({

      next: () => {

        if (this.destroyed) return;

        this.resetForm.token = '';
        this.resetForm.newPassword = '';
        this.resetForm.confirmPassword = '';
        this.showResetPassword.set(false);
        this.showResetConfirmPassword.set(false);

        const portal = this.route.snapshot.queryParamMap.get('portal');
        const loginUrl = portal === 'staff' ? '/portal/login' : '/login';
        const currentUrl = this.router.url;

        this.notify(
          'Password reset successful. Redirecting to login in 5 seconds.'
        );

        this.resetRedirectTimer = setTimeout(() => {
          this.resetRedirectTimer = null;
          this.loading.set(false);

          if (this.destroyed || this.router.url !== currentUrl) return;

          void this.router.navigate([loginUrl], { replaceUrl: true });
        }, 5000);
      },

      error: (error) => {

        this.loading.set(false);

        this.notify(
          error?.error?.message ||
          'Password reset failed.',
          true
        );
      }
    });
  }

  // =========================================
  // ACCOUNT UNLOCK
  // Backend endpoint is not available.
  // =========================================

  submitUnlock(): void {

    this.notify(
      'Account unlock requests are not currently supported by the backend. Please contact the restaurant administrator.',
      true
    );
  }
}