import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map, tap, timeout } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AdminProfile, AdminSnapshot } from '../models/admin.models';

@Injectable({ providedIn: 'root' })
export class AdminService {
  private http = inject(HttpClient);
  private base = environment.apiBaseUrl.replace(/\/$/, '');
  readonly snapshot = signal<AdminSnapshot | null>(null);
  readonly profile = signal<AdminProfile | null>(null);

  getProfile(): Observable<AdminProfile> {
    return this.http.get<AdminProfile>(this.base + '/api/admin/profile').pipe(
      timeout(15000), tap(p => this.profile.set(p))
    );
  }
  getDashboard(startDate: string, endDate: string): Observable<AdminSnapshot> {
    return this.http.get<AdminSnapshot>(this.base + '/api/admin/dashboard', {
      params: { startDate, endDate }
    }).pipe(timeout(20000), tap(s => this.snapshot.set(s)));
  }
  getCatalogue(): Observable<Array<{name: string; image: string}>> {
    return this.http.get<Array<{name: string; image: string}>>('assets/menu.json').pipe(
      timeout(10000), map(items => Array.isArray(items) ? items : [])
    );
  }
  clear(): void { this.snapshot.set(null); this.profile.set(null); }
}
