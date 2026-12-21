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

import {
  Subject,
  catchError,
  map,
  of,
  startWith,
  switchMap
} from 'rxjs';

import { AdminOrdersService } from '../../../core/services/admin-orders.service';
import { AdminService } from '../../../core/services/admin.service';

import {
  ORDER_STATUSES,
  OrderDetail,
  OrderFilters,
  OrderFilterStatus,
  OrderPage,
  OrderRow,
  OrderStatus,
  DeliveryPartnerOption,
  DeliveryOptions,
  DeliveryLocation
} from '../../../core/models/admin-orders.models';

import {
  advanceStatus,
  allowedAdminActions,
  isAdvanceOrder,
  canCheckPackedReconciliation,
  canRequestDeliveryOptions,
  canAssignDelivery,
  isValidDeliveryCoordinates,
  isConfirmedDeliveryLocation,
  isValidDeliveryPartner,
  canSubmitDeliveryAssignment,
  deliveryAssignmentMessage
} from '../../../core/models/admin-checkout-flow';

import { environment } from '../../../../environments/environment';

@Component({
  selector: 'app-admin-orders',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    RouterLink
  ],
  templateUrl: './admin-orders.component.html',
  styleUrl: './admin-orders.component.css'
})
export class AdminOrdersComponent implements OnInit {

  private readonly api = inject(AdminOrdersService);
  private readonly dashboard = inject(AdminService);
  private readonly destroy = inject(DestroyRef);

  private readonly reload = new Subject<void>();

  private readonly openDetail =
    new Subject<number | null>();

  private readonly loadPartners =
    new Subject<number | null>();

  readonly statuses = ORDER_STATUSES;

