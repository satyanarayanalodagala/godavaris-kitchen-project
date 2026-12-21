import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { map, timeout } from 'rxjs';

import { environment } from '../../../environments/environment';

import {
  AdminManager,
  AdminManagerResponse,
  CreateManagerRequest,
  UpdateManagerRequest
} from '../models/admin-managers.models';

@Injectable({
  providedIn: 'root'
})
export class AdminManagersService {

  private readonly http = inject(HttpClient);

  private readonly base =
    environment.apiBaseUrl.replace(/\/$/, '') +
    '/api/admin';

  private readonly url = this.base + '/managers';

  // ==========================================
  // GET ALL MANAGERS
  // ==========================================

  list() {
    return this.http
      .get<AdminManagerResponse<AdminManager[]>>(
        this.url
      )
      .pipe(
        timeout(20000),
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // CREATE MANAGER
  // ==========================================

  create(manager: CreateManagerRequest) {
    return this.createWithAppointmentEmail(manager)
      .pipe(
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // CREATE MANAGER WITH APPOINTMENT EMAIL
  // ==========================================

  createWithAppointmentEmail(
    manager: CreateManagerRequest
  ) {
    return this.http
      .post<AdminManagerResponse<AdminManager>>(
        this.url,
        manager
      )
      .pipe(
        timeout(90000),

        map(response => {

          if (
            !response.success ||
            response.data == null
          ) {
            throw new Error(
              response.message ||
              'Unable to create manager.'
            );
          }

          return response;

        })
      );
  }

  // ==========================================
  // GET MANAGER DETAILS
  // ==========================================

  getById(id: number) {
    return this.http
      .get<AdminManagerResponse<AdminManager>>(
        this.base + '/users/' + id
      )
      .pipe(
        timeout(20000),
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // UPDATE MANAGER DETAILS
  // ==========================================

  update(
    id: number,
    manager: UpdateManagerRequest
  ) {
    return this.http
      .put<AdminManagerResponse<AdminManager>>(
        this.base + '/users/' + id,
        manager
      )
      .pipe(
        timeout(30000),
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // ACTIVATE OR DEACTIVATE MANAGER
  // ==========================================

  changeStatus(
    id: number,
    active: boolean
  ) {
    return this.http
      .patch<AdminManagerResponse<AdminManager>>(
        this.url + '/' + id + '/status',
        null,
        {
          params: {
            active: String(active)
          }
        }
      )
      .pipe(
        timeout(30000),
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // RESEND MANAGER APPOINTMENT EMAIL
  // ==========================================

  resendAppointmentEmail(id: number) {

    return this.http
      .post<AdminManagerResponse<null>>(
        this.url +
        '/' +
        id +
        '/resend-appointment-email',

        null
      )
      .pipe(

        timeout(90000),

        map(response => {

          if (!response.success) {

            throw new Error(
              response.message ||
              'Unable to send appointment email.'
            );

          }

          return response.message ||
            'Manager appointment email sent successfully.';

        })
      );
  }

  // ==========================================
  // RESPONSE HANDLING
  // ==========================================

  private unwrap<T>(
    response: AdminManagerResponse<T>
  ): T {

    if (
      !response.success ||
      response.data == null
    ) {
      throw new Error(
        response.message || 'Request failed.'
      );
    }

    return response.data;
  }
}