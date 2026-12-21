import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { map, timeout } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AdminDeliveryPartner, DeliveryPartnerResponse, DeliveryPartnerCreate, DeliveryPartnerUpdate } from '../models/admin-delivery-partners.models';

@Injectable({ providedIn: 'root' })
export class AdminDeliveryPartnersService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiBaseUrl.replace(/\/$/, '') + '/api/admin';
  private readonly url = this.base + '/delivery-partners';
  list() {
    return this.http.get<DeliveryPartnerResponse<AdminDeliveryPartner[]>>(this.url)
      .pipe(timeout(20000), map(r => this.unwrap(r)));
  }
  create(body: DeliveryPartnerCreate) {
    return this.http.post<DeliveryPartnerResponse<AdminDeliveryPartner>>(this.url, body)
      .pipe(timeout(60000), map(r => ({partner: this.unwrap(r), message: r.message})));
  }
  resendAppointmentEmail(id: number) {
    return this.http.post<DeliveryPartnerResponse<null>>(this.url + "/" + id + "/resend-appointment-email", null)
      .pipe(timeout(60000), map(r => {
        if (!r.success) throw new Error(r.message || "Unable to send appointment email.");
        return r.message;
      }));
  }
  getById(id: number) {
    return this.http.get<DeliveryPartnerResponse<AdminDeliveryPartner>>(this.base + '/users/' + id)
      .pipe(timeout(20000), map(r => this.unwrap(r)));
  }
  update(id: number, body: DeliveryPartnerUpdate) {
    return this.http.put<DeliveryPartnerResponse<AdminDeliveryPartner>>(this.base + '/users/' + id, body)
      .pipe(timeout(30000), map(r => this.unwrap(r)));
  }
  changeStatus(id: number, active: boolean) {
    return this.http.patch<DeliveryPartnerResponse<AdminDeliveryPartner>>(this.url + '/' + id + '/status', null, {params: {active: String(active)}})
      .pipe(timeout(30000), map(r => this.unwrap(r)));
  }
  private unwrap<T>(r: DeliveryPartnerResponse<T>): T {
    if (!r.success || r.data == null) throw new Error(r.message || 'Request failed.');
    return r.data;
  }
}
