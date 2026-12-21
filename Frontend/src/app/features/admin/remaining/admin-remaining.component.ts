import {
  Component,
  OnInit,
  OnDestroy,
  ChangeDetectorRef,
  inject
} from '@angular/core';

import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { ActivatedRoute } from '@angular/router';
import { firstValueFrom } from 'rxjs';

import { canRunKitchenAction, isCheckoutTicket } from '../../../core/models/admin-checkout-flow';

import { environment } from '../../../../environments/environment';

import {
  PAGES,
  Section,
  Action
} from './admin-remaining.config';

@Component({
  selector: 'app-admin-remaining',
  standalone: true,

  imports: [
    CommonModule,
    FormsModule
  ],

  templateUrl: './admin-remaining.component.html',
  styleUrls: ['./admin-remaining.component.css']
})

export class AdminRemainingComponent
  implements OnInit, OnDestroy {

  // ==========================================
  // SERVICES
  // ==========================================

  private http = inject(HttpClient);

  private route = inject(ActivatedRoute);

  private cd = inject(ChangeDetectorRef);

  private base =
    environment.apiBaseUrl.replace(/\/$/, '') + '/api';

  // ==========================================
  // PAGE AND SECTION
  // ==========================================

  page = PAGES[7];

  section = this.page.sections[0];

  rows: any[] = [];

  summary: any = null;

  selected: any = null;

  // Customer payment history: distinguish not loaded, empty and failed.
  loadedCustomerId: number | null = null;
  customerHistoryError = '';

  get isCustomerTransactions(): boolean {
    return this.page === PAGES[8] &&
      this.section.title === 'Customer transactions';
  }

  get isPaymentTransactions(): boolean {
    return this.page === PAGES[8] &&
      (this.section.title === 'All transactions' ||
       this.isCustomerTransactions);
  }

  get isPaymentReconciliation(): boolean {
    return this.page === PAGES[8] &&
      this.section.title === 'Payment reconciliation';
  }

  // Revenue and sales reports share the same backend response structure.
  get isRevenueSalesReport(): boolean {
    return this.page === PAGES[9] &&
      ['Revenue', 'Daily sales', 'Weekly sales', 'Monthly sales']
        .includes(this.section.title);
  }

  get isAnalyticsReport(): boolean {
    return this.page === PAGES[9];
  }

  get isKitchen(): boolean {
    return this.page === PAGES[10];
  }

  get isDiningOrders(): boolean {
    return this.isKitchen && this.section.title === 'Dining Orders';
  }

  get analyticsBody(): any {
    if (!this.isAnalyticsReport) return null;
    const keys: Record<string, string> = {
      Customers: 'customerAnalytics', Orders: 'ordersReport',
      Reservations: 'reservationReport', Deliveries: 'deliveryReport'
    };
    return this.summary?.[keys[this.section.title]] ?? null;
  }

  get usesStructuredSummary(): boolean {
    return this.isKitchen || (this.isAnalyticsReport && !this.isRevenueSalesReport);
  }

  get showStatusFilter(): boolean {
    return this.isAnalyticsReport || this.isKitchen
      ? !!this.section.columns?.includes('status')
      : this.isCustomerDirectory || !this.isRevenueSalesReport;
  }

  get reportExportReady(): boolean {
    return !!this.summary && !!this.formatDate(this.summary.startDate).match(/^\d{4}-\d{2}-\d{2}$/)
      && !!this.formatDate(this.summary.endDate).match(/^\d{4}-\d{2}-\d{2}$/);
  }

  isLoadedReportExport(a: Action | null): boolean {
    return !!a?.download && (this.isAnalyticsReport || this.isPaymentReconciliation);
  }

  get analyticsCards(): { label: string; value: string }[] {
    const r = this.analyticsBody;
    if (!r) return [];
    const fields: Record<string, [string, string][]> = {
      Customers: [['uniqueCustomers', 'Unique customers'], ['repeatCustomerCount', 'Repeat customers'],
        ['oneTimeCustomerCount', 'One-time customers'], ['repeatCustomerRatePercent', 'Repeat customer rate']],
      Orders: [['totalOrders', 'Total orders'], ['totalOrderValue', 'Total order value']],
      Reservations: [['totalReservations', 'Total reservations'], ['totalGuests', 'Total guests'],
        ['averagePartySize', 'Average party size']],
      Deliveries: [['totalDeliveries', 'Total deliveries'], ['totalOrderSubtotal', 'Order subtotal'],
        ['totalDeliveryFees', 'Delivery fees'], ['averageDeliveryDistanceKm', 'Average distance']]
    };
    return (fields[this.section.title] || []).map(([key, label]) => ({label, value: this.value(r[key], key)}));
  }

  get kitchenMetrics(): [string, any][] {
    if (!this.isKitchen || !this.summary) return [];
    const hidden = new Set(['stationLoadBreakdown', 'breakdownByOrderType', 'breakdownByStation',
      'chefCompletedOrders', 'stationAveragePrepMinutes', 'activeQueuePreview', 'orderedActiveQueue',
      ...(this.section.cards || []).map(c => c.key)]);
    return this.entries(this.summary).filter(([key, val]) => !hidden.has(key) && typeof val !== 'object');
  }

  get kitchenBreakdowns(): { title: string; entries: [string, any][]; key: string; empty: string }[] {
    if (!this.isKitchen || !this.summary) return [];
    const definitions = [
      ['stationLoadBreakdown', 'Station load', 'count', 'No station activity recorded.'],
      ['breakdownByOrderType', 'Orders by type', 'count', 'No order data available.'],
      ['breakdownByStation', 'Orders by station', 'count', 'No station activity recorded.'],
      ['chefCompletedOrders', 'Completed orders by chef', 'count', 'No completed orders recorded.'],
      ['stationAveragePrepMinutes', 'Average preparation by station', 'averagePrepMinutes', 'No preparation data available.']
    ];
    return definitions.filter(([key]) => Object.prototype.hasOwnProperty.call(this.summary, key))
      .map(([key, title, valueKey, empty]) => ({title, entries: this.entries(this.summary[key]), key: valueKey, empty}));
  }

  get structuredTableHeading(): string {
    return ({Customers: 'Top repeat customers', Orders: 'Order status breakdown',
      Reservations: 'Reservation status breakdown', Deliveries: 'Delivery status breakdown',
      'Queue overview': 'Active kitchen queue'} as Record<string, string>)[this.section.title] || '';
  }

  private rowsForSection(raw: any, s: Section): any[] {
    if (s.listKey) {
      const list = s.listKey.split('.').reduce((obj, key) => obj?.[key], raw);
      return Array.isArray(list) ? list : [];
    }
    if (this.isAnalyticsReport && this.analyticsBody?.countByStatus) {
      return Object.entries(this.analyticsBody.countByStatus).map(([status, count]) =>
        s.title === 'Orders' ? {status, orderCount: count, revenue: this.analyticsBody.revenueByStatus?.[status] ?? null}
          : {status, count});
    }
    return [];
  }

  get revenueSummary(): any {
    return this.isRevenueSalesReport
      ? this.summary?.revenueSummary ?? null
      : null;
  }

  get reportResultId(): string | null {
    return this.isPaymentReconciliation ? 'payment-reconciliation-results'
      : this.isRevenueSalesReport ? 'revenue-sales-results' : null;
  }

  get reconciliationReport(): any {
    return this.isPaymentReconciliation
      ? this.summary?.paymentReport ?? null
      : null;
  }

  get reconciliationStatuses(): [string, any][] {
    return this.entries(this.reconciliationReport?.countByStatus);
  }

  get reconciliationModes(): [string, any][] {
    return this.entries(this.reconciliationReport?.amountByPaymentMode);
  }

  get isCustomerDirectory(): boolean {
    return this.page === PAGES[8] &&
      this.section.title === 'Customer directory';
  }

  get customerHistoryNotice(): string {
    if (this.customerHistoryError) {
      return this.customerHistoryError;
    }
    if (this.loadedCustomerId === null) {
      return 'Enter a Customer ID above and click Load customer transactions.';
    }
    const count = this.rows.length;
    return 'Customer #' + this.loadedCustomerId + ': ' + count +
      (count === 1 ? ' transaction loaded.' : ' transactions loaded.') +
      (Number(this.params['customerId']) !== this.loadedCustomerId
        ? ' Click Load customer transactions to view the newly entered customer.'
        : '');
  }

  // ==========================================
  // SEARCH, FILTER AND PAGINATION
  // ==========================================

  search = '';

  filter = '';

  pageNo = 1;

  busy = false;

  // ==========================================
  // NOTIFICATIONS
  // ==========================================

  message = '';

  error = false;

  timer?: ReturnType<typeof setTimeout>;

  // ==========================================
  // AUTOMATIC SCROLLING
  // ==========================================

  private scrollFrame: number | null = null;

  // ==========================================
  // FORMS AND ACTIONS
  // ==========================================

  params: Record<string, any> = {};

  form: Record<string, any> = {};

  action: Action | null = null;

  target: any = null;

  // ==========================================
  // INITIALIZATION
  // ==========================================

  ngOnInit(): void {

    this.page =
      PAGES[Number(this.route.snapshot.data['module'])]
      || PAGES[7];

    this.switchSection(
      this.page.sections[0]
    );

  }

  // ==========================================
  // COMPONENT CLEANUP
  // ==========================================

  ngOnDestroy(): void {

    clearTimeout(this.timer);

    if (this.scrollFrame !== null) {

      cancelAnimationFrame(this.scrollFrame);

    }

  }

  // ==========================================
  // IDENTIFY RESERVATIONS SECTION
  // ==========================================

  get isReservations(): boolean {

    return this.page === PAGES[7] &&
      this.section.title === 'Reservations';

  }

  // ==========================================
  // DETAILS PANEL TITLE
  // ==========================================

  get detailsTitle(): string {

    if (this.isQrDetails) {
      return 'Reservation QR code';
    }

    if (this.isReservations) {
      return 'Reservation details';
    }

    if (this.isPaymentTransactions) {
      return this.selected?.statusSummary != null
        ? 'Payment status' : 'Payment details';
    }

    if (this.isRevenueSalesReport) {
      return 'Sales period details';
    }

    return 'Record details';

  }

  // ==========================================
  // SWITCH SECTION
  // ==========================================

  switchSection(s: Section): void {

    this.section = s;

    this.loadedCustomerId = null;
    this.customerHistoryError = '';

    this.params = {};

    this.rows = [];

    this.summary = null;

    this.selected = null;

    this.action = null;

    this.target = null;

    this.search = '';

    this.filter = '';

    this.pageNo = 1;

    for (const f of s.params || []) {

      this.params[f.key] =
        f.default ?? '';

    }

    if (
      !s.params?.some(
        f => f.required && !this.params[f.key]
      )
    ) {

      void this.load();

    }

  }

  // ==========================================
  // GENERATE API URL
  // ==========================================

  private url(path: string, row: any = null): string {

    return this.base + path.replace(

      /:id/g,

      encodeURIComponent(
        String(
          row?.id ??
          this.params['id'] ??
          ''
        )
      )

    );

  }

  // ==========================================
  // GENERATE QUERY PARAMETERS
  // ==========================================

  private query(
    values: Record<string, any>
  ): Record<string, string> {

    const p: Record<string, string> = {};

    for (const [k, v] of Object.entries(values)) {

      if (
        v !== '' &&
        v !== null &&
        v !== undefined
      ) {

        p[k] = String(v);

      }

    }

    return p;

  }

  // ==========================================
  // UNWRAP API RESPONSE
  // ==========================================

  private unwrap(r: any): any {

    if (
      r &&
      typeof r === 'object' &&
      'success' in r
    ) {

      if (r.success === false) {

        throw Error(
          r.message || 'Request failed'
        );

      }

      return r.data;

    }

    return r;

  }

  // ==========================================
  // SUCCESS AND ERROR NOTIFICATIONS
  // ==========================================

  notify(msg: string, error = false): void {

    this.message = msg;

    this.error = error;

    clearTimeout(this.timer);

    this.timer = setTimeout(() => {

      this.message = '';

      this.cd.markForCheck();

    }, 5000);

  }

  // ==========================================
  // HANDLE API ERRORS
  // ==========================================

  private fail(e: any): void {

    this.notify(

      e?.error?.message ||

      (
        typeof e?.error === 'string'
          ? e.error
          : ''
      ) ||

      e?.message ||

      'Request failed.',

      true

    );

  }

  // ==========================================
  // LOAD RECORDS
  // ==========================================

  // Refresh reconciliation using the backend's current default date range.
  // Apply filters uses the selected dates and scrolls to the result.
  async refresh(): Promise<void> {
    if (this.busy) {
      return;
    }

    if (this.isPaymentReconciliation) {
      this.params['startDate'] = '';
      this.params['endDate'] = '';
    }

    if (this.isRevenueSalesReport) {
      for (const field of this.section.params || []) {
        this.params[field.key] = '';
      }
      this.search = '';
      this.filter = '';
    }

    await this.load();
  }

  async applyFilters(): Promise<void> {
    if (this.busy) {
      return;
    }

    const section = this.section;
    const resultId = this.reportResultId;

    await this.load();

    // Only scroll after a report successfully loads, including empty periods.
    if (!resultId || this.section !== section ||
        !(this.reconciliationReport || this.revenueSummary)) {
      return;
    }

    this.cd.detectChanges();

    if (this.scrollFrame !== null) {
      cancelAnimationFrame(this.scrollFrame);
    }

    const loadedSummary = this.summary;
    this.scrollFrame = requestAnimationFrame(() => {
      this.scrollFrame = null;

      if (this.section !== section || this.summary !== loadedSummary) {
        return;
      }

      document.getElementById(resultId)?.scrollIntoView({
        behavior: 'smooth',
        block: 'start',
        inline: 'nearest'
      });
    });
  }

  async load(): Promise<void> {

    if (this.busy) {
      return;
    }

    if ((this.isAnalyticsReport || this.isPaymentReconciliation) &&
        this.params['startDate'] && this.params['endDate'] &&
        this.params['startDate'] > this.params['endDate']) {
      this.notify('Start date must be on or before end date.', true);
      return;
    }
    if (this.isKitchen && this.section.title === 'Performance' && this.params['days'] !== '' &&
        (!Number.isInteger(Number(this.params['days'])) || Number(this.params['days']) < 1)) {
      this.notify('Enter a positive whole number of days.', true);
      return;
    }

    const historyCustomerId = this.isCustomerTransactions
      ? Number(this.params['customerId'])
      : null;

    if (
      historyCustomerId !== null &&
      (!Number.isSafeInteger(historyCustomerId) || historyCustomerId <= 0)
    ) {
      this.rows = [];
      this.loadedCustomerId = null;
      this.customerHistoryError = 'Enter a valid positive Customer ID.';
      this.pageNo = 1;
      this.notify(this.customerHistoryError, true);
      return;
    }

    if (
      this.section.params?.some(
        f => f.required && !this.params[f.key]
      )
    ) {

      this.notify(
        'Complete the required filters.',
        true
      );

      return;

    }

    if (historyCustomerId !== null) {
      if (historyCustomerId !== this.loadedCustomerId) {
        // Do not carry a search or status selection across customers.
        this.search = '';
        this.filter = '';
      }
      this.loadedCustomerId = null;
      this.customerHistoryError = '';
    }

    this.busy = true;

    this.rows = [];

    this.summary = null;

    this.selected = null;

    try {

      const s = this.section;

      let path = s.path;

      const query = {
        ...this.params
      };

      if (historyCustomerId !== null) {
        // The backend returns ApiResponse<List<PaymentTransactionResponse>>.
        path = '/payments/customer/' +
          encodeURIComponent(String(historyCustomerId)) + '/history';
        delete query['customerId'];
      } else if (path.includes(':customerId')) {

        path = path.replace(

          ':customerId',

          encodeURIComponent(
            String(query['customerId'])
          )

        );

        delete query['customerId'];

      }

      const raw = this.unwrap(

        await firstValueFrom(

          this.http.get<any>(

            this.url(path),

            {
              params: this.query(query)
            }

          )

        )

      );

      // Never allow a delayed response to populate a different tab.
      if (this.section !== s) {
        return;
      }

      if (historyCustomerId !== null) {
        if (!Array.isArray(raw)) {
          throw new Error('Unexpected customer payment history response.');
        }
        if (raw.some(r => Number(r?.customerId) !== historyCustomerId)) {
          throw new Error('Payment history did not match the requested customer.');
        }
        this.loadedCustomerId = historyCustomerId;
      }

      if (Array.isArray(raw)) {

        this.rows = raw;

      } else {

        this.summary = raw;

        // A default report has no explicit date filters. Keep the inputs
        // empty on Refresh and initial load; the actual period stays in summary.
        // For manually applied dates, show the effective range returned by the API.
        if (this.isPaymentReconciliation && raw?.paymentReport &&
            (query['startDate'] || query['endDate'])) {
          this.params['startDate'] = this.formatDate(raw.startDate);
          this.params['endDate'] = this.formatDate(raw.endDate);
        }

        if (this.isAnalyticsReport && !this.isRevenueSalesReport && this.reportExportReady) {
          this.params['startDate'] = this.formatDate(raw.startDate);
          this.params['endDate'] = this.formatDate(raw.endDate);
        }

        this.rows = this.rowsForSection(raw, s);

      }

      this.pageNo = 1;

    } catch (e: any) {

      if (historyCustomerId !== null && this.isCustomerTransactions) {
        this.loadedCustomerId = null;
        this.customerHistoryError =
          'Could not load payment history for Customer #' +
          historyCustomerId + '. ' +
          (e?.error?.message || e?.message || 'Please retry.');
      }
      this.fail(e);

    } finally {

      this.busy = false;

      this.cd.markForCheck();

    }

  }

  // ==========================================
  // SEARCH PLACEHOLDERS
  // ==========================================

  get searchPlaceholder(): string {

    const hints: Record<string, string> = {

      'Reservations':
        'Reservation ID, customer ID, date or table number',

      'Tables':
        'Table ID, number, capacity, type or location',

      'Waitlist':
        'Waitlist ID, customer name or date',

      'Time slots':
        'Time or availability',

      'All transactions':
        'Payment ID, reference, customer or payment mode',

      'Customer transactions':
        'Payment ID, reference, order ID or payment mode',

      'Customer directory':
        'Customer ID, name or email',

      'Revenue':
        'Period, revenue or order count',

      'Daily sales':
        'Period, revenue or order count',

      'Weekly sales':
        'Period, revenue or order count',

      'Monthly sales':
        'Period, revenue or order count',

      'Best-selling dishes':
        'Dish name, category or units sold',

      'Peak hours':
        'Hour, orders or revenue',

      'Live kitchen dashboard':
        'Ticket ID, KOT, food items or priority',

      'Dining Orders':
        'Dining order, reservation, table or dish',

      'Priority queue':
        'Ticket ID, KOT, food items or priority',

      'Tickets':
        'Ticket ID, number, customer or subject',

      'Banners':
        'Banner ID, title or active status',

      'Announcements':
        'Announcement ID, title or audience',

      'CMS pages':
        'Content ID, title, slug or type',

      'Opening hours':
        'Day or opening / closing time',

      'Security logs':
        'Log ID, event, severity or message',

      'Audit logs':
        'Log ID, action or details'

    };

    return hints[this.section.title] ||
      'Search displayed record values';

  }

  // ==========================================
  // SEARCH AND STATUS FILTER
  // ==========================================

  get filtered(): any[] {

    const q =
      this.search.trim().toLowerCase();

    const exactId =
      /^#(\d+)$/.exec(q);

    const keys =
      this.section.columns || [];

    return this.rows.filter(r => {

      if (
        this.filter &&
        this.rowFilterValue(r) !== this.filter
      ) {

        return false;

      }

      if (!q) {
        return true;
      }

      if (exactId) {

        return String(r.id) === exactId[1];

      }

      return keys.some(k => {

        return this.recordValue(r, k)
          .toLowerCase()
          .includes(q) ||
          ((this.isPaymentTransactions || this.isAnalyticsReport || this.isKitchen) &&
            String(r?.[k] ?? '').toLowerCase().includes(q));

      });

    });

  }

  // ==========================================
  // AVAILABLE STATUSES
  // ==========================================

  private rowFilterValue(r: any): string {
    if (this.isCustomerDirectory) {
      return r?.active === true ? 'Active' :
        r?.active === false ? 'Inactive' : '';
    }
    return String(r?.status ?? '');
  }

  get statuses(): string[] {

    return [

      ...new Set(

        this.rows
          .map(r => this.rowFilterValue(r))
          .filter(Boolean)

      )

    ];

  }

  // ==========================================
  // PAGINATION
  // ==========================================

  get pages(): number {

    return Math.max(

      1,

      Math.ceil(
        this.filtered.length / 15
      )

    );

  }

  get visible(): any[] {

    return this.filtered.slice(

      (this.pageNo - 1) * 15,

      this.pageNo * 15

    );

  }

  // ==========================================
  // STATISTICS CARDS
  // ==========================================

  get cards() {

    return this.section.cards?.map(c => ({

      label: c.label,

      value:

        this.summary?.[c.key] ??

        this.rows.filter(
          r => r.status === c.key
        ).length

    })) || [];

  }

  // ==========================================
  // RESERVATION STATUS COLOURS
  // ==========================================

  statusClass(status: unknown): string {

    if (this.isPaymentTransactions || this.isPaymentReconciliation) {
      const paymentClasses: Record<string, string> = {
        CAPTURED: 'payment-success',
        PAID: 'payment-success',
        CREATED: 'payment-pending',
        PENDING: 'payment-pending',
        UNPAID: 'payment-pending',
        PARTIALLY_PAID: 'payment-pending',
        REFUND_INITIATED: 'payment-pending',
        INITIATED: 'payment-pending',
        PROCESSED: 'payment-success',
        PARTIALLY_REFUNDED: 'payment-refunded',
        REFUNDED: 'payment-refunded',
        FAILED: 'payment-failed',
        CANCELLED: 'payment-failed'
      };
      return paymentClasses[String(status ?? '').toUpperCase()] || '';
    }

    if (this.isKitchen || this.isAnalyticsReport) {
      const state = String(status ?? '').toUpperCase();
      if (['URGENT', 'CANCELLED', 'FAILED', 'DELAYED', 'REJECTED'].includes(state)) return 'workflow-danger';
      if (['HIGH', 'PENDING', 'NEW', 'ACCEPTED', 'PREPARING', 'OUT_FOR_DELIVERY'].includes(state)) return 'workflow-warning';
      if (['READY', 'PACKED', 'SERVED', 'COMPLETED', 'DELIVERED', 'CONFIRMED'].includes(state)) return 'workflow-success';
      return 'workflow-neutral';
    }

    if (!this.isReservations) {

      return '';

    }

    const classes: Record<string, string> = {

      PENDING: 'status-pending',

      CONFIRMED: 'status-confirmed',

      CHECKED_IN: 'status-checked-in',

      COMPLETED: 'status-completed',

      CANCELLED: 'status-cancelled'

    };

    return classes[
      String(status ?? '').toUpperCase()
    ] || '';

  }

  // ==========================================
  // FORMAT LABELS
  // ==========================================

  label(k: string): string {
    if (this.isRevenueSalesReport) {
      const labels: Record<string, string> = {
        periodLabel: 'Period',
        taxCollected: 'Recorded tax',
        refundsTotal: 'Total refunds',
        orderCount: 'Order count',
        averageOrderValue: 'Average order value'
      };
      if (labels[k]) return labels[k];
    }

    if (this.isReservations) {

      const labels: Record<string, string> = {

        id: 'Reservation ID',

        reservationId: 'Reservation ID',

        customerId: 'Customer ID',

        tableId: 'Table ID',

        tableNumber: 'Table Number',

        tableType: 'Table Type',

        reservationDate: 'Reservation Date',

        reservationTime: 'Reservation Time',

        displayTime: 'Reservation Time',

        requestedTime: 'Requested Time',

        mealSession: 'Meal Session',

        numberOfGuests: 'Number of Guests',

        specialRequest: 'Special Request',

        createdAt: 'Created At',

        updatedAt: 'Updated At',

        confirmationMessage: 'Confirmation Message',

        highChairStaged: 'High Chair Staged'

      };

      if (labels[k]) {

        return labels[k];

      }

    }

    return k

      .replace(
        /([a-z])([A-Z])/g,
        '$1 $2'
      )

      .replace(
        /_/g,
        ' '
      )

      .replace(
        /^./,
        c => c.toUpperCase()
      );

  }

  // ==========================================
  // CONVERT TO 12-HOUR AM/PM FORMAT
  // ==========================================

  formatTime(value: any): string {

    if (
      value === null ||
      value === undefined ||
      value === ''
    ) {

      return '—';

    }

    let time: string;

    // Support Java LocalTime array responses.

    if (Array.isArray(value) && value.length >= 2) {

      time = `${value[0]}:${String(value[1]).padStart(2, '0')}`;

    } else {

      time = String(value).trim();

    }

    // Already in 12-hour format.

    const existing = time.match(
      /^(\d{1,2}):(\d{2})(?::\d{2})?\s*(AM|PM)$/i
    );

    if (existing) {

      const hour = Number(existing[1]);

      const minute = Number(existing[2]);

      if (
        hour >= 1 &&
        hour <= 12 &&
        minute >= 0 &&
        minute <= 59
      ) {

        return `${String(hour).padStart(2, '0')}:${existing[2]} ${existing[3].toUpperCase()}`;

      }

      return time;

    }

    // Convert 24-hour format to 12-hour format.

    const match = time.match(
      /^(\d{1,2}):(\d{2})(?::\d{2}(?:\.\d+)?)?$/
    );

    if (!match) {

      return time;

    }

    const hours =
      Number(match[1]);

    const minutes =
      Number(match[2]);

    if (
      hours < 0 ||
      hours > 23 ||
      minutes < 0 ||
      minutes > 59
    ) {

      return time;

    }

    const period =
      hours >= 12 ? 'PM' : 'AM';

    const displayHour =
      hours % 12 || 12;

    return (

      String(displayHour).padStart(2, '0') +

      ':' +

      String(minutes).padStart(2, '0') +

      ' ' +

      period

    );

  }

  // ==========================================
  // FORMAT DATE AS YYYY-MM-DD
  // ==========================================

  formatDate(value: any): string {

    if (
      Array.isArray(value) &&
      value.length >= 3
    ) {

      return [

        String(value[0]).padStart(4, '0'),

        String(value[1]).padStart(2, '0'),

        String(value[2]).padStart(2, '0')

      ].join('-');

    }

    return String(value);

  }

  // ==========================================
  // FORMAT CREATED/UPDATED TIMESTAMPS
  // ==========================================

  formatDateTime(value: any): string {

    if (
      value === null ||
      value === undefined ||
      value === ''
    ) {

      return '—';

    }

    // Support Java LocalDateTime array responses.

    if (
      Array.isArray(value) &&
      value.length >= 5
    ) {

      const date = this.formatDate(value);

      const time = this.formatTime([
        value[3],
        value[4]
      ]);

      return `${date}, ${time}`;

    }

    const raw =
      String(value).trim();

    // LocalDateTime without timezone:
    // retain the backend's local date and time.

    const local = raw.match(

      /^(\d{4}-\d{2}-\d{2})[T ](\d{1,2}:\d{2})(?::\d{2}(?:\.\d+)?)?$/

    );

    if (local) {

      return `${local[1]}, ${this.formatTime(local[2])}`;

    }

    // For timestamps with an explicit timezone,
    // display the time in Asia/Kolkata.

    if (/(Z|[+-]\d{2}:?\d{2})$/i.test(raw)) {

      const date = new Date(raw);

      if (!Number.isNaN(date.getTime())) {

        const formatter = new Intl.DateTimeFormat(
          'en-GB',
          {
            timeZone: 'Asia/Kolkata',
            year: 'numeric',
            month: '2-digit',
            day: '2-digit',
            hour: '2-digit',
            minute: '2-digit',
            hour12: true
          }
        );

        const parts = formatter.formatToParts(date);

        const part = (type: string) =>
          parts.find(p => p.type === type)?.value || '';

        return (

          `${part('year')}-${part('month')}-${part('day')}` +

          `, ${part('hour').padStart(2, '0')}:${part('minute')}` +

          ` ${part('dayPeriod').toUpperCase()}`

        );

      }

    }

    return raw;

  }

  // ==========================================
  // FORMAT VALUES
  // ==========================================

  value(v: any, key = ''): string {

    if (
      v === null ||
      v === undefined ||
      v === ''
    ) {

      return '—';

    }

    if (this.isDiningOrders) {
      if (['advancePaidAmount', 'remainingBalanceAmount', 'requiredAdvanceAmount',
          'grandTotalAmount', 'subtotalAmount', 'cgstAmount', 'sgstAmount',
          'unitPrice', 'lineTotal'].includes(key) && Number.isFinite(Number(v))) {
        return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' }).format(Number(v));
      }
      if (['reservationStatus', 'paymentStatus'].includes(key)) {
        return String(v).replace(/_/g, ' ');
      }
      if (key === 'items' && Array.isArray(v)) {
        return v.map(item => (item.quantity ?? 0) + ' × ' + (item.itemName || 'Dish') +
          (item.customizationNote ? ' (' + item.customizationNote + ')' : '')).join('; ');
      }
    }

    if (this.usesStructuredSummary) {
      if (this.isKitchen && this.section.title === 'Performance' &&
          this.summary?.totalCompletedTickets != null && Number(this.summary.totalCompletedTickets) === 0 &&
          ['slaCompliancePercentage', 'averagePrepMinutes', 'fastestPrepMinutes', 'slowestPrepMinutes', 'performanceRating'].includes(key)) {
        return key === 'performanceRating' ? 'Insufficient data' : 'N/A';
      }
      if (this.isKitchen && this.section.title === 'Daily summary' && key === 'averagePrepMinutes' &&
          this.summary?.completedOrdersCount === 0 && Number(v) === 0) return 'N/A';
      if (['startDate', 'endDate', 'summaryDate'].includes(key)) {
        const date = this.formatDate(v);
        return /^\d{4}-\d{2}-\d{2}$/.test(date) ? date.split('-').reverse().join('-') : String(v);
      }
      if (key === 'hourWindow') return String(v).split(/\s*-\s*/).map(t => this.formatTime(t)).join(' – ');
      if (key === 'lastOrderAt' || (this.isKitchen && /At$/.test(key))) return this.formatDateTime(v);
      if (['revenueGenerated', 'revenue', 'totalSpent', 'totalOrderValue', 'totalOrderSubtotal', 'totalDeliveryFees'].includes(key)
          && Number.isFinite(Number(v))) {
        return new Intl.NumberFormat('en-IN', {style: 'currency', currency: 'INR'}).format(Number(v));
      }
      if (['repeatCustomerRatePercent', 'activeLoadPercentage', 'slaCompliancePercentage'].includes(key)
          && Number.isFinite(Number(v))) return Number(v).toFixed(2).replace(/\.00$/, '') + '%';
      if (key === 'averageDeliveryDistanceKm' && Number.isFinite(Number(v))) return Number(v).toFixed(2) + ' km';
      if (key === 'averagePartySize' && Number.isFinite(Number(v))) return Number(v).toFixed(2);
      if (this.isKitchen && /Minutes$/.test(key) && Number.isFinite(Number(v))) return String(v) + ' min';
      if (['status', 'priority', 'category', 'station', 'reportType', 'performanceRating', 'orderType'].includes(key)) {
        return String(v).replace(/_/g, ' ');
      }
    }

    if (this.isRevenueSalesReport) {
      if (['periodLabel', 'periodStart', 'periodEnd', 'startDate', 'endDate'].includes(key)) {
        const date = this.formatDate(v);
        if (/^\d{4}-\d{2}-\d{2}$/.test(date)) {
          return date.split('-').reverse().join('-');
        }
      }
      if ([
        'totalGrossRevenue', 'totalNetRevenue', 'totalTaxableAmount',
        'totalCgst', 'totalSgst', 'totalRefunds', 'averageOrderValue',
        'grossRevenue', 'netRevenue', 'taxCollected', 'refundsTotal'
      ].includes(key) &&
          (typeof v === 'number' || typeof v === 'string') &&
          Number.isFinite(Number(v))) {
        return new Intl.NumberFormat('en-IN', {
          style: 'currency', currency: 'INR',
          minimumFractionDigits: 2, maximumFractionDigits: 2
        }).format(Number(v));
      }
    }

    // Currency formatting for payment transaction amounts.
    if ((this.isPaymentTransactions || this.isPaymentReconciliation) &&
        [
          'amountPaid', 'balanceDue', 'totalRefundedAmount',
          'taxableAmount', 'cgstAmount', 'sgstAmount', 'igstAmount',
          'totalOrderAmount', 'amount', 'refundAmount',
          'totalAmountPaid', 'totalBalanceDue', 'totalRefunded'
        ].includes(key) &&
        (typeof v === 'number' || typeof v === 'string') &&
        Number.isFinite(Number(v))) {
      return new Intl.NumberFormat('en-IN', {
        style: 'currency',
        currency: 'INR',
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
      }).format(Number(v));
    }

    // Reservation-specific formatting only.

    if (this.isReservations) {

      if (
        [
          'reservationTime',
          'displayTime',
          'requestedTime'
        ].includes(key)
      ) {

        return this.formatTime(v);

      }

      if (
        [
          'createdAt',
          'updatedAt',
          'checkedInAt',
          'completedAt',
          'generatedAt',
          'expiresAt'
        ].includes(key)
      ) {

        return this.formatDateTime(v);

      }

      if (key === 'reservationDate') {

        return this.formatDate(v);

      }

    }

    if (typeof v === 'boolean') {

      return v ? 'Yes' : 'No';

    }

    if (typeof v === 'object') {

      return JSON.stringify(v);

    }

    return String(v);

  }

  // ==========================================
  // FORMAT TABLE RECORD VALUES
  // ==========================================

  isCheckoutTicket(record: any): boolean {
    return this.isKitchen && isCheckoutTicket(record);
  }

  recordValue(record: any, key: string): string {
    if (this.isCheckoutTicket(record) && key === 'orderType') return 'Delivery checkout';


    if (
      this.isReservations &&
      key === 'displayTime'
    ) {

      return this.formatTime(

        record?.displayTime ||
        record?.reservationTime

      );

    }

    return this.value(
      record?.[key],
      key
    );

  }

  // ==========================================
  // RECORD DETAILS ENTRIES
  // ==========================================

  entries(v: any): [string, any][] {

    return Object.entries(v || {})

      .filter(([k, x]) => {

        if (
          x === null ||
          x === undefined
        ) {

          return false;

        }

        // Hide sensitive fields.

        if (
          /secret|signaturehint|password/i.test(k)
        ) {

          return false;

        }

        if (
          /^(qrCodeDataUri|verificationToken|scanVerificationUrl)$/i.test(k)
        ) {

          return false;

        }

        if (this.isReservations) {

          // Hide unused customer reservation ID.

          if (
            k === 'customerReservationId' &&
            x === ''
          ) {

            return false;

          }

          // Hide raw time if formatted time exists.

          if (
            k === 'reservationTime' &&
            v.displayTime
          ) {

            return false;

          }

          if (
            k === 'customerReservationId' &&
            x === '—'
          ) {

            return false;

          }

        }

        return true;

      });

  }

  // Payment histories belong in dedicated tables, not generic JSON cards.
  get paymentDetailHistories(): {
    title: string;
    columns: string[];
    rows: any[];
    empty: string;
  }[] {
    if (!this.isPaymentTransactions || !this.selected) return [];

    const histories = [
      {
        key: 'installments',
        title: 'Payment installments',
        columns: [
          'id', 'installmentNumber', 'amount', 'paymentMode', 'status',
          'paidAt', 'razorpayOrderId', 'razorpayPaymentId', 'note'
        ],
        empty: 'No installments recorded.'
      },
      {
        key: 'refunds',
        title: 'Refund history',
        columns: [
          'id', 'refundAmount', 'status', 'reason', 'initiatedBy',
          'processedAt', 'razorpayRefundId'
        ],
        empty: 'No refunds recorded.'
      }
    ];

    return histories
      .filter(h => Array.isArray(this.selected[h.key]))
      .map(h => ({
        title: h.title,
        columns: h.columns,
        rows: this.selected[h.key],
        empty: h.empty
      }));
  }

  get selectedDetailEntries(): [string, any][] {
    return this.entries(this.selected).filter(([key, value]) =>
      !(this.isPaymentTransactions &&
        ['installments', 'refunds'].includes(key) &&
        Array.isArray(value))
    );
  }

  paymentDisplayStatus(value: any): string {
    return this.value(value).replace(/_/g, ' ');
  }

  // ==========================================
  // CHECK OBJECT
  // ==========================================

  isObject(v: any, key = ''): boolean {

    // Date and time arrays should display
    // as formatted text, not raw JSON.

    if (this.usesStructuredSummary && Array.isArray(v) &&
        (['startDate', 'endDate', 'summaryDate', 'lastOrderAt'].includes(key) ||
          (this.isKitchen && /At$/.test(key)))) return false;

    if (
      this.isReservations &&
      [
        'reservationDate',
        'reservationTime',
        'displayTime',
        'requestedTime',
        'createdAt',
        'updatedAt',
        'checkedInAt',
        'completedAt',
        'generatedAt',
        'expiresAt'
      ].includes(key)
    ) {

      return false;

    }

    return v !== null &&
      typeof v === 'object';

  }

  // ==========================================
  // QR CODE DETAILS
  // ==========================================

  get isQrDetails(): boolean {

    return this.isReservations &&

      !!this.selected &&

      typeof this.selected === 'object' &&

      'qrCodeDataUri' in this.selected;

  }

  get qrImage(): string | null {

    const uri =
      this.selected?.qrCodeDataUri;

    return this.isQrDetails &&

      this.selected.status === 'CONFIRMED' &&

      typeof uri === 'string' &&

      /^data:image\/png;base64,[A-Za-z0-9+/]+={0,2}$/.test(uri)

      ? uri

      : null;

  }

  // ==========================================
  // LOAD QR DIRECTLY
  // ==========================================

  private async viewQr(
    a: Action,
    record: any
  ): Promise<void> {

    if (this.busy) {

      return;

    }

    if (
      record?.status !== 'CONFIRMED'
    ) {

      this.notify(

        'QR codes are available only for confirmed reservations.',

        true

      );

      return;

    }

    this.busy = true;

    this.selected = null;

    try {

      const raw = this.unwrap(

        await firstValueFrom(

          this.http.get<any>(

            this.url(a.path, record)

          )

        )

      );

      if (
        !raw ||
        typeof raw !== 'object'
      ) {

        throw new Error(
          'Invalid QR code response.'
        );

      }

      const result = {

        ...raw,

        reservationId:
          raw.reservationId ?? record.id,

        status:
          raw.status ?? record.status,

        qrCodeDataUri:
          raw.qrCodeDataUri ?? null

      };

      this.viewDetails(result);

      if (this.qrImage) {

        this.notify(
          'Reservation QR code loaded successfully.'
        );

      } else {

        this.notify(
          'Reservation QR code is unavailable.',
          true
        );

      }

    } catch (e) {

      this.fail(e);

    } finally {

      this.busy = false;

      this.cd.markForCheck();

    }

  }

  // ==========================================
  // VIEW DETAILS WITH AUTOMATIC SCROLL
  // ==========================================

  viewDetails(record: any): void {

    this.selected = record;

    this.cd.detectChanges();

    if (this.scrollFrame !== null) {

      cancelAnimationFrame(
        this.scrollFrame
      );

    }

    this.scrollFrame =
      requestAnimationFrame(() => {

        const detailsSection =
          document.getElementById(
            'record-details-section'
          );

        if (detailsSection) {

          detailsSection.scrollIntoView({

            behavior: 'smooth',

            block: 'start',

            inline: 'nearest'

          });

        }

        this.scrollFrame = null;

      });

  }

  // ==========================================
  // CHECK AVAILABLE ACTIONS
  // ==========================================

  can(a: Action, r: any): boolean {
    if (this.isKitchen && !this.isDiningOrders &&
        !canRunKitchenAction(this.section.title, a.label, r)) return false;


    if (this.isDiningOrders && a.label === 'Mark Served' && r?.reservationId != null &&
        r?.reservationStatus !== 'CHECKED_IN') {
      return false;
    }

    if (this.isPaymentTransactions && a.label === 'Refund') {
      const paid = Number(r?.amountPaid);
      const refunded = Number(r?.totalRefundedAmount ?? 0);
      if (!Number.isFinite(paid) || !Number.isFinite(refunded) ||
          paid <= 0 || refunded < 0 || paid <= refunded) {
        return false;
      }
    }

    return !a.states ||

      a.states.includes(
        r?.status
      );

  }

  // ==========================================
  // CURRENT DATE IN INDIA
  // ==========================================

  private todayInIndia(): string {

    const parts = new Intl.DateTimeFormat(
      'en-CA',
      {
        timeZone: 'Asia/Kolkata',
        year: 'numeric',
        month: '2-digit',
        day: '2-digit'
      }
    ).formatToParts(new Date());

    const part = (type: string) =>
      parts.find(p => p.type === type)?.value || '';

    return `${part('year')}-${part('month')}-${part('day')}`;

  }

  // ==========================================
  // PREVENT FUTURE RESERVATION OPERATIONS
  // ==========================================

  private isFutureReservation(record: any): boolean {

    if (!record?.reservationDate) {

      return false;

    }

    const reservationDate =
      this.formatDate(record.reservationDate);

    if (!/^\d{4}-\d{2}-\d{2}$/.test(reservationDate)) {

      return false;

    }

    return reservationDate > this.todayInIndia();

  }

  // ==========================================
  // OPEN ACTION FORM
  // ==========================================

  open(a: Action, r: any = null): void {

    if (this.busy) {

      return;

    }

    if (
      r &&
      !this.can(a, r)
    ) {

      this.notify(

        'This operation is unavailable for the current record status.',

        true

      );

      return;

    }

    // Reservation-specific operations.

    if (
      this.isReservations &&
      r
    ) {

      // View QR without confirmation modal.

      if (
        a.method === 'GET' &&
        a.path.endsWith('/:id/qr')
      ) {

        void this.viewQr(a, r);

        return;

      }

      // Prevent future check-in/completion
      // at the frontend level.

      if (
        (
          a.path.endsWith('/:id/check-in') ||
          a.path.endsWith('/:id/complete')
        ) &&
        this.isFutureReservation(r)
      ) {

        this.notify(

          'This operation cannot be performed before the reservation date.',

          true

        );

        return;

      }

    }

    if (this.isLoadedReportExport(a) && !this.reportExportReady) {
      this.notify('Load a report before exporting.', true);
      return;
    }
    this.action = a;

    this.target = r;

    this.form = {};

    for (const f of a.fields || []) {

      this.form[f.key] =

        r?.[f.key] ??

        (
          this.isLoadedReportExport(a) &&
          ['startDate', 'endDate'].includes(f.key)
            ? this.formatDate(this.summary?.[f.key])
            : a.prefill
              ? this.summary?.[f.key]
              : undefined
        ) ??

        f.default ??

        (
          f.type === 'boolean'
            ? false
            : ''
        );

    }

  }

  // ==========================================
  // CUSTOM SUCCESS MESSAGES
  // ==========================================

  private getSuccessMessage(
    action: Action,
    response: any
  ): string {

    const label =
      action.label.trim();

    const name =
      this.section.title;

    const singular: Record<string, string> = {

      Tables: 'Table',

      Reservations: 'Reservation',

      Waitlist: 'Waitlist booking',

      Banners: 'Banner',

      Announcements: 'Announcement',

      'CMS pages': 'CMS content',

      Tickets: 'Support ticket'

    };

    const record =
      singular[name] || name + ' record';

    const messages: Record<string, string> = {

      edit:
        record + ' updated successfully.',

      delete:
        record + ' deleted successfully.',

      confirm:
        'Reservation confirmed successfully.',

      'auto allocate':
        'Table allocated successfully.',

      cancel:
        record + ' cancelled successfully.',

      'check in':
        'Customer checked in successfully.',

      complete:
        'Reservation completed successfully.',

      'special request':
        'Special request updated successfully.',

      promote:
        'Waitlist booking promoted successfully.',

      refund:
        'Refund request processed successfully.',

      'change password':
        'Password changed successfully.',

      reply:
        'Ticket reply submitted successfully.',

      'close ticket':
        'Support ticket closed successfully.',

      'update status':
        record + ' status updated successfully.',

      priority:
        'Priority updated successfully.',

      eta:
        'Estimated preparation time updated successfully.'

    };

    const key =
      label.toLowerCase();

    if (messages[key]) {

      return messages[key];

    }

    if (key.startsWith('add ')) {

      return record + ' created successfully.';

    }

    const backend =
      typeof response?.message === 'string'

        ? response.message.trim()

        : '';

    if (

      backend &&

      !/^(success|operation completed successfully|ok)[.!]?$/i.test(backend)

    ) {

      return label + ': ' + backend;

    }

    return label + ' completed successfully.';

  }

  // ==========================================
  // EXECUTE ACTION
  // ==========================================

  async execute(): Promise<void> {

    const a =
      this.action;

    if (
      !a ||
      this.busy
    ) {

      return;

    }

    if (
      this.isReservations &&
      this.target &&
      (
        a.path.endsWith('/:id/check-in') ||
        a.path.endsWith('/:id/complete')
      ) &&
      this.isFutureReservation(this.target)
    ) {

      this.notify(

        'This operation cannot be performed before the reservation date.',

        true

      );

      return;

    }

    const body: Record<string, any> = {};

    // Validate form fields.

    for (const f of a.fields || []) {

      let v =
        this.form[f.key];

      if (
        f.required &&
        (v === '' || v == null)
      ) {

        this.notify(

          'Please enter ' +
          this.label(f.key),

          true

        );

        return;

      }

      if (
        v === '' ||
        v == null
      ) {

        continue;

      }

      if (f.type === 'number') {

        v = Number(v);

        if (!Number.isFinite(v)) {

          this.notify(

            'Invalid number',

            true

          );

          return;

        }

      }

      body[f.key] = v;

    }

    if (this.isLoadedReportExport(a)) {
      if (!this.reportExportReady) {
        this.notify('Load a report before exporting.', true);
        return;
      }
      body['startDate'] = this.formatDate(this.summary.startDate);
      body['endDate'] = this.formatDate(this.summary.endDate);
      body['reportType'] = a.fields?.find(f => f.key === 'reportType')?.default;
    }

    this.busy = true;

    try {

      const path = this.url(

        a.path,

        this.target

      );

      // ======================================
      // DOWNLOAD FILE
      // ======================================

      if (a.download) {

        const blob = await firstValueFrom(

          this.http.get(path, {

            params: this.query(body),

            responseType: 'blob'

          })

        );

        this.save(

          blob,

          a.download

        );

        this.notify(

          a.label + ' downloaded successfully.'

        );

      } else {

        // ====================================
        // EXECUTE BACKEND API
        // ====================================

        const response =
          await firstValueFrom(

            this.http.request(

              a.method,

              path,

              {

                body: a.query

                  ? null

                  : (

                    a.method === 'GET' ||
                    a.method === 'DELETE'

                      ? undefined

                      : body

                  ),

                params: a.query

                  ? this.query(body)

                  : {},

                responseType: 'json'

              }

            )

          );

        const result =
          this.unwrap(response);

        // ====================================
        // DISPLAY DETAILS WITH AUTO SCROLL
        // ====================================

        if (a.method === 'GET') {

          this.action = null;

          this.viewDetails(result);

        } else {

          this.notify(

            this.getSuccessMessage(
              a,
              response
            )

          );

        }

      }

      this.action = null;

      this.busy = false;

      if (

        a.method !== 'GET' &&

        !a.download

      ) {

        // A changed dining status must not disappear behind a stale filter.
        if (this.isDiningOrders) this.filter = '';
        await this.load();

      }

    } catch (e) {

      this.fail(e);

    } finally {

      this.busy = false;

      this.cd.markForCheck();

    }

  }

  // ==========================================
  // SAVE FILE
  // ==========================================

  save(
    blob: Blob,
    name: string
  ): void {

    const url =
      URL.createObjectURL(blob);

    const link =
      document.createElement('a');

    link.href = url;

    link.download = name;

    link.click();

    setTimeout(() => {

      URL.revokeObjectURL(url);

    }, 1000);

  }

  // ==========================================
  // EXPORT CSV
  // ==========================================

  exportCsv(): void {

    const keys =
      this.section.columns || [];

    const cell = (v: any) =>

      '"' +

      this.value(v)

        .replace(

          /^[=+@\-\t\r\n]/,

          "'$&"

        )

        .replace(

          /"/g,

          '""'

        )

      + '"';

    const headers = this.isReservations

      ? keys.map(k => this.label(k))

      : keys;

    this.save(

      new Blob(

        [

          [

            headers.map(cell).join(','),

            ...this.filtered.map(r =>

              keys.map(k =>

                cell(

                  this.isReservations

                    ? this.recordValue(r, k)

                    : r[k]

                )

              ).join(',')

            )

          ].join('\n')

        ],

        {
          type: 'text/csv'
        }

      ),

      this.isReservations

        ? 'reservations-export.csv'

        : 'admin-export.csv'

    );

    this.notify(

      'CSV exported successfully.'

    );

  }

}