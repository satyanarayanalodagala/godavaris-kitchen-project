import {
  HttpErrorResponse,
  HttpEvent,
  HttpHandlerFn,
  HttpInterceptorFn,
  HttpRequest
} from '@angular/common/http';

import { inject } from '@angular/core';

import {
  Observable,
  catchError,
  finalize,
  map,
  shareReplay,
  switchMap,
  throwError
} from 'rxjs';

import { AuthService } from '../services/auth.service';
import { environment } from '../../../environments/environment';

// ==================================================
// SHARED TOKEN REFRESH REQUEST
// ==================================================

let refreshRequest$: Observable<string> | null = null;

// ==================================================
// PUBLIC AUTHENTICATION ENDPOINTS
// ==================================================

const PUBLIC_AUTH = new Set([
  '/api/customer/login',
  '/api/customer/register',
  '/api/customer/refresh',
  '/api/customer/forgot-password',
  '/api/customer/reset-password',
  '/api/customer/google-login',
  '/api/customer/google-register',
  '/api/customer/verify-email',
  '/api/verify-email',
  '/api/auth/portal/login',
  '/api/admin/login'
]);

// ==================================================
// LOGOUT ENDPOINTS
// ==================================================

const LOGOUT = new Set([
  '/api/customer/logout',
  '/api/admin/dashboard/logout'
]);

// ==================================================
// ATTACH BEARER TOKEN
// ==================================================

function attachBearer(
  request: HttpRequest<unknown>,
  token: string | null
): HttpRequest<unknown> {

  if (!token) {
    return request;
  }

  return request.clone({
    setHeaders: {
      Authorization: `Bearer ${token}`
    }
  });
}

// ==================================================
// AUTHENTICATION INTERCEPTOR
// ==================================================

export const authInterceptor: HttpInterceptorFn = (

  req: HttpRequest<unknown>,

  next: HttpHandlerFn

): Observable<HttpEvent<unknown>> => {

  const auth = inject(AuthService);

  // ==================================================
  // 1. VALIDATE BACKEND API URL
  // ==================================================

  const base = new URL(environment.apiBaseUrl);

  const url = new URL(
    req.url,
    window.location.origin
  );

  /**
   * Never send authentication tokens to external
   * websites, image URLs or third-party services.
   */
  if (
    url.origin !== base.origin ||
    !url.pathname.startsWith('/api/')
  ) {
    return next(req);
  }

  // ==================================================
  // 2. SKIP PUBLIC AUTHENTICATION ENDPOINTS
  // ==================================================

  if (PUBLIC_AUTH.has(url.pathname)) {
    return next(req);
  }

  // ==================================================
  // 3. HANDLE LOGOUT REQUESTS
  // ==================================================

  /**
   * Logout APIs require authentication.
   * However, they must not trigger token refresh.
   */
  if (LOGOUT.has(url.pathname)) {
    return next(
      attachBearer(req, auth.getToken())
    );
  }

  // ==================================================
  // 4. IDENTIFY CUSTOMER OR STAFF SESSION
  // ==================================================

  const portal = auth.hasAnyRole([
    'ADMIN',
    'MANAGER',
    'DELIVERY_PARTNER',
    'DELIVERY'
  ]);

  // ==================================================
  // 5. GET CURRENT ACCESS TOKEN
  // ==================================================

  const token = auth.getToken();

  const authRequest = attachBearer(req, token);

  // ==================================================
  // 6. EXECUTE AUTHENTICATED REQUEST
  // ==================================================

  return next(authRequest).pipe(

    catchError((error: HttpErrorResponse) => {

      // ==============================================
      // 7. HANDLE UNAUTHORIZED RESPONSE
      // ==============================================

      if (
        error.status !== 401 ||
        !auth.getRefreshToken()
      ) {
        return throwError(() => error);
      }

      // ==============================================
      // 8. CHECK WHETHER TOKEN WAS ALREADY REFRESHED
      // ==============================================

      const current = auth.getToken();

      if (current && current !== token) {

        const retryRequest = attachBearer(
          req,
          current
        );

        return next(retryRequest);
      }

      // ==============================================
      // 9. START A SHARED REFRESH REQUEST
      // ==============================================

      if (!refreshRequest$) {

        const initialSession = auth.session();

        refreshRequest$ = auth.refreshAccessToken().pipe(

          // Extract the refreshed access token.
          map(session => {

            const newAccessToken =
              session?.accessToken;

            if (!newAccessToken) {

              throw new Error(
                'Missing access token after refresh.'
              );
            }

            return newAccessToken;
          }),

          // ==========================================
          // 10. HANDLE REFRESH FAILURE
          // ==========================================

          catchError(refreshError => {

            /**
             * Do not log out a newly established
             * session because an older refresh failed.
             */
            if (
              !auth.session() ||
              auth.session() === initialSession
            ) {

              auth.logout(
                portal ? '/portal/login' : '/login'
              );
            }

            return throwError(
              () => refreshError
            );
          }),

          // ==========================================
          // 11. RESET REFRESH REQUEST
          // ==========================================

          finalize(() => {
            refreshRequest$ = null;
          }),

          // ==========================================
          // 12. PREVENT DUPLICATE REFRESH REQUESTS
          // ==========================================

          shareReplay({
            bufferSize: 1,
            refCount: false
          })
        );
      }

      // ==============================================
      // 13. RETRY ORIGINAL REQUEST
      // ==============================================

      return refreshRequest$.pipe(

        switchMap(newToken => {

          const retryRequest = attachBearer(
            req,
            newToken
          );

          return next(retryRequest);
        })
      );
    })
  );
};