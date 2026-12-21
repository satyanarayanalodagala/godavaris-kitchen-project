import { CommonModule } from '@angular/common';

import {
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  signal
} from '@angular/core';

import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';

import { AdminManagersService } from '../../../core/services/admin-managers.service';

import {
  AdminManager,
  CreateManagerRequest,
  UpdateManagerRequest,
  ManagerStatusFilter,
  ManagerSortOption
} from '../../../core/models/admin-managers.models';

@Component({
  selector: 'app-admin-managers',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    RouterLink
  ],
  templateUrl: './admin-managers.component.html',
  styleUrls: ['./admin-managers.component.css']
})
export class AdminManagersComponent implements OnInit {

  private readonly api =
    inject(AdminManagersService);

  private readonly destroy =
    inject(DestroyRef);

  // ==========================================
  // UI STATE
  // ==========================================

  readonly managers = signal<AdminManager[]>([]);

  readonly loading = signal(false);
  readonly loaded = signal(false);
  readonly saving = signal(false);

  readonly sendingEmail = signal(false);

  readonly success = signal('');
  readonly error = signal('');

  private notificationTimer?:
    ReturnType<typeof setTimeout>;

  readonly selectedManager =
    signal<AdminManager | null>(null);

  readonly mode =
    signal<'VIEW' | 'CREATE' | 'EDIT' | null>(null);

  showPassword = false;
  confirmPassword = '';

  form: CreateManagerRequest = {
    fullName: '',
    email: '',
    phone: '',
    password: ''
  };

  // ==========================================
  // FILTERS
  // ==========================================

  readonly query = signal('');

  readonly status =
    signal<ManagerStatusFilter>('ALL');

  readonly sort =
    signal<ManagerSortOption>('NAME_ASC');

  readonly page = signal(0);
  readonly size = signal(15);

  // ==========================================
  // SUMMARY CARDS
  // ==========================================

  readonly totalManagers = computed(
    () => this.managers().length
  );

  readonly activeManagers = computed(
    () => this.managers().filter(
      m => m.active
    ).length
  );

  readonly inactiveManagers = computed(
    () => this.managers().filter(
      m => !m.active
    ).length
  );

  readonly newManagers = computed(() => {

    const now = new Date();

    return this.managers().filter(manager => {

      if (!manager.createdAt) {
        return false;
      }

      const date = new Date(manager.createdAt);

      return (
        date.getMonth() === now.getMonth() &&
        date.getFullYear() === now.getFullYear()
      );
    }).length;
  });

  // ==========================================
  // SEARCH AND SORTING
  // ==========================================

