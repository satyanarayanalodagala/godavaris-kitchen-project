import { Injectable, inject } from '@angular/core';

import {
  HttpClient,
  HttpParams
} from '@angular/common/http';

import { timeout } from 'rxjs';

import { environment } from '../../../environments/environment';

import {
  OrderDetail,
  OrderFilters,
  OrderPage,
  OrderStatus,
  StatusUpdate,
  DeliveryOptions,
  DeliveryAssignmentRequest,
  DeliveryAssignmentView,
  PackedKitchenReconciliation
} from '../models/admin-orders.models';

@Injectable({
  providedIn: 'root'
})
export class AdminOrdersService {

  private readonly http = inject(HttpClient);

  private readonly url =
    environment.apiBaseUrl.replace(/\/$/, '') +
    '/api/admin/checkout-orders';

  private readonly requestTimeout = 20000;

  // ========================================
  // GET ALL CHECKOUT ORDERS
  // ========================================

  list(filters: OrderFilters) {

    let params = new HttpParams()
      .set('search', filters.search.trim())
      .set('page', filters.page)
      .set('size', filters.size)
      .set('sort', filters.sort);

    if (filters.status) {
      params = params.set('status', filters.status);
    }

    if (filters.startDate) {
      params = params.set('startDate', filters.startDate);
    }

    if (filters.endDate) {
      params = params.set('endDate', filters.endDate);
    }

    return this.http
      .get<OrderPage>(this.url, { params })
      .pipe(timeout(this.requestTimeout));
  }

  // ========================================
  // GET COMPLETE ORDER DETAILS
  // ========================================

  detail(id: number) {

    return this.http
      .get<OrderDetail>(`${this.url}/${id}`)
      .pipe(timeout(this.requestTimeout));
  }

  // ========================================
  // RECONCILE PACKED KITCHEN TICKET
  // ========================================

  reconcilePackedKitchen(
    id: number,
    expectedStatus: OrderStatus
  ) {

    return this.http
      .post<PackedKitchenReconciliation>(
        `${this.url}/${id}/reconcile-packed-kitchen`,
        { expectedStatus }
      )
      .pipe(timeout(this.requestTimeout));
  }

  // ========================================
  // UPDATE ORDER STATUS
  // ========================================

  update(
    id: number,
    body: StatusUpdate
  ) {

    return this.http
      .patch<OrderDetail>(
        `${this.url}/${id}/status`,
        body
      )
      .pipe(timeout(this.requestTimeout));
  }

  // ========================================
  // GET DELIVERY DETAILS AND PARTNERS
  // ========================================

  getDeliveryPartners(id: number) {

    return this.http
      .get<DeliveryOptions>(
        `${this.url}/${id}/delivery`
      )
      .pipe(timeout(this.requestTimeout));
  }

  // ========================================
  // ASSIGN DELIVERY PARTNER
  // ========================================

  assignDeliveryPartner(
    id: number,
    body: DeliveryAssignmentRequest
  ) {

    const request: DeliveryAssignmentRequest = {
      partnerId: body.partnerId,
      dropLatitude: body.dropLatitude,
      dropLongitude: body.dropLongitude
    };

    return this.http
      .post<DeliveryAssignmentView>(
        `${this.url}/${id}/delivery`,
        request
      )
      .pipe(timeout(this.requestTimeout));
  }
}