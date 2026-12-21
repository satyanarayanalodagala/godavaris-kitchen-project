import { CommonModule } from '@angular/common';

import {
  Component,
  DestroyRef,
  OnInit,
  inject,
  signal,
  computed
} from '@angular/core';

import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';

import { AdminCustomersService } from '../../../core/services/admin-customers.service';

import {
  AdminCustomer,
  AdminCustomerUpdate,
  CustomerStatusFilter,
  CustomerSortOption
} from '../../../core/models/admin-customers.models';

@Component({
  selector: 'app-admin-customers',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    RouterLink
  ],
  templateUrl: './admin-customers.component.html',
  styleUrls: ['./admin-customers.component.css']
})
export class AdminCustomersComponent implements OnInit {

  private readonly api = inject(AdminCustomersService);
  private readonly destroy = inject(DestroyRef);

  // ==========================================
  // CUSTOMER DATA AND UI STATE
  // ==========================================

  readonly customers = signal<AdminCustomer[]>([]);

  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly loaded = signal(false);

  readonly success = signal('');
  readonly error = signal('');

  private notificationTimer?: ReturnType<typeof setTimeout>;

  readonly selectedCustomer =
    signal<AdminCustomer | null>(null);

  readonly editMode = signal(false);

  form: AdminCustomerUpdate = {
    fullName: '',
    email: '',
    phone: ''
  };

  // ==========================================
  // FILTERS
  // ==========================================

  readonly query = signal('');

  readonly status =
    signal<CustomerStatusFilter>('ALL');

  readonly sort =
    signal<CustomerSortOption>('NEWEST');

  readonly page = signal(0);
  readonly size = signal(15);

  // ==========================================
  // SUMMARY CARDS
  // ==========================================

  readonly totalCustomers = computed(
    () => this.customers().length
  );

  readonly activeCustomers = computed(
    () => this.customers().filter(
      c => c.active === true
    ).length
  );

  readonly inactiveCustomers = computed(
    () => this.customers().filter(
      c => c.active === false
    ).length
  );

  readonly newCustomers = computed(() => {

    const now = new Date();

    return this.customers().filter(c => {

      if (!c.createdAt) {
        return false;
      }

      const date = new Date(c.createdAt);

      return (
        date.getMonth() === now.getMonth() &&
        date.getFullYear() === now.getFullYear()
      );
    }).length;
  });

  // ==========================================
  // SEARCH, STATUS FILTER AND SORTING
  // ==========================================

  readonly filtered = computed(() => {

    const query =
      this.query().trim().toLowerCase();

    const status = this.status();
    const sort = this.sort();

    return this.customers()

      .filter(c => {

        const searchable = [
          c.fullName,
          c.email,
          c.phone,
          String(c.id)
        ]
          .join(' ')
          .toLowerCase();

        const matchesQuery =
          !query || searchable.includes(query);

        const matchesStatus =
          status === 'ALL' ||
          (status === 'ACTIVE' && c.active) ||
          (status === 'INACTIVE' && !c.active);

        return matchesQuery && matchesStatus;
      })

      .sort((a, b) => {

        const nameA = a.fullName || '';
        const nameB = b.fullName || '';

        const dateA =
          Date.parse(a.createdAt || '') || 0;

        const dateB =
          Date.parse(b.createdAt || '') || 0;

        switch (sort) {

          case 'NAME_ASC':
            return nameA.localeCompare(nameB);

          case 'NAME_DESC':
            return nameB.localeCompare(nameA);

          case 'OLDEST':
            return dateA - dateB;

          default:
            return dateB - dateA;
        }
      });
  });

  // ==========================================
  // PAGINATION
  // ==========================================

  readonly pages = computed(() =>
    Math.max(
      1,
      Math.ceil(
        this.filtered().length / this.size()
      )
    )
  );

  readonly visibleCustomers = computed(() => {

    const start =
      this.page() * this.size();

    return this.filtered().slice(
      start,
      start + this.size()
    );
  });

  readonly firstRow = computed(() =>
    this.filtered().length
      ? this.page() * this.size() + 1
      : 0
  );

  readonly lastRow = computed(() =>
    Math.min(
      (this.page() + 1) * this.size(),
      this.filtered().length
    )
  );

  // ==========================================
  // INITIALIZATION
  // ==========================================

  ngOnInit(): void {

    this.destroy.onDestroy(() => {

      if (this.notificationTimer) {
        clearTimeout(this.notificationTimer);
      }
    });

    this.refresh();
  }

  // ==========================================
  // LOAD ALL CUSTOMERS
  // ==========================================

  refresh(): void {

    if (this.loading() || this.saving()) {
      return;
    }

    this.loading.set(true);

    this.api.list()
      .pipe(
        takeUntilDestroyed(this.destroy),

        finalize(() =>
          this.loading.set(false)
        )
      )
      .subscribe({

        next: data => {

          this.customers.set(
            (Array.isArray(data) ? data : [])
              .filter(c =>
                c.role === 'CUSTOMER'
              )
          );

          this.loaded.set(true);

          this.clampPage();
        },

        error: e => {

          this.loaded.set(false);

          this.notify(
            this.message(
              e,
              'Unable to load customers.'
            ),
            true
          );
        }
      });
  }

  // ==========================================
  // FILTER ACTIONS
  // ==========================================

  changeQuery(value: string): void {

    this.query.set(value);
    this.page.set(0);
  }

  selectStatus(
    value: CustomerStatusFilter
  ): void {

    this.status.set(value);
    this.page.set(0);
  }

  changeSort(
    value: CustomerSortOption
  ): void {

    this.sort.set(value);
    this.page.set(0);
  }

  changeSize(value: number): void {

    this.size.set(Number(value));
    this.page.set(0);
  }

  resetFilters(): void {

    this.query.set('');
    this.status.set('ALL');
    this.sort.set('NEWEST');
    this.page.set(0);
    this.size.set(15);
  }

  previousPage(): void {

    if (this.page() > 0) {
      this.page.update(p => p - 1);
    }
  }

  nextPage(): void {

    if (this.page() < this.pages() - 1) {
      this.page.update(p => p + 1);
    }
  }

  private clampPage(): void {

    this.page.set(
      Math.min(
        this.page(),
        this.pages() - 1
      )
    );
  }

  // ==========================================
  // CUSTOMER INITIALS
  // ==========================================

  initials(name: string): string {

    return (name || 'Customer')
      .trim()
      .split(/\s+/)
      .slice(0, 2)
      .map(part =>
        part.charAt(0).toUpperCase()
      )
      .join('');
  }

  trackById(
    index: number,
    customer: AdminCustomer
  ): number {

    return customer.id;
  }

  // ==========================================
  // VIEW CUSTOMER DETAILS
  // ==========================================

  viewCustomer(customer: AdminCustomer): void {

    if (this.loading() || this.saving()) {
      return;
    }

    this.selectedCustomer.set(customer);
    this.editMode.set(false);

    requestAnimationFrame(() => {

      document
        .getElementById('customer-details')
        ?.scrollIntoView({
          behavior: 'smooth',
          block: 'start'
        });
    });
  }

  closeDetails(): void {

    if (this.saving()) {
      return;
    }

    this.selectedCustomer.set(null);
    this.editMode.set(false);
  }

  // ==========================================
  // EDIT CUSTOMER PROFILE
  // ==========================================

  editCustomer(): void {

    const customer =
      this.selectedCustomer();

    if (!customer || this.saving()) {
      return;
    }

    this.form = {
      fullName: customer.fullName || '',
      email: customer.email || '',
      phone: customer.phone || ''
    };

    this.editMode.set(true);
  }

  cancelEdit(): void {

    if (!this.saving()) {
      this.editMode.set(false);
    }
  }

  saveCustomer(): void {

    const customer =
      this.selectedCustomer();

    if (
      !customer ||
      customer.role !== 'CUSTOMER' ||
      this.saving()
    ) {
      return;
    }

    const payload: AdminCustomerUpdate = {

      fullName: this.form.fullName.trim(),
      email: this.form.email.trim(),
      phone: this.form.phone.trim()
    };

    if (
      payload.fullName.length < 2 ||
      payload.fullName.length > 100
    ) {

      this.notify(
        'Enter a valid customer name.',
        true
      );

      return;
    }

    if (
      !/^[^\s@]+@[^\s@]+\.[^\s@]+$/
        .test(payload.email)
    ) {

      this.notify(
        'Enter a valid email address.',
        true
      );

      return;
    }

    if (
      !payload.phone ||
      payload.phone.length > 15 ||
      !/^\+?[0-9]{7,15}$/.test(payload.phone)
    ) {

      this.notify(
        'Enter a valid mobile number.',
        true
      );

      return;
    }

    this.saving.set(true);

    this.api.update(
      customer.id,
      payload
    )
      .pipe(
        takeUntilDestroyed(this.destroy),

        finalize(() =>
          this.saving.set(false)
        )
      )
      .subscribe({

        next: updated => {

          this.updateLocalCustomer(updated);

          this.selectedCustomer.set(updated);

          this.editMode.set(false);

          this.notify(
            'Customer details updated successfully.'
          );
        },

        error: e => {

          this.notify(
            this.message(
              e,
              'Unable to update customer details.'
            ),
            true
          );
        }
      });
  }

  // ==========================================
  // ACTIVATE / DEACTIVATE CUSTOMER
  // ==========================================

  toggleStatus(customer: AdminCustomer): void {

    if (
      this.loading() ||
      this.saving() ||
      !this.loaded() ||
      customer.role !== 'CUSTOMER'
    ) {
      return;
    }

    const active = !customer.active;

    const action =
      active ? 'activate' : 'deactivate';

    const confirmed = window.confirm(
      'Are you sure you want to ' +
      action +
      ' the account of ' +
      customer.fullName +
      '?'
    );

    if (!confirmed) {
      return;
    }

    this.saving.set(true);

    this.api.changeStatus(
      customer.id,
      active
    )
      .pipe(
        takeUntilDestroyed(this.destroy),

        finalize(() =>
          this.saving.set(false)
        )
      )
      .subscribe({

        next: updated => {

          this.updateLocalCustomer(updated);

          if (
            this.selectedCustomer()?.id ===
            updated.id
          ) {

            this.selectedCustomer.set(updated);
          }

          this.notify(
            updated.fullName +
            (
              updated.active
                ? ' activated successfully.'
                : ' deactivated successfully.'
            )
          );
        },

        error: e => {

          this.notify(
            this.message(
              e,
              'Unable to update customer status.'
            ),
            true
          );
        }
      });
  }

  // ==========================================
  // UPDATE CUSTOMER LIST
  // ==========================================

  private updateLocalCustomer(
    updated: AdminCustomer
  ): void {

    this.customers.update(list =>

      list.map(c =>
        c.id === updated.id
          ? updated
          : c
      )
    );

    this.clampPage();
  }

  // ==========================================
  // NOTIFICATIONS — 5 SECONDS
  // ==========================================

  notify(
    message: string,
    isError = false
  ): void {

    if (this.notificationTimer) {

      clearTimeout(
        this.notificationTimer
      );
    }

    this.success.set('');
    this.error.set('');

    if (isError) {

      this.error.set(message);

    } else {

      this.success.set(message);
    }

    this.notificationTimer =
      setTimeout(() => {

        this.success.set('');
        this.error.set('');

      }, 5000);
  }

  // ==========================================
  // ERROR HANDLING
  // ==========================================

  private message(
    e: any,
    fallback: string
  ): string {

    if (
      e?.status === 401 ||
      e?.status === 403
    ) {

      return 'Administrator authentication required.';
    }

    return typeof e?.error?.message === 'string'
      ? e.error.message
      : fallback;
  }
}