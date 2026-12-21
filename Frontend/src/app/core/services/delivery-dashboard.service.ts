import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { map, timeout } from 'rxjs';
import { environment } from '../../../environments/environment';
import { DeliveryProfile, DeliveryAssignment, DeliveryEarnings, DeliveryRatings, VehicleType } from '../models/delivery-dashboard.models';

interface ApiResponse<T> { success: boolean; message: string; data: T; }

@Injectable({ providedIn: 'root' })
export class DeliveryDashboardService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiBaseUrl.replace(/\/$/, '') + '/api/delivery/partners';
  private unwrap<T>(r: ApiResponse<T>): T {
    if (!r.success || r.data == null) throw new Error(r.message || 'Request failed.');
    return r.data;
  }
  private get<T>(path: string) {
    return this.http.get<ApiResponse<T>>(this.base + path).pipe(timeout(20000), map(r => this.unwrap(r)));
  }
  me() { return this.get<DeliveryProfile>('/me'); }
  assigned(id: number) { return this.get<DeliveryAssignment[]>('/' + id + '/assigned-orders'); }
  history(id: number) { return this.get<DeliveryAssignment[]>('/' + id + '/history'); }
  earnings(id: number) { return this.get<DeliveryEarnings>('/' + id + '/earnings'); }
  ratings(id: number) { return this.get<DeliveryRatings>('/' + id + '/ratings'); }
  availability(id: number, availableForOrders: boolean) {
    return this.http.patch<ApiResponse<DeliveryProfile>>(this.base + '/' + id + '/availability', {availableForOrders})
      .pipe(timeout(20000), map(r => this.unwrap(r)));
  }
  updateVehicle(id: number, vehicleType: VehicleType, vehicleNumber: string) {
    return this.http.put<ApiResponse<DeliveryProfile>>(this.base + '/' + id + '/profile', {vehicleType,vehicleNumber})
      .pipe(timeout(20000), map(r => this.unwrap(r)));
  }
}
