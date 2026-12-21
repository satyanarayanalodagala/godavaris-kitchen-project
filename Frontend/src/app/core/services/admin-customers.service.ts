import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';

import { map, timeout } from 'rxjs';

import { environment } from '../../../environments/environment';

import {
  AdminApiResponse,
  AdminCustomer,
  AdminCustomerUpdate
} from '../models/admin-customers.models';

@Injectable({
  providedIn: 'root'
})
export class AdminCustomersService {

  private readonly http = inject(HttpClient);

  private readonly url =
    environment.apiBaseUrl.replace(/\/$/, '') +
    '/api/admin/users';

  // ==========================================
  // GET ALL CUSTOMERS
  // ==========================================

  list() {
    return this.http
      .get<AdminApiResponse<AdminCustomer[]>>(
        this.url,
        {
          params: {
            role: 'CUSTOMER'
          }
        }
      )
      .pipe(
        timeout(20000),
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // GET CUSTOMER DETAILS
  // ==========================================

  getById(id: number) {
    return this.http
      .get<AdminApiResponse<AdminCustomer>>(
        this.url + '/' + id
      )
      .pipe(
        timeout(20000),
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // UPDATE CUSTOMER
  // ==========================================

  update(
    id: number,
    customer: AdminCustomerUpdate
  ) {
    return this.http
      .put<AdminApiResponse<AdminCustomer>>(
        this.url + '/' + id,
        customer
      )
      .pipe(
        timeout(30000),
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // ACTIVATE / DEACTIVATE CUSTOMER
  // ==========================================

  changeStatus(
    id: number,
    active: boolean
  ) {
    return this.http
      .patch<AdminApiResponse<AdminCustomer>>(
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
  // API RESPONSE HANDLING
  // ==========================================

  private unwrap<T>(
    response: AdminApiResponse<T>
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