  readonly filtered = computed(() => {

    const query =
      this.query().trim().toLowerCase();

    const status = this.status();
    const sort = this.sort();

    return this.managers()

      .filter(manager => {

        const searchable = [
          manager.fullName,
          manager.email,
          manager.phone,
          String(manager.id)
        ]
          .join(' ')
          .toLowerCase();

        const matchesQuery =
          !query || searchable.includes(query);

        const matchesStatus =
          status === 'ALL' ||
          (
            status === 'ACTIVE' &&
            manager.active
          ) ||
          (
            status === 'INACTIVE' &&
            !manager.active
          );

        return matchesQuery && matchesStatus;
      })

      .sort((a, b) => {

        const dateA =
          Date.parse(a.createdAt || '') || 0;

        const dateB =
          Date.parse(b.createdAt || '') || 0;

        switch (sort) {

          case 'NAME_ASC':
            return (a.fullName || '')
              .localeCompare(b.fullName || '');

          case 'NAME_DESC':
            return (b.fullName || '')
              .localeCompare(a.fullName || '');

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

  readonly visibleManagers = computed(() => {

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

      this.form.password = '';
      this.confirmPassword = '';
    });

    this.refresh();
  }

  // ==========================================
  // LOAD MANAGERS
  // ==========================================

  refresh(): void {

    if (
      this.loading() ||
      this.saving() ||
      this.sendingEmail()
    ) {
      return;
    }

    this.loading.set(true);

    this.api.list()
      .pipe(
        takeUntilDestroyed(this.destroy),
        finalize(() => this.loading.set(false))
      )
      .subscribe({

        next: data => {

          this.managers.set(
            (Array.isArray(data) ? data : [])
              .filter(m => this.isManager(m))
          );

          this.loaded.set(true);
          this.clampPage();

          const current = this.selectedManager();

          if (current) {

            const updated = this.managers().find(
              m => m.id === current.id
            );

            this.selectedManager.set(
              updated || null
            );

            if (!updated) {
              this.mode.set(null);
            }
          }
        },

        error: e => {

          this.loaded.set(false);

          this.notify(
            this.message(
              e,
              'Unable to load managers.'
            ),
            true
          );
        }
      });
  }

  private isManager(manager: AdminManager): boolean {

    return [
      'MANAGER',
      'RESTAURANT_MANAGER'
    ].includes(
      (manager.role || '').toUpperCase()
    );
  }

  // ==========================================
  // FILTER ACTIONS
  // ==========================================

  changeQuery(value: string): void {

    this.query.set(value);
    this.page.set(0);
  }

  selectStatus(
    value: ManagerStatusFilter
  ): void {

    this.status.set(value);
    this.page.set(0);
  }

  changeSort(
    value: ManagerSortOption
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
    this.sort.set('NAME_ASC');
    this.size.set(15);
    this.page.set(0);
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

  trackById(
    index: number,
    manager: AdminManager
  ): number {

    return manager.id;
  }

  initials(name: string): string {

    return (name || 'Manager')
      .trim()
      .split(/\s+/)
      .slice(0, 2)
      .map(part =>
        part.charAt(0).toUpperCase()
      )
      .join('');
  }

  // ==========================================
  // CREATE MANAGER FORM
  // ==========================================

  openCreate(): void {

    if (
      this.loading() ||
      this.saving() ||
      this.sendingEmail()
    ) {
      return;
    }

    this.selectedManager.set(null);

    this.form = {
      fullName: '',
      email: '',
      phone: '',
      password: ''
    };

    this.confirmPassword = '';
    this.showPassword = false;

    this.mode.set('CREATE');

    this.scrollToEditor();
  }

  // ==========================================
  // VIEW MANAGER
  // ==========================================

  viewManager(manager: AdminManager): void {

    if (
      this.loading() ||
      this.saving() ||
      this.sendingEmail()
    ) {
      return;
    }

    this.form.password = '';
    this.confirmPassword = '';

    this.selectedManager.set(manager);
    this.mode.set('VIEW');

    this.scrollToEditor();
  }

  // ==========================================
  // EDIT MANAGER
  // ==========================================

  openEdit(): void {

    const manager = this.selectedManager();

    if (
      !manager ||
      this.saving() ||
      this.sendingEmail() ||
      !this.isManager(manager)
    ) {
      return;
    }

    this.form = {
      fullName: manager.fullName || '',
      email: manager.email || '',
      phone: manager.phone || '',
      password: ''
    };

    this.confirmPassword = '';
    this.showPassword = false;

    this.mode.set('EDIT');
  }

  closeEditor(): void {

    if (
      this.saving() ||
      this.sendingEmail()
    ) {
      return;
    }

    this.mode.set(null);
    this.selectedManager.set(null);
    this.form.password = '';
    this.confirmPassword = '';
    this.showPassword = false;
  }

  cancelForm(): void {

    if (
      this.saving() ||
      this.sendingEmail()
    ) {
      return;
    }

    if (
      this.mode() === 'EDIT' &&
      this.selectedManager()
    ) {

      this.mode.set('VIEW');

    } else {

      this.closeEditor();
    }
  }

  private scrollToEditor(): void {

    requestAnimationFrame(() => {

      document
        .getElementById('manager-editor')
        ?.scrollIntoView({
          block: 'start',
          behavior: 'smooth'
        });
    });
  }

  // ==========================================
  // SAVE MANAGER
  // ==========================================

  saveManager(): void {

    if (
      this.saving() ||
      this.loading() ||
      this.sendingEmail() ||
      !['CREATE', 'EDIT'].includes(
        this.mode() || ''
      )
    ) {
      return;
    }

    const fullName =
      this.form.fullName.trim();

    const email =
      this.form.email.trim();

    // Normalize mobile numbers containing
    // spaces and hyphens.

    const phone =
      this.form.phone
        .trim()
        .replace(/[\s-]/g, '');

    if (
      fullName.length < 2 ||
      fullName.length > 100
    ) {

      this.notify(
        'Enter a valid manager name.',
        true
      );

      return;
    }

    if (
      email.length > 100 ||
      !/^[^\s@]+@[^\s@]+\.[^\s@]+$/
        .test(email)
    ) {

      this.notify(
        'Enter a valid email address.',
        true
      );

      return;
    }

    if (
      phone.length > 15 ||
      !/^\+?[0-9]{7,15}$/.test(phone)
    ) {

      this.notify(
        'Enter a valid mobile number.',
        true
      );

      return;
    }

    if (this.mode() === 'CREATE') {

      if (
        this.form.password.length < 8 ||
        this.form.password.length > 72 ||
        new TextEncoder()
          .encode(this.form.password)
          .length > 72
      ) {

        this.notify(
          'Password must contain at least 8 characters and not exceed 72 UTF-8 bytes.',
          true
        );

        return;
      }

      if (
        this.form.password !==
        this.confirmPassword
      ) {

        this.notify(
          'Passwords do not match.',
          true
        );

        return;
      }

      this.createManager({
        fullName,
        email,
        phone,
        password: this.form.password
      });

    } else {

      const manager = this.selectedManager();

      if (!manager || !this.isManager(manager)) {
        return;
      }

      this.updateManager(
        manager.id,
        {
          fullName,
          email,
          phone
        }
      );
    }
  }

  // ==========================================
  // CREATE MANAGER WITH APPOINTMENT EMAIL
  // ==========================================

  private createManager(
    payload: CreateManagerRequest
  ): void {

    this.saving.set(true);

    this.api.createWithAppointmentEmail(payload)
      .pipe(
        takeUntilDestroyed(this.destroy),
        finalize(() => this.saving.set(false))
      )
      .subscribe({

        next: response => {

          this.saving.set(false);

          const manager = response.data;

          if (manager == null) {

            this.notify(
              'Manager account details could not be retrieved. Refresh the manager list.',
              true
            );

            return;
          }

          this.resetFilters();

          this.updateLocalManager(manager);

          this.selectedManager.set(manager);

          this.form.password = '';
          this.confirmPassword = '';
          this.showPassword = false;

          this.mode.set('VIEW');

          // Preserve the actual backend response.
          // Account creation may succeed even
          // when email delivery fails.

          const responseMessage =
            response.message ||
            'Manager account created successfully.';

          const emailFailed =
            responseMessage
              .toLowerCase()
              .includes('email failed');

          if (emailFailed) {

            this.notify(
              responseMessage,
              true
            );

          } else {

            this.notify(responseMessage);
          }

          this.refresh();
        },

        error: e => {

          this.notify(
            this.message(
              e,
              'Unable to confirm manager creation. Refresh the manager list before retrying.'
            ),
            true
          );
        }
      });
  }

  // ==========================================
  // UPDATE MANAGER API
  // ==========================================

  private updateManager(
    id: number,
    payload: UpdateManagerRequest
  ): void {

    this.saving.set(true);

    this.api.update(id, payload)
      .pipe(
        takeUntilDestroyed(this.destroy),
        finalize(() => this.saving.set(false))
      )
      .subscribe({

        next: manager => {

          this.updateLocalManager(manager);

          this.selectedManager.set(manager);

          this.mode.set('VIEW');

          this.notify(
            'Manager details updated successfully.'
          );
        },

        error: e => {

          this.notify(
            this.message(
              e,
              'Unable to update manager details.'
            ),
            true
          );
        }
      });
  }

  // ==========================================
  // RESEND MANAGER APPOINTMENT EMAIL
  // ==========================================

  resendAppointmentEmail(
    manager: AdminManager
  ): void {

    if (
      this.sendingEmail() ||
      this.saving() ||
      this.loading() ||
      !this.isManager(manager)
    ) {
      return;
    }

    if (!manager.active) {

      this.notify(
        'Activate the manager account before sending the appointment email.',
        true
      );

      return;
    }

    const confirmed = window.confirm(

      'Send the appointment email to ' +
      manager.fullName +
      ' at ' +
      manager.email +
      '? A new password setup link will replace any previous unused link.'

    );

    if (!confirmed) {
      return;
    }

    this.sendingEmail.set(true);

    this.api.resendAppointmentEmail(manager.id)
      .pipe(
        takeUntilDestroyed(this.destroy),
        finalize(() =>
          this.sendingEmail.set(false)
        )
      )
      .subscribe({

        next: message => {

          this.notify(
            message ||
            'Manager appointment email sent successfully.'
          );
        },

        error: e => {

          this.notify(
            this.message(
              e,
              'Unable to send appointment email. Please try again.'
            ),
            true
          );
        }
      });
  }

  // ==========================================
  // ACTIVATE / DEACTIVATE
  // ==========================================

  toggleStatus(manager: AdminManager): void {

    if (
      this.saving() ||
      this.loading() ||
      this.sendingEmail() ||
      !this.loaded() ||
      !this.isManager(manager)
    ) {
      return;
    }

    const active = !manager.active;

    const action =
      active ? 'activate' : 'deactivate';

    if (
      !window.confirm(
        'Are you sure you want to ' +
        action +
        ' the account of ' +
        manager.fullName +
        '?'
      )
    ) {
      return;
    }

    this.saving.set(true);

    this.api.changeStatus(
      manager.id,
      active
    )
      .pipe(
        takeUntilDestroyed(this.destroy),
        finalize(() => this.saving.set(false))
      )
      .subscribe({

        next: updated => {

          this.updateLocalManager(updated);

          if (
            this.selectedManager()?.id ===
            updated.id
          ) {

            this.selectedManager.set(updated);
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
              'Unable to change manager status.'
            ),
            true
          );
        }
      });
  }

  // ==========================================
  // UPDATE LOCAL DATA
  // ==========================================

  private updateLocalManager(
    manager: AdminManager
  ): void {

    if (!this.isManager(manager)) {

      this.managers.update(list =>
        list.filter(m => m.id !== manager.id)
      );

      this.clampPage();
      return;
    }

    this.managers.update(list => {

      const exists = list.some(
        m => m.id === manager.id
      );

      return exists
        ? list.map(m =>
            m.id === manager.id ? manager : m
          )
        : [...list, manager];
    });

    this.clampPage();
  }

  // ==========================================
  // FIVE-SECOND NOTIFICATIONS
  // ==========================================

  notify(
    message: string,
    isError = false
  ): void {

    if (this.notificationTimer) {
      clearTimeout(this.notificationTimer);
    }

    this.success.set('');
    this.error.set('');

    if (isError) {

      this.error.set(message);

    } else {

      this.success.set(message);
    }

    this.notificationTimer = setTimeout(() => {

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

    if (
      typeof e?.error?.message === 'string' &&
      e.error.message.trim()
    ) {

      return e.error.message;
    }

    if (e?.status === 409) {

      return 'A user with these details already exists.';
    }

    if (e?.status === 503) {

      return 'Email service is temporarily unavailable. Please check SMTP configuration.';
    }

    if (e?.name === 'TimeoutError') {

      return 'The request timed out. Refresh the manager list or check email delivery before retrying.';
    }

    if (
      e instanceof Error &&
      e.message
    ) {

      return e.message;
    }

    return fallback;
  }
}