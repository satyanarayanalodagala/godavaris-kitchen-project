import { CommonModule } from '@angular/common';
import { Component, DestroyRef, HostListener, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink, RouterLinkActive, RouterOutlet, NavigationEnd } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import { ADMIN_NAV } from '../../../core/models/admin.models';
import { AdminService } from '../../../core/services/admin.service';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  selector: 'app-admin-layout', standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './admin-layout.component.html', styleUrl: './admin-layout.component.css'
})
export class AdminLayoutComponent implements OnInit {
  readonly api = inject(AdminService);
  private auth = inject(AuthService);
  private router = inject(Router);
  private destroy = inject(DestroyRef);
  readonly navigation = ADMIN_NAV;
  search = '';
  popup: 'search' | 'alerts' | 'profile' | null = null;
  mobileOpen = false;
  profileError = signal(false);
  get name(): string {
    const p = this.api.profile();
    return [p?.firstName, p?.lastName].filter(Boolean).join(' ') ||
      this.auth.session()?.fullName || 'Administrator';
  }
  get matches() {
    const q = this.search.trim().toLowerCase();
    return q ? this.navigation.filter(n => n.label.toLowerCase().includes(q)) : [];
  }
  get alertCount(): number | null {
    const s = this.api.snapshot();
    return s ? s.pendingOrders + s.pendingReservations : null;
  }
  ngOnInit(): void {
    this.loadProfile();
    this.router.events.pipe(filter(e => e instanceof NavigationEnd), takeUntilDestroyed(this.destroy))
      .subscribe(() => { this.popup = null; this.mobileOpen = false; this.search = ''; });
  }
  loadProfile(): void {
    this.profileError.set(false);
    this.api.getProfile().pipe(takeUntilDestroyed(this.destroy)).subscribe({
      error: () => this.profileError.set(true)
    });
  }
  toggle(which: 'search' | 'alerts' | 'profile'): void {
    this.popup = this.popup === which ? null : which;
  }
  openSearch(): void { this.popup = 'search'; }
  close(): void { this.popup = null; this.mobileOpen = false; }
  @HostListener('document:keydown.escape') onEscape(): void { this.close(); }
  logout(): void {
    this.api.clear();
    this.auth.logout('/portal/login');
  }
}