  readonly money = new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2
  });

  // ========================================
  // ORDER STATE
  // ========================================

  readonly pageData = signal<OrderPage | null>(null);

  readonly detail = signal<OrderDetail | null>(null);

  readonly selectedId = signal<number | null>(null);

  readonly loading = signal(true);

  readonly detailLoading = signal(false);

  readonly error = signal('');

  readonly detailError = signal('');

  readonly success = signal('');

  readonly saving = signal(false);

  readonly confirmedAction =
    signal<OrderStatus | null>(null);

  readonly reconcileConfirm = signal(false);

  private successTimer:
    ReturnType<typeof setTimeout> | undefined;

  // ========================================
  // DELIVERY ASSIGNMENT STATE
  // ========================================

  readonly deliveryOptions =
    signal<DeliveryOptions | null>(null);

  readonly deliveryPartners =
    signal<DeliveryPartnerOption[]>([]);

  readonly partnersLoading = signal(false);

  readonly deliveryError = signal('');

  readonly deliverySuccess = signal('');

  readonly assignmentConfirm = signal(false);

  readonly assignmentRefreshRequired = signal(false);

  selectedPartnerId: number | null = null;

  dropLatitude: number | null = null;

  dropLongitude: number | null = null;

  locationConfirmed = false;

  private confirmedLocation: DeliveryLocation | null = null;

  private deliverySuccessTimer:
    ReturnType<typeof setTimeout> | undefined;

  readonly availablePartners = computed(() =>
    this.deliveryPartners()
  );

  readonly deliveryAssignment = computed(() =>
    this.deliveryOptions()?.assignment ?? null
  );

  readonly canRequestDeliveryOptions =
    canRequestDeliveryOptions;

  readonly canAssignDelivery = canAssignDelivery;

  readonly canCheckPackedReconciliation =
    canCheckPackedReconciliation;

  // ========================================
  // FILTERS AND DASHBOARD COUNTS
  // ========================================

  reason = '';

  private readonly images =
    signal(new Map<string, string>());

  filters: OrderFilters = this.defaults();

  private applied: OrderFilters = this.defaults();

  readonly selectedStatus =
    signal<OrderFilterStatus>('');

  readonly totalOrders = computed(() =>
    Object.values(
      this.pageData()?.statusCounts ?? {}
    ).reduce((a, b) => a + b, 0)
  );

  readonly inProgressOrders = computed(() =>
    this.count('CONFIRMED') +
    this.count('PREPARING') +
    this.count('READY') +
    this.count('OUT_FOR_DELIVERY')
  );

  readonly cards = computed(() => [
    {
      title: 'All checkout orders',
      value: this.totalOrders(),
      status: '' as const,
      icon: '▤',
      tone: 'sage'
    },
    {
      title: 'Awaiting payment / confirmation',
      value: this.count('PLACED'),
      status: 'PLACED' as const,
      icon: '◷',
      tone: 'gold'
    },
    {
      title: 'In progress',
      value: this.inProgressOrders(),
      status: 'IN_PROGRESS' as const,
      icon: '♨',
      tone: 'peach'
    },
    {
      title: 'Delivered',
      value: this.count('DELIVERED'),
      status: 'DELIVERED' as const,
      icon: '✓',
      tone: 'sage'
    },
    {
      title: 'Cancelled',
      value: this.count('CANCELLED'),
      status: 'CANCELLED' as const,
      icon: '×',
      tone: 'red'
    }
  ]);

  private defaults(): OrderFilters {

    return {
      search: '',
      status: '',
      startDate: '',
      endDate: '',
      page: 0,
      size: 15,
      sort: 'newest'
    };
  }

  // ========================================
  // INITIALIZATION
  // ========================================

  ngOnInit(): void {

    this.destroy.onDestroy(() => {

      this.clearSuccess();
      this.clearDeliverySuccess();

      this.reload.complete();
      this.openDetail.complete();
      this.loadPartners.complete();
    });

    // LOAD MENU IMAGES

    this.dashboard.getCatalogue()
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe({

        next: items => {

          this.images.set(
            new Map(
              items.map(i => [
                this.key(i.name),
                i.image
              ])
            )
          );
        },

        error: () => {}
      });

    // ========================================
    // LOAD ORDER LIST
    // ========================================

    this.reload.pipe(

      startWith(undefined),

      switchMap(() => {

        this.loading.set(true);
        this.error.set('');
        this.pageData.set(null);

        return this.api.list({
          ...this.applied
        }).pipe(

          map(data => ({
            data,
            error: ''
          })),

          catchError(err => of({
            data: null,
            error: this.message(
              err,
              'Unable to load orders.'
            )
          }))
        );
      }),

      takeUntilDestroyed(this.destroy)

    ).subscribe(result => {

      this.pageData.set(result.data);

      if (result.data) {

        this.applied.page =
          this.filters.page =
          result.data.page;
      }

      this.error.set(result.error);

      this.loading.set(false);
    });

    // ========================================
    // LOAD DELIVERY DETAILS AND PARTNERS
    // ========================================

    this.loadPartners.pipe(

      switchMap(id => {

        this.deliveryPartners.set([]);
        this.deliveryOptions.set(null);
        this.deliveryError.set('');

        this.selectedPartnerId = null;

        this.assignmentConfirm.set(false);

        this.resetDeliveryLocation();

        this.partnersLoading.set(id !== null);

        if (id === null) {

          return of({
            orderId: null,
            data: null,
            error: ''
          });
        }

        return this.api.getDeliveryPartners(id)
          .pipe(

            map(data => ({
              orderId: id,
              data,
              error: ''
            })),

            catchError(err => of({
              orderId: id,
              data: null,
              error: this.message(
                err,
                'Unable to load delivery information.'
              )
            }))
          );
      }),

      takeUntilDestroyed(this.destroy)

    ).subscribe(result => {

      // Ignore a response for a previously selected order.

      if (
        result.orderId !== null &&
        result.orderId !== this.selectedId()
      ) {
        return;
      }

      this.deliveryOptions.set(result.data);

      this.deliveryPartners.set(
        result.data?.availablePartners ?? []
      );

      this.deliveryError.set(result.error);

      this.partnersLoading.set(false);

      // Allow further operations only after a successful
      // delivery-state refresh.

      if (result.data) {
        this.assignmentRefreshRequired.set(false);
      }
    });

    // ========================================
    // LOAD ORDER DETAILS
    // ========================================

    this.openDetail.pipe(

      switchMap(id => {

        this.detail.set(null);

        this.reconcileConfirm.set(false);

        this.detailError.set('');

        this.resetDeliverySelection();

        this.detailLoading.set(id !== null);

        if (id === null) {

          return of({
            data: null,
            error: ''
          });
        }

        return this.api.detail(id).pipe(

          map(data => ({
            data,
            error: ''
          })),

          catchError(err => of({
            data: null,
            error: this.message(
              err,
              'Unable to load order details.'
            )
          }))
        );
      }),

      takeUntilDestroyed(this.destroy)

    ).subscribe(result => {

      this.detail.set(result.data);

      this.detailError.set(result.error);

      this.detailLoading.set(false);

      if (
        result.data &&
        this.canRequestDeliveryOptions(result.data)
      ) {

        this.loadPartners.next(
          result.data.order.id
        );
      }
    });
  }

  // ========================================
  // ORDER FILTERS
  // ========================================

  count(status: OrderStatus): number {

    return this.pageData()
      ?.statusCounts[status] ?? 0;
  }

  applyFilters(): void {

    if (this.saving()) {
      return;
    }

    if (
      this.filters.startDate &&
      this.filters.endDate &&
      this.filters.startDate > this.filters.endDate
    ) {

      this.error.set(
        'Start date must be on or before end date.'
      );

      return;
    }

    this.filters.page = 0;

    this.applied = {
      ...this.filters
    };

    this.selectedStatus.set(this.applied.status);

    this.refresh();

    this.scrollTo('checkout-orders');
  }

  reset(): void {

    if (this.saving()) {
      return;
    }

    this.filters = this.defaults();

    this.applied = this.defaults();

    this.selectedStatus.set('');

    this.refresh();

    this.scrollTo('checkout-orders');
  }

  filterStatus(status: OrderFilterStatus): void {

    if (this.loading() || this.saving()) {
      return;
    }

    this.filters = {
      ...this.applied,
      status,
      page: 0
    };

    this.close();

    this.applyFilters();
  }

  // ========================================
  // ORDER SUCCESS NOTIFICATIONS
  // ========================================

  private clearSuccess(): void {

    if (this.successTimer !== undefined) {

      clearTimeout(this.successTimer);

      this.successTimer = undefined;
    }

    this.success.set('');
  }

  private showSuccess(message: string): void {

    this.clearSuccess();

    this.success.set(message);

    this.successTimer = setTimeout(() => {

      this.success.set('');

      this.successTimer = undefined;

    }, 5000);
  }

  // ========================================
  // DELIVERY SUCCESS NOTIFICATIONS
  // ========================================

  private clearDeliverySuccess(): void {

    if (this.deliverySuccessTimer !== undefined) {

      clearTimeout(this.deliverySuccessTimer);

      this.deliverySuccessTimer = undefined;
    }

    this.deliverySuccess.set('');
  }

  private showDeliverySuccess(message: string): void {

    this.clearDeliverySuccess();

    this.deliverySuccess.set(message);

    this.deliverySuccessTimer = setTimeout(() => {

      this.deliverySuccess.set('');

      this.deliverySuccessTimer = undefined;

    }, 5000);
  }

  // ========================================
  // REFRESH AND PAGINATION
  // ========================================

  refresh(): void {

    this.reload.next();
  }

  refreshOrders(): void {

    if (this.saving()) {
      return;
    }

    this.refresh();

    this.retryDetail();
  }

  changePage(page: number): void {

    const data = this.pageData();

    if (
      this.loading() ||
      this.saving() ||
      !data ||
      page < 0 ||
      page >= data.pages
    ) {
      return;
    }

    this.applied.page =
      this.filters.page = page;

    this.refresh();
  }

  // ========================================
  // OPEN ORDER DETAILS
  // ========================================

  show(row: OrderRow): void {

    if (this.saving()) {
      return;
    }

    this.clearSuccess();

    this.clearDeliverySuccess();

    this.selectedId.set(row.id);

    this.confirmedAction.set(null);

    this.reason = '';

    this.openDetail.next(row.id);

    this.scrollTo('order-detail');
  }

  close(): void {

    if (this.saving()) {
      return;
    }

    this.clearSuccess();

    this.clearDeliverySuccess();

    this.selectedId.set(null);

    this.confirmedAction.set(null);

    this.reason = '';

    this.openDetail.next(null);
  }

  retryDetail(): void {

    const id = this.selectedId();

    if (id !== null && !this.saving()) {

      this.confirmedAction.set(null);

      this.reason = '';

      this.openDetail.next(id);
    }
  }

  // ========================================
  // EXISTING ORDER STATUS ACTIONS
  // ========================================

  prepareAction(status: OrderStatus): void {

    if (
      !this.allowedActions(this.detail()).includes(status) ||
      this.saving() ||
      this.detailLoading()
    ) {
      return;
    }

    this.reconcileConfirm.set(false);

    this.assignmentConfirm.set(false);

    this.confirmedAction.set(status);

    this.reason = '';
  }

  cancelAction(): void {

    if (!this.saving()) {

      this.confirmedAction.set(null);

      this.reason = '';
    }
  }

  saveStatus(): void {

    const d = this.detail();

    const status = this.confirmedAction();

    if (
      !d ||
      !status ||
      this.saving() ||
      !this.allowedActions(d).includes(status) ||
      this.detailLoading()
    ) {
      return;
    }

    if (
      status === 'CANCELLED' &&
      !this.reason.trim()
    ) {

      this.detailError.set(
        'Enter a cancellation reason.'
      );

      return;
    }

    if (this.reason.trim().length > 300) {

      this.detailError.set(
        'Reason must not exceed 300 characters.'
      );

      return;
    }

    this.saving.set(true);

    this.detailError.set('');

    this.clearSuccess();

    this.api.update(d.order.id, {

      expectedStatus: d.order.status,
      status,
      reason: this.reason.trim()

    }).pipe(

      takeUntilDestroyed(this.destroy)

    ).subscribe({

      next: updated => {

        this.detail.set(updated);

        this.saving.set(false);

        this.confirmedAction.set(null);

        this.reason = '';

        this.showSuccess(
          updated.order.number +
          ' updated to ' +
          this.humanize(updated.order.status) +
          '.'
        );

        this.refresh();

        this.refreshDashboard();

        if (this.canRequestDeliveryOptions(updated)) {

          this.loadPartners.next(updated.order.id);

        } else {

          this.resetDeliverySelection();
        }

        this.scrollTo('order-detail');
      },

      error: err => {

        this.saving.set(false);

        this.confirmedAction.set(null);

        this.detailError.set(
          this.message(
            err,
            'Status update not confirmed.'
          ) +
          ' Refresh details before retrying.'
        );

        this.detail.update(value =>
          value
            ? {
                ...value,
                allowedStatuses: []
              }
            : null
        );
      }
    });
  }

  // ========================================
  // KITCHEN RECONCILIATION
  // ========================================

  preparePackedReconciliation(): void {

    if (
      this.saving() ||
      this.detailLoading() ||
      !this.canCheckPackedReconciliation(this.detail())
    ) {
      return;
    }

    this.confirmedAction.set(null);

    this.assignmentConfirm.set(false);

    this.reconcileConfirm.set(true);
  }

  reconcilePackedKitchen(): void {

    const d = this.detail();

    if (
      !d ||
      !this.reconcileConfirm() ||
      this.saving() ||
      this.detailLoading() ||
      !this.canCheckPackedReconciliation(d)
    ) {
      return;
    }

    this.saving.set(true);

    this.detailError.set('');

    this.clearSuccess();

    this.api.reconcilePackedKitchen(
      d.order.id,
      d.order.status
    ).pipe(

      takeUntilDestroyed(this.destroy)

    ).subscribe({

      next: result => {

        this.saving.set(false);

        this.reconcileConfirm.set(false);

        this.showSuccess(
          result.orderNumber +
          ' synchronized to ' +
          this.humanize(result.orderStatus) +
          '.'
        );

        this.refresh();

        this.retryDetail();

        this.refreshDashboard();

        this.scrollTo('order-detail');
      },

      error: err => {

        this.saving.set(false);

        this.reconcileConfirm.set(false);

        this.detail.set(null);

        this.detailError.set(
          this.message(
            err,
            'Reconciliation not confirmed. ' +
            'The server requires a verified advance ' +
            'and a unique PACKED ticket with no delivery assignment.'
          ) +
          ' Refresh details before retrying.'
        );
      }
    });
  }

  // ========================================
  // RESET DELIVERY SELECTION
  // ========================================

  private resetDeliverySelection(): void {

    this.loadPartners.next(null);

    this.selectedPartnerId = null;

    this.assignmentConfirm.set(false);

    this.deliveryOptions.set(null);

    this.deliveryPartners.set([]);

    this.deliveryError.set('');

    this.resetDeliveryLocation();
  }

  private resetDeliveryLocation(): void {

    this.dropLatitude = null;

    this.dropLongitude = null;

    this.locationConfirmed = false;

    this.confirmedLocation = null;
  }

  // ========================================
  // REFRESH AVAILABLE DELIVERY PARTNERS
  // ========================================

  refreshDeliveryPartners(): void {

    const d = this.detail();

    if (
      !d ||
      this.saving() ||
      this.detailLoading() ||
      !this.canRequestDeliveryOptions(d)
    ) {
      return;
    }

    // Refresh the order and its delivery information
    // after an uncertain assignment response.

    if (this.assignmentRefreshRequired()) {

      this.retryDetail();

      return;
    }

    this.loadPartners.next(d.order.id);
  }

  // ========================================
  // SELECT DELIVERY PARTNER
  // ========================================

  selectedPartner(): DeliveryPartnerOption | undefined {

    return this.availablePartners().find(
      partner =>
        partner.id === this.selectedPartnerId
    );
  }

  onPartnerChange(partnerId: number | null): void {

    if (this.saving()) {
      return;
    }

    this.selectedPartnerId = partnerId;

    this.assignmentConfirm.set(false);

    if (!this.assignmentRefreshRequired()) {

      this.deliveryError.set('');
    }
  }

  // ========================================
  // CUSTOMER DELIVERY COORDINATES
  // ========================================

  onLatitudeChange(value: number | null): void {

    if (this.saving()) {
      return;
    }

    this.dropLatitude = value;

    this.invalidateLocationConfirmation();
  }

  onLongitudeChange(value: number | null): void {

    if (this.saving()) {
      return;
    }

    this.dropLongitude = value;

    this.invalidateLocationConfirmation();
  }

  private invalidateLocationConfirmation(): void {

    this.locationConfirmed = false;

    this.confirmedLocation = null;

    this.assignmentConfirm.set(false);

    if (!this.assignmentRefreshRequired()) {

      this.deliveryError.set('');
    }
  }

  validDeliveryCoordinates(): boolean {

    return isValidDeliveryCoordinates(
      this.dropLatitude,
      this.dropLongitude
    );
  }

  // ========================================
  // CONFIRM CUSTOMER DELIVERY LOCATION
  // ========================================

  confirmDeliveryLocation(): void {

    if (
      this.saving() ||
      this.assignmentRefreshRequired()
    ) {
      return;
    }

    const d = this.detail();

    if (!d?.address?.trim()) {

      this.deliveryError.set(
        'Customer delivery address is unavailable.'
      );

      return;
    }

    if (!this.validDeliveryCoordinates()) {

      this.deliveryError.set(
        'Enter valid customer delivery latitude and longitude.'
      );

      this.locationConfirmed = false;

      this.confirmedLocation = null;

      return;
    }

    this.locationConfirmed = true;

    this.confirmedLocation = {

      latitude: this.dropLatitude,

      longitude: this.dropLongitude,

      confirmed: true
    };

    this.assignmentConfirm.set(false);

    this.deliveryError.set('');
  }

  unconfirmDeliveryLocation(): void {

    if (this.saving()) {
      return;
    }

    this.invalidateLocationConfirmation();
  }

  // ========================================
  // CURRENT CUSTOMER LOCATION
  // ========================================

  deliveryLocation(): DeliveryLocation {

    const matchesConfirmedLocation =

      this.confirmedLocation !== null &&

      this.confirmedLocation.latitude ===
        this.dropLatitude &&

      this.confirmedLocation.longitude ===
        this.dropLongitude;

    return {

      latitude: this.dropLatitude,

      longitude: this.dropLongitude,

      confirmed:
        this.locationConfirmed &&
        matchesConfirmedLocation
    };
  }

  isLocationConfirmed(): boolean {

    return isConfirmedDeliveryLocation(
      this.deliveryLocation()
    );
  }

  // ========================================
  // GOOGLE MAPS CUSTOMER ADDRESS SEARCH
  // ========================================

  customerAddressMapUrl(): string {

    const address = this.detail()?.address?.trim();

    if (!address) {
      return '';
    }

    return 'https://www.google.com/maps/search/?api=1&query=' +
      encodeURIComponent(address);
  }

  // ========================================
  // GOOGLE MAPS ENTERED DELIVERY PIN
  // ========================================

  deliveryLocationMapUrl(): string {

    if (!this.validDeliveryCoordinates()) {
      return '';
    }

    const coordinates =
      `${this.dropLatitude},${this.dropLongitude}`;

    return 'https://www.google.com/maps/search/?api=1&query=' +
      encodeURIComponent(coordinates);
  }

  // ========================================
  // DELIVERY INFORMATION MESSAGE
  // ========================================

  deliveryMessage(): string {

    if (this.assignmentRefreshRequired()) {

      return 'Refresh order details to verify the latest delivery assignment before retrying.';
    }

    return deliveryAssignmentMessage(
      this.detail(),
      this.deliveryOptions()
    );
  }

  // ========================================
  // DELIVERY ELIGIBILITY
  // ========================================

  deliveryAssignmentAllowed(): boolean {

    return (

      this.canAssignDelivery(
        this.detail(),
        this.deliveryOptions()
      ) &&

      !this.partnersLoading() &&

      !this.detailLoading() &&

      !this.saving() &&

      !this.assignmentRefreshRequired()

    );
  }

  // ========================================
  // FINAL ASSIGNMENT ELIGIBILITY
  // ========================================

  deliverySubmissionAllowed(): boolean {

    return (

      this.deliveryAssignmentAllowed() &&

      canSubmitDeliveryAssignment(
        this.detail(),
        this.deliveryOptions(),
        this.selectedPartnerId,
        this.deliveryLocation()
      )

    );
  }

  // ========================================
  // PREPARE DELIVERY ASSIGNMENT
  // ========================================

  prepareDeliveryAssignment(): void {

    if (
      this.saving() ||
      this.assignmentRefreshRequired()
    ) {
      return;
    }

    this.deliveryError.set('');

    if (!this.deliveryAssignmentAllowed()) {

      this.deliveryError.set(
        'Delivery assignment is not currently authorized.'
      );

      return;
    }

    if (
      !isValidDeliveryPartner(
        this.selectedPartnerId,
        this.deliveryOptions()
      )
    ) {

      this.deliveryError.set(
        'Please select an available delivery partner.'
      );

      return;
    }

    if (!this.validDeliveryCoordinates()) {

      this.deliveryError.set(
        'Enter valid customer delivery coordinates.'
      );

      return;
    }

    if (!this.isLocationConfirmed()) {

      this.deliveryError.set(
        'Confirm the customer delivery location before assigning the partner.'
      );

      return;
    }

    if (!this.deliverySubmissionAllowed()) {

      this.deliveryError.set(
        'Review delivery details before assignment.'
      );

      return;
    }

    this.confirmedAction.set(null);

    this.reconcileConfirm.set(false);

    this.assignmentConfirm.set(true);

    this.scrollTo('delivery-assignment');
  }

  // ========================================
  // CANCEL DELIVERY ASSIGNMENT CONFIRMATION
  // ========================================

  cancelDeliveryAssignment(): void {

    if (this.saving()) {
      return;
    }

    this.assignmentConfirm.set(false);

    if (!this.assignmentRefreshRequired()) {

      this.deliveryError.set('');
    }
  }

  // ========================================
  // ASSIGN DELIVERY PARTNER
  // ========================================

  assignDeliveryPartner(): void {

    const d = this.detail();

    const partner = this.selectedPartner();

    const location = this.deliveryLocation();

    if (
      !d ||
      !partner ||
      !this.assignmentConfirm() ||
      !this.deliverySubmissionAllowed() ||
      location.latitude === null ||
      location.longitude === null
    ) {
      return;
    }

    this.saving.set(true);

    this.deliveryError.set('');

    this.clearDeliverySuccess();

    this.api.assignDeliveryPartner(

      d.order.id,

      {
        partnerId: partner.id,

        dropLatitude: location.latitude,

        dropLongitude: location.longitude
      }

    ).pipe(

      takeUntilDestroyed(this.destroy)

    ).subscribe({

      next: assignment => {

        this.saving.set(false);

        this.assignmentConfirm.set(false);

        // Backend returns Assignment directly,
        // not a complete OrderDetail object.

        if (
          !assignment ||
          !Number.isInteger(assignment.id) ||
          assignment.id <= 0 ||
          !assignment.code?.trim() ||
          assignment.partnerName !== partner.name ||
          assignment.status !== 'ASSIGNED' ||
          !Number.isFinite(assignment.balanceDue) ||
          assignment.balanceDue !== d.checkoutPayment?.balanceDue
        ) {

          this.handleUncertainAssignment(
            'Assignment response could not be verified.'
          );

          return;
        }

        // Store the assignment in the separate
        // delivery response state.

        this.deliveryOptions.set({

          assignment,

          availablePartners: [],

          assignable: false
        });

        this.deliveryPartners.set([]);

        this.selectedPartnerId = null;

        this.resetDeliveryLocation();

        this.assignmentRefreshRequired.set(false);

        this.showDeliverySuccess(

          'Delivery partner ' +

          assignment.partnerName +

          ' assigned successfully to ' +

          d.order.number +

          '.'
        );

        // Refresh order list and dashboard counters.

        this.refresh();

        this.refreshDashboard();

        // Refresh order details to retrieve the
        // newly created activity history.
        // Do not change READY status manually.

        this.refreshAssignedOrderDetail(d.order.id);

        this.scrollTo('delivery-assignment');
      },

      error: err => {

        this.saving.set(false);

        this.assignmentConfirm.set(false);

        this.handleUncertainAssignment(
          this.message(
            err,
            'Delivery assignment was not confirmed.'
          )
        );
      }
    });
  }

  // ========================================
  // HANDLE UNCERTAIN ASSIGNMENT RESPONSE
  // ========================================

  private handleUncertainAssignment(
    message: string
  ): void {

    this.assignmentConfirm.set(false);

    this.assignmentRefreshRequired.set(true);

    this.deliveryOptions.set(null);

    this.deliveryPartners.set([]);

    this.selectedPartnerId = null;

    this.resetDeliveryLocation();

    this.deliveryError.set(

      message +

      ' Refresh order details before retrying. ' +

      'The server may already have created an assignment.'
    );

    this.refresh();

    this.scrollTo('delivery-assignment');
  }

  // ========================================
  // REFRESH ASSIGNED ORDER DETAILS
  // ========================================

  private refreshAssignedOrderDetail(
    orderId: number
  ): void {

    this.api.detail(orderId).pipe(

      takeUntilDestroyed(this.destroy)

    ).subscribe({

      next: updated => {

        if (this.selectedId() !== orderId) {
          return;
        }

        // Update only the order details.
        // Preserve the separate delivery assignment.

        this.detail.set(updated);

        this.detailError.set('');
      },

      error: () => {

        if (this.selectedId() !== orderId) {
          return;
        }

        this.detailError.set(

          'Delivery assignment was confirmed, but ' +

          'the latest order details could not be loaded. ' +

          'Refresh details to view updated activity history.'
        );
      }
    });
  }

  // ========================================
  // DASHBOARD COUNTS
  // ========================================

  private refreshDashboard(): void {

    this.dashboard.snapshot.set(null);

    const parts = new Intl.DateTimeFormat(

      'en-CA',

      {
        timeZone: 'Asia/Kolkata',

        year: 'numeric',

        month: '2-digit',

        day: '2-digit'
      }

    ).formatToParts(new Date());

    const p = (type: string) =>

      parts.find(a => a.type === type)?.value ?? '';

    const end =

      p('year') + '-' +

      p('month') + '-' +

      p('day');

    const from = new Date(
      end + 'T00:00:00Z'
    );

    from.setUTCDate(
      from.getUTCDate() - 29
    );

    this.dashboard.getDashboard(

      from.toISOString().slice(0, 10),

      end

    ).pipe(

      takeUntilDestroyed(this.destroy)

    ).subscribe({

      error: () => {}
    });
  }

  // ========================================
  // SCROLL TO ACTION
  // ========================================

  private scrollTo(id: string): void {

    requestAnimationFrame(() => {

      const panel = document.getElementById(id);

      panel?.focus({

        preventScroll: true
      });

      panel?.scrollIntoView({

        block: 'start',

        behavior: 'auto'
      });
    });
  }

  // ========================================
  // DISPLAY HELPERS
  // ========================================

  humanize(value: string): string {

    return value

      .toLowerCase()

      .replace(/_/g, ' ')

      .replace(/\b\w/g, c => c.toUpperCase());
  }

  actionLabel(status: OrderStatus): string {

    const actions: Partial<
      Record<OrderStatus, string>
    > = {

      CONFIRMED: 'Confirm order',

      PREPARING: 'Start preparing',

      READY: 'Mark ready',

      OUT_FOR_DELIVERY: 'Dispatch order',

      DELIVERED: 'Mark delivered',

      CANCELLED: 'Cancel order'
    };

    return actions[status] ??
      this.humanize(status);
  }

  formatMoney(
    value: number | null | undefined
  ): string {

    return value == null ||
      !Number.isFinite(value)

      ? '—'

      : this.money.format(value);
  }

  isAdvanceOrder = isAdvanceOrder;

  advanceStatus = advanceStatus;

  allowedActions = allowedAdminActions;

  // ========================================
  // PAYMENT DISPLAY
  // ========================================

  verifiedAdvancePaid(d: OrderDetail): number | null {
    const p = d.checkoutPayment;
    if (!p || p.paymentStatus === 'RECONCILIATION_REQUIRED') {
      return null;
    }
    if (!p.advanceVerified) {
      return null;
    }
    const required = p.requiredAdvanceAmount;
    const paid = p.amountPaid;
    if (typeof required !== 'number' || typeof paid !== 'number' ||
        !Number.isFinite(required) || !Number.isFinite(paid) ||
        required < 0 || paid < required) {
      return null;
    }
    return required;
  }

  isFullyPaid(d: OrderDetail): boolean {
    const p = d.checkoutPayment;
    return !!p && p.paymentStatus === 'CAPTURED' &&
      p.balanceDue === 0 && p.amountPaid === d.order.total;
  }

  paymentDisplayNotice(d: OrderDetail): string {
    if (this.isFullyPaid(d)) {
      return 'Payment completed. Order fully paid. No outstanding balance.';
    }
    return d.paymentNotice || '';
  }

  paymentMethodLabel(row: OrderRow): string {

    return isAdvanceOrder(row.paymentMethod)

      ? '50% online advance + COD'

      : this.humanize(row.paymentMethod);
  }

  paymentLabel(row: OrderRow): string {

    if (isAdvanceOrder(row.paymentMethod)) {

      return 'View advance payment details';
    }

    return row.paymentMethod === 'CASH_ON_DELIVERY'

      ? 'Collection not verified'

      : 'Payment not verified';
  }

  // ========================================
  // MENU ITEM IMAGES
  // ========================================

  image(
    name: string,
    url: string | null
  ): string {

    const local = this.images().get(
      this.key(name)
    );

    if (
      local &&
      /^\/?assets\//.test(local)
    ) {

      return local;
    }

    if (
      url &&
      /^\/?assets\//.test(url)
    ) {

      return url;
    }

    if (url?.startsWith('/uploads/')) {

      return environment.apiBaseUrl + url;
    }

    if (
      url?.startsWith(
        environment.apiBaseUrl + '/uploads/'
      )
    ) {

      return url;
    }

    return '';
  }

  hideBroken(event: Event): void {

    (
      event.target as HTMLImageElement
    ).style.display = 'none';
  }

  private key(name: string): string {

    return name

      .toLowerCase()

      .replace(/[^a-z0-9]/g, '');
  }

  // ========================================
  // ERROR MESSAGE HANDLING
  // ========================================

  private message(
    error: any,
    fallback: string
  ): string {

    if (
      error?.status === 401 ||
      error?.status === 403
    ) {

      return 'Administrator authentication or authorization is required.';
    }

    if (error?.status === 404) {

      return 'Order or API not found. Verify that the required backend controller is running.';
    }

    if (
      [400, 409].includes(error?.status)
    ) {

      if (
        typeof error?.error?.message === 'string'
      ) {

        return error.error.message;
      }

      if (
        typeof error?.error?.detail === 'string'
      ) {

        return error.error.detail;
      }
    }

    if (error?.name === 'TimeoutError') {

      return 'The server response timed out. Refresh details before retrying.';
    }

    if (error?.status === 0) {

      return 'Unable to connect to the backend server.';
    }

    return fallback +
      ' Check the backend connection.';
  }
}