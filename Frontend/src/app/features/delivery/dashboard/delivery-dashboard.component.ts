import {
  Component,
  OnInit,
  OnDestroy,
  ChangeDetectorRef,
  inject
} from '@angular/core';

import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import {
  HttpClient,
  HttpParams
} from '@angular/common/http';

import {
  firstValueFrom,
  timeout
} from 'rxjs';

import { AuthService } from '../../../core/services/auth.service';
import { environment } from '../../../../environments/environment';

@Component({
  selector: 'app-delivery-dashboard',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule
  ],
  templateUrl: './delivery-dashboard.component.html',
  styleUrls: ['./delivery-dashboard.component.css']
})
export class DeliveryDashboardComponent
  implements OnInit, OnDestroy {

  private cdr = inject(ChangeDetectorRef);
  private http = inject(HttpClient);
  private auth = inject(AuthService);

  private base =
    environment.apiBaseUrl.replace(/\/$/, '') +
    '/api/delivery';

  sections = [
    'Overview',
    'Assigned orders',
    'Delivery history',
    'Earnings',
    'Ratings',
    'My profile'
  ];

  active = 'Overview';

  profile: any = null;
  orders: any[] = [];
  history: any[] = [];

  earnings: any = null;
  ratings: any = null;
  selected: any = null;

  loading = false;
  busy = false;
  pageLoadError = '';

  notices: Record<
    string,
    {
      message: string;
      error: boolean;
    }
  > = {};

  private timers = new Map<
    string,
    ReturnType<typeof setTimeout>
  >();

  ordersReady = false;

  fromDate = '';
  toDate = '';
  search = '';

  profileForm: any = {};

  navigationUrl = '';
  editor = '';

  eta: number | null = null;
  distance: number | null = null;

  note = '';
  reason = '';
  otp = '';

  codCollected = false;

  watchId: number | null = null;
  gpsBusy = false;
  gpsMessage = '';

  gpsAssignmentId: number | null = null;

  destroyed = false;

  vehicles = [
    'BIKE',
    'SCOOTER',
    'ELECTRIC_BIKE',
    'BICYCLE',
    'MINI_VAN'
  ];

  profileFields = [
    'fullName',
    'phone',
    'vehicleType',
    'vehicleNumber',
    'drivingLicenseNumber',
    'assignedZone',
    'upiId',
    'bankAccountMasked',
    'emergencyContactPhone',
    'profileImageUrl'
  ];

  // ==========================================
  // INITIALIZATION
  // ==========================================

  ngOnInit(): void {
    void this.refresh();
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    this.stopGps();
    this.clearNotices();
  }

  // ==========================================
  // ANGULAR CHANGE DETECTION
  // ==========================================

  private updateView(): void {

    if (!this.destroyed) {
      this.cdr.markForCheck();
    }
  }

  // ==========================================
  // API REQUEST WITH TIMEOUT
  // ==========================================

  private async api(
    method: string,
    path: string,
    body?: any,
    params?: HttpParams
  ): Promise<any> {

    const response: any = await firstValueFrom(

      this.http.request(
        method,
        this.base + path,
        {
          body,
          params
        }
      ).pipe(
        timeout(15000)
      )

    );

    if (response?.success === false) {

      throw new Error(
        response.message || 'Request failed'
      );
    }

    return response?.data ?? response;
  }

  private partner(path: string): string {

    return '/partners/' + this.profile.id + path;
  }

  private assignment(path = ''): string {

    return '/assignments/' + this.selected.id + path;
  }

  // ==========================================
  // LOAD LOGGED-IN DELIVERY PARTNER
  // ==========================================

  private async loadProfile(): Promise<any> {

    const profile = await this.api(
      'GET',
      '/partners/me'
    );

    if (profile?.id == null) {

      throw new Error(
        'No delivery partner profile was returned. ' +
        'Verify this account is linked to a delivery partner.'
      );
    }

    return profile;
  }

  // ==========================================
  // LOCAL NOTIFICATIONS - FIVE SECONDS
  // ==========================================

  notify(
    message: string,
    error = false,
    scope = 'page'
  ): void {

    if (this.destroyed) {
      return;
    }

    this.clearNotice(scope);

    this.notices[scope] = {
      message,
      error
    };

    this.timers.set(

      scope,

      setTimeout(() => {

        this.clearNotice(scope);

      }, 5000)

    );

    this.updateView();
  }

  clearNotice(scope: string): void {

    const timer = this.timers.get(scope);

    if (timer !== undefined) {
      clearTimeout(timer);
    }

    this.timers.delete(scope);

    delete this.notices[scope];

    this.updateView();
  }

  clearNotices(): void {

    for (const key of Object.keys(this.notices)) {

      this.clearNotice(key);
    }
  }

  // ==========================================
  // DASHBOARD STATISTICS
  // ==========================================

  get activeOrders(): any[] {

    return this.orders.filter(
      order => this.isActive(order)
    );
  }

  get newOrders(): number {

    return this.activeOrders.filter(
      order => order.status === 'ASSIGNED'
    ).length;
  }

  get progress(): number | null {

    const completed =
      this.profile?.completedDeliveriesCount;

    if (completed == null || !this.ordersReady) {
      return null;
    }

    const total =
      Number(completed) +
      this.activeOrders.length;

    return total

      ? Math.round(
          Number(completed) * 100 / total
        )

      : 0;
  }

  // ==========================================
  // DATE, TIME AND PROFILE INITIAL
  // ==========================================

  get today(): string {

    return new Intl.DateTimeFormat(

      'en-GB',

      {
        timeZone: 'Asia/Kolkata',
        day: '2-digit',
        month: '2-digit',
        year: 'numeric'
      }

    )
      .format(new Date())
      .replace(/\//g, '-');
  }

  get initial(): string {

    return String(
      this.profile?.fullName || 'D'
    )
      .trim()
      .charAt(0)
      .toUpperCase();
  }

  get sectionTitle(): string {

    return this.active === 'Overview'

      ? 'Delivery Partner Dashboard'

      : this.active.replace(
          /\b\w/g,
          character => character.toUpperCase()
        );
  }

  fmtDate(value: any): string {

    if (value == null || value === '') {
      return '—';
    }

    const str = String(value);

    if (
      /^\d{2}-\d{2}-\d{4}(?: \d{2}:\d{2}(?::\d{2})? [AP]M)?$/i
        .test(str)
    ) {
      return str;
    }

    const match = str.match(

      /^(\d{4})-(\d{2})-(\d{2})(?:[T ](\d{2}):(\d{2})(?::(\d{2}))?)?$/

    );

    if (match) {

      const [
        ,
        year,
        month,
        day,
        hours,
        minutes,
        seconds
      ] = match;

      if (hours === undefined) {

        return day + '-' + month + '-' + year;
      }

      const hour = Number(hours);

      return (

        day + '-' +
        month + '-' +
        year + ' ' +

        String(hour % 12 || 12)
          .padStart(2, '0') +

        ':' +
        minutes +

        (seconds ? ':' + seconds : '') +

        (hour < 12 ? ' AM' : ' PM')

      );
    }

    if (/^\d{4}-\d{2}-\d{2}T/.test(str)) {

      const date = new Date(str);

      if (!Number.isNaN(date.getTime())) {

        return new Intl.DateTimeFormat(

          'en-GB',

          {
            timeZone: 'Asia/Kolkata',
            day: '2-digit',
            month: '2-digit',
            year: 'numeric',
            hour: '2-digit',
            minute: '2-digit',
            hour12: true
          }

        )
          .format(date)
          .replace(/\//g, '-')
          .replace(
            /am|pm/gi,
            value => value.toUpperCase()
          );
      }
    }

    return str;
  }

  // ==========================================
  // SIDEBAR ICONS
  // ==========================================

  icon(section: string): string {

    const icons: Record<string, string> = {

      Overview: 'home',

      'Assigned orders': 'bike',

      'Delivery history': 'history',

      Earnings: 'wallet',

      Ratings: 'star',

      'My profile': 'user'

    };

    return icons[section] || 'home';
  }

  // ==========================================
  // ERROR HANDLING
  // ==========================================

  private error(error: any): string {

    if (error?.name === 'TimeoutError') {

      return (
        'Server took too long to respond. ' +
        'Please refresh and check the backend.'
      );
    }

    if (error?.status === 0) {

      return (
        'Cannot reach the server. ' +
        'Check the backend and network.'
      );
    }

    return (

      error?.error?.message ||

      error?.message ||

      'Request failed. Please retry.'

    );
  }

  private clean(assignment: any): any {

    if (!assignment) {
      return assignment;
    }

    const {
      deliveryOtp,
      ...safe
    } = assignment;

    return safe;
  }

  // ==========================================
  // REFRESH DASHBOARD
  // ==========================================

  async refresh(): Promise<void> {

    if (this.loading || this.busy) {
      return;
    }

    this.loading = true;
    this.pageLoadError = '';

    this.stopGps();

    this.clearNotice('page');

    this.updateView();

    try {

      this.profile = await this.loadProfile();

      this.updateView();

      this.selected = null;
      this.editor = '';
      this.navigationUrl = '';

      this.profileForm = Object.fromEntries(

        this.profileFields.map(
          key => [
            key,
            this.profile[key] ?? ''
          ]
        )

      );

      await this.loadSection();

    } catch (error) {

      this.pageLoadError = this.error(error);

      this.notify(
        this.pageLoadError,
        true
      );

    } finally {

      this.loading = false;

      this.updateView();
    }
  }

  // ==========================================
  // SIDEBAR AND CARD NAVIGATION
  // ==========================================

  async open(section: string): Promise<void> {

    if (this.loading || this.busy) {
      return;
    }

    this.stopGps();
    this.clearNotices();

    this.active = section;

    this.selected = null;
    this.editor = '';
    this.search = '';
    this.navigationUrl = '';

    window.scrollTo({
      top: 0,
      behavior: 'auto'
    });

    this.loading = true;
    this.pageLoadError = '';

    this.updateView();

    try {

      if (!this.profile) {

        this.profile = await this.loadProfile();
      }

      this.updateView();

      await this.loadSection();

    } catch (error) {

      this.pageLoadError = this.error(error);

      this.notify(
        this.pageLoadError,
        true
      );

    } finally {

      this.loading = false;

      this.updateView();
    }
  }

  // Scroll directly to the availability control.
  async goToAvailability(): Promise<void> {
    if (this.loading || this.busy) return;

    if (this.active !== 'Overview') {
      await this.open('Overview');
    }

    if (this.destroyed || this.active !== 'Overview' || !this.profile) {
      return;
    }

    requestAnimationFrame(() => {
      if (this.destroyed || this.active !== 'Overview') return;
      document.getElementById('delivery-availability')
        ?.scrollIntoView({ behavior: 'smooth', block: 'center' });
    });
  }

  // ==========================================
  // LOAD EACH DASHBOARD SECTION
  // ==========================================

  private async loadSection(): Promise<void> {

    if (!this.profile) {
      return;
    }

    // ======================================
    // OVERVIEW - PARALLEL API CALLS
    // ======================================

    if (this.active === 'Overview') {

      this.ordersReady = false;

      this.orders = [];
      this.earnings = null;
      this.ratings = null;

      this.updateView();

      const failures: string[] = [];

      await Promise.all([

        // Assigned orders

        this.api(
          'GET',
          this.partner('/assigned-orders')
        )

          .then(result => {

            if (!Array.isArray(result)) {

              throw new Error(
                'Invalid assigned-orders response.'
              );
            }

            this.orders = result.map(
              assignment => this.clean(assignment)
            );

            this.ordersReady = true;

            if (
              this.gpsAssignmentId !== null &&
              !this.orders.some(

                assignment =>

                  assignment.id === this.gpsAssignmentId &&

                  this.isActive(assignment)

              )
            ) {

              this.stopGps();
            }

          })

          .catch(error => {

            failures.push(

              'Assigned orders: ' +

              this.error(error)

            );

          })

          .finally(() => this.updateView()),

        // Earnings

        this.api(
          'GET',
          this.partner('/earnings')
        )

          .then(result => {

            this.earnings = result;

          })

          .catch(error => {

            failures.push(

              'Earnings: ' +

              this.error(error)

            );

          })

          .finally(() => this.updateView()),

        // Ratings

        this.api(
          'GET',
          this.partner('/ratings')
        )

          .then(result => {

            this.ratings = result;

          })

          .catch(error => {

            failures.push(

              'Ratings: ' +

              this.error(error)

            );

          })

          .finally(() => this.updateView())

      ]);

      if (failures.length) {

        this.pageLoadError =
          failures.join(' | ');

        this.notify(

          'Some overview metrics could not be loaded. Refresh to retry.',

          true,

          'metrics'

        );
      }
    }

    // ======================================
    // ASSIGNED ORDERS
    // ======================================

    else if (this.active === 'Assigned orders') {

      this.ordersReady = false;
      this.orders = [];

      const result = await this.api(

        'GET',

        this.partner('/assigned-orders')

      );

      if (!Array.isArray(result)) {

        throw new Error(
          'Invalid assigned-orders response.'
        );
      }

      this.orders = result.map(

        assignment => this.clean(assignment)

      );

      this.ordersReady = true;

      if (
        this.gpsAssignmentId !== null &&

        !this.orders.some(

          assignment =>

            assignment.id === this.gpsAssignmentId &&

            this.isActive(assignment)

        )
      ) {

        this.stopGps();
      }
    }

    // ======================================
    // DELIVERY HISTORY
    // ======================================

    else if (this.active === 'Delivery history') {

      if (

        (this.fromDate && !this.toDate) ||

        (!this.fromDate && this.toDate) ||

        this.fromDate > this.toDate

      ) {

        throw new Error(

          'Select both valid dates or leave both blank.'

        );
      }

      let params = new HttpParams();

      if (this.fromDate && this.toDate) {

        params = params

          .set('fromDate', this.fromDate)

          .set('toDate', this.toDate);
      }

      this.history = [];

      const result = await this.api(

        'GET',

        this.partner('/history'),

        undefined,

        params

      );

      this.history = result.map(

        (assignment: any) => this.clean(assignment)

      );
    }

    // ======================================
    // EARNINGS
    // ======================================

    else if (this.active === 'Earnings') {

      this.earnings = null;

      this.earnings = await this.api(

        'GET',

        this.partner('/earnings')

      );
    }

    // ======================================
    // RATINGS
    // ======================================

    else if (this.active === 'Ratings') {

      this.ratings = null;

      this.ratings = await this.api(

        'GET',

        this.partner('/ratings')

      );
    }

    // ======================================
    // PROFILE
    // ======================================

    else if (this.active === 'My profile') {

      this.profileForm = Object.fromEntries(

        this.profileFields.map(

          key => [

            key,

            this.profile[key] ?? ''

          ]

        )

      );
    }
  }

  // ==========================================
  // DELIVERY HISTORY FILTERS
  // ==========================================

  async applyHistory(): Promise<void> {

    if (this.loading || this.busy) {
      return;
    }

    this.clearNotice('history');

    this.loading = true;

    try {

      await this.loadSection();

      setTimeout(() => {

        document
          .getElementById('history-results')
          ?.scrollIntoView({
            behavior: 'smooth'
          });

      }, 50);

    } catch (error) {

      this.notify(

        this.error(error),

        true,

        'history'

      );

    } finally {

      this.loading = false;

      this.updateView();
    }
  }

  // ==========================================
  // VIEW ORDER DETAILS
  // ==========================================

  async details(row: any): Promise<void> {

    if (this.busy || this.loading) {
      return;
    }

    this.clearNotice('orders');

    this.busy = true;

    try {

      if (

        this.gpsAssignmentId !== null &&

        this.gpsAssignmentId !== row.id

      ) {

        this.stopGps();
      }

      this.selected = this.clean(

        await this.api(

          'GET',

          '/assignments/' + row.id

        )

      );

      this.editor = '';
      this.navigationUrl = '';

      this.clearNotice('trip');

      setTimeout(() => {

        document
          .getElementById('trip-details')
          ?.scrollIntoView({
            behavior: 'smooth'
          });

      }, 50);

    } catch (error) {

      this.notify(

        this.error(error),

        true,

        'orders'

      );

    } finally {

      this.busy = false;

      this.updateView();
    }
  }

  // ==========================================
  // COMMON UPDATE OPERATION
  // ==========================================

  async action(

    method: string,

    path: string,

    body: any,

    message: string,

    scope: string

  ): Promise<void> {

    if (this.busy || this.loading) {
      return;
    }

    this.busy = true;

    this.clearNotice(scope);

    try {

      const result = await this.api(

        method,

        path,

        body

      );

      if (path.startsWith('/assignments/')) {

        this.selected = this.clean(result);

        this.editor = '';
        this.navigationUrl = '';
        this.otp = '';

        this.codCollected = false;

        if (

          this.selected &&

          !this.isActive(this.selected) &&

          this.gpsAssignmentId === this.selected.id

        ) {

          this.stopGps();
        }

      } else {

        this.profile = result;

        if (!this.profile.availableForOrders) {

          this.stopGps();
        }

        if (scope === 'profile') {

          this.profileForm = Object.fromEntries(

            this.profileFields.map(

              key => [

                key,

                this.profile[key] ?? ''

              ]

            )

          );
        }
      }

      try {

        this.pageLoadError = '';

        if (path.startsWith('/assignments/')) {

          this.profile = await this.loadProfile();
        }

        await this.loadSection();

        this.notify(

          message,

          false,

          scope

        );

      } catch (error) {

        this.notify(

          message +

          ' Could not refresh records: ' +

          this.error(error),

          true,

          scope

        );
      }

    } catch (error) {

      this.notify(

        this.error(error),

        true,

        scope

      );

    } finally {

      this.busy = false;

      this.updateView();
    }
  }

  // ==========================================
  // ONLINE / OFFLINE AVAILABILITY
  // ==========================================

  availability(): void {

    if (!this.profile) {
      return;
    }

    const next =
      !this.profile.availableForOrders;

    void this.action(

      'PATCH',

      this.partner('/availability'),

      {

        availableForOrders: next

      },

      next

        ? 'Availability updated. You are online.'

        : 'Availability updated. You are offline.',

      'availability'

    );
  }

  // ==========================================
  // ACCEPT DELIVERY
  // ==========================================

  accept(): void {

    if (this.selected?.status !== 'ASSIGNED') {
      return;
    }

    void this.action(

      'POST',

      this.assignment('/accept'),

      {

        accept: true

      },

      'Delivery accepted.',

      'trip'

    );
  }

  // ==========================================
  // OPEN ACTION FORM
  // ==========================================

  startEdit(type: string): void {

    this.editor = type;

    this.eta =
      this.selected?.estimatedArrivalMinutes ?? null;

    this.distance = null;

    this.note = '';
    this.reason = '';
    this.otp = '';

    this.codCollected = false;
  }

  // ==========================================
  // REJECT DELIVERY
  // ==========================================

  reject(): void {

    if (this.selected?.status !== 'ASSIGNED') {
      return;
    }

    if (!this.reason.trim()) {

      this.notify(

        'Enter a reason for declining.',

        true,

        'trip'

      );

      return;
    }

    void this.action(

      'POST',

      this.assignment('/accept'),

      {

        accept: false,

        rejectionReason: this.reason.trim()

      },

      'Assignment declined.',

      'trip'

    );
  }

  // ==========================================
  // DELIVERY STATUS TRANSITIONS
  // ==========================================

  get nextStatus(): string {

    const transitions: Record<string, string> = {

      ACCEPTED: 'PICKED_UP',

      PICKED_UP: 'IN_TRANSIT',

      IN_TRANSIT: 'NEAR_DESTINATION'

    };

    return transitions[this.selected?.status] || '';
  }

  advance(): void {

    if (!this.nextStatus) {
      return;
    }

    void this.action(

      'PATCH',

      this.assignment('/status'),

      {

        status: this.nextStatus

      },

      'Delivery status updated.',

      'trip'

    );
  }

  // ==========================================
  // UPDATE ESTIMATED ARRIVAL TIME
  // ==========================================

  updateEta(): void {

    if (

      !this.eta ||

      !Number.isInteger(this.eta) ||

      this.eta < 1 ||

      (
        this.distance !== null &&
        this.distance < 0
      )

    ) {

      this.notify(

        'Enter a valid ETA and distance.',

        true,

        'trip'

      );

      return;
    }

    void this.action(

      'PATCH',

      this.assignment('/eta'),

      {

        estimatedArrivalMinutes: this.eta,

        remainingDistanceKm: this.distance,

        trafficReason: this.reason

      },

      'ETA updated.',

      'trip'

    );
  }

  // ==========================================
  // DELIVERY NOTES
  // ==========================================

  updateNotes(): void {

    if (!this.note.trim()) {

      this.notify(

        'Enter a delivery note.',

        true,

        'trip'

      );

      return;
    }

    void this.action(

      'PATCH',

      this.assignment('/notes'),

      {

        note: this.note.trim(),

        appendToExisting: true

      },

      'Note saved.',

      'trip'

    );
  }

  // ==========================================
  // VERIFY DELIVERY OTP
  // ==========================================

  verifyOtp(): void {

    if (

      !/^\d{4}$/.test(this.otp) ||

      this.selected?.status !== 'NEAR_DESTINATION'

    ) {

      this.notify(

        'Enter the customer’s four-digit OTP when near the destination.',

        true,

        'trip'

      );

      return;
    }

    void this.action(

      'POST',

      this.assignment('/verify-otp'),

      {

        otp: this.otp

      },

      'Customer OTP verified.',

      'trip'

    );
  }

  // ==========================================
  // COMPLETE DELIVERY
  // ==========================================

  complete(): void {

    if (

      !this.selected?.otpVerified ||

      this.selected.status !== 'NEAR_DESTINATION' ||

      (

        this.selected.cashOnDelivery &&

        !this.codCollected

      )

    ) {

      this.notify(

        'Verify the OTP and confirm any required cash collection.',

        true,

        'trip'

      );

      return;
    }

    if (

      !confirm(
        'Confirm that the order has been handed to the customer?'
      )

    ) {

      return;
    }

    void this.action(

      'POST',

      this.assignment('/complete'),

      {

        codCollected: this.codCollected,

        collectedAmount:

          this.selected.cashOnDelivery

            ? this.selected.codAmountToCollect

            : null,

        handoverNote: this.note

      },

      'Delivery completed.',

      'trip'

    );
  }

  // ==========================================
  // GOOGLE MAPS NAVIGATION
  // ==========================================

  async navigate(): Promise<void> {

    if (

      this.busy ||

      this.loading ||

      !this.selected

    ) {

      return;
    }

    this.busy = true;

    try {

      const result = await this.api(

        'GET',

        this.assignment('/navigation')

      );

      const url = new URL(
        result.turnByTurnNavigationUrl
      );

      const allowedHosts = [

        'www.google.com',

        'maps.google.com',

        'google.com',

        'maps.app.goo.gl'

      ];

      if (

        url.protocol !== 'https:' ||

        !allowedHosts.includes(url.hostname)

      ) {

        throw new Error(
          'Invalid navigation URL.'
        );
      }

      this.navigationUrl = url.href;

    } catch (error) {

      this.notify(

        this.error(error),

        true,

        'trip'

      );

    } finally {

      this.busy = false;

      this.updateView();
    }
  }

  // ==========================================
  // START GPS TRACKING
  // ==========================================

  startGps(): void {

    if (

      !this.profile ||

      !this.profile.availableForOrders ||

      !this.selected ||

      !this.isActive(this.selected) ||

      this.watchId !== null

    ) {

      return;
    }

    if (!navigator.geolocation) {

      this.notify(

        'Location is not supported.',

        true,

        'trip'

      );

      return;
    }

    this.gpsAssignmentId = this.selected.id;

    this.gpsMessage =
      'Waiting for location permission…';

    let last = 0;

    this.watchId =

      navigator.geolocation.watchPosition(

        async position => {

          if (

            this.destroyed ||

            this.watchId === null ||

            this.gpsBusy ||

            Date.now() - last < 10000

          ) {

            return;
          }

          last = Date.now();

          this.gpsBusy = true;

          try {

            await this.api(

              'PATCH',

              this.partner('/gps'),

              {

                latitude:
                  position.coords.latitude,

                longitude:
                  position.coords.longitude,

                activeAssignmentId:
                  this.gpsAssignmentId,

                speedKmph:

                  position.coords.speed == null

                    ? null

                    : position.coords.speed * 3.6

              }

            );

            if (this.watchId !== null) {

              this.gpsMessage =

                'Location sent at ' +

                new Date()
                  .toLocaleTimeString(

                    'en-IN',

                    {

                      hour12: true,

                      timeZone: 'Asia/Kolkata',

                      hour: '2-digit',

                      minute: '2-digit'

                    }

                  )
                  .toUpperCase();
            }

          } catch (error) {

            this.notify(

              this.error(error) +

              ' — location sharing stopped.',

              true,

              'trip'

            );

            this.stopGps();

          } finally {

            this.gpsBusy = false;

            this.updateView();
          }

        },

        error => {

          this.notify(

            error.message,

            true,

            'trip'

          );

          this.stopGps();
        },

        {

          enableHighAccuracy: true,

          maximumAge: 5000,

          timeout: 20000

        }

      );
  }

  // ==========================================
  // STOP GPS TRACKING
  // ==========================================

  stopGps(clear = true): void {

    if (this.watchId !== null) {

      navigator.geolocation.clearWatch(
        this.watchId
      );
    }

    this.watchId = null;

    this.gpsAssignmentId = null;

    if (clear) {

      this.gpsMessage =
        'Location sharing is off.';
    }

    this.updateView();
  }

  // ==========================================
  // UPDATE DELIVERY PARTNER PROFILE
  // ==========================================

  saveProfile(): void {

    if (

      !this.profileForm.fullName?.trim() ||

      !this.profileForm.phone?.trim() ||

      !this.profileForm.vehicleNumber?.trim()

    ) {

      this.notify(

        'Name, phone and vehicle number are required.',

        true,

        'profile'

      );

      return;
    }

    void this.action(

      'PUT',

      this.partner('/profile'),

      this.profileForm,

      'Profile updated.',

      'profile'

    );
  }

  // ==========================================
  // CHECK ACTIVE DELIVERY STATUS
  // ==========================================

  isActive(assignment: any): boolean {

    return [

      'ASSIGNED',

      'ACCEPTED',

      'PICKED_UP',

      'IN_TRANSIT',

      'NEAR_DESTINATION'

    ].includes(

      assignment?.status

    );
  }

  // ==========================================
  // SEARCH AND FILTER
  // ==========================================

  filtered(rows: any[]): any[] {

    const query =
      this.search.toLowerCase().trim();

    return rows.filter(

      assignment => [

        assignment.deliveryCode,

        assignment.referenceOrderId,

        assignment.customerName,

        assignment.status,

        assignment.dropAddress

      ].some(

        value => String(value ?? '')

          .toLowerCase()

          .includes(query)

      )

    );
  }

  // ==========================================
  // FORMAT FIELD LABELS
  // ==========================================

  label(key: string): string {

    return key

      .replace(
        /([a-z0-9])([A-Z])/g,
        '$1 $2'
      )

      .replace(/_/g, ' ')

      .replace(
        /^./,
        value => value.toUpperCase()
      );
  }

  // ==========================================
  // INDIAN CURRENCY FORMAT
  // ==========================================

  money(value: any): string {

    if (value == null) {
      return '—';
    }

    return new Intl.NumberFormat(

      'en-IN',

      {

        style: 'currency',

        currency: 'INR'

      }

    ).format(

      Number(value)

    );
  }

  // ==========================================
  // DISPLAY VALUE FORMAT
  // ==========================================

  display(value: any): string {

    if (

      typeof value === 'string' &&

      /^\d{4}-\d{2}-\d{2}/.test(value)

    ) {

      return this.fmtDate(value);
    }

    return value == null || value === ''

      ? '—'

      : typeof value === 'boolean'

        ? value

          ? 'Yes'

          : 'No'

        : String(value).replace(

            /^[A-Z_]+$/,

            text => text.replace(/_/g, ' ')

          );
  }

  // ==========================================
  // DETAILS FIELD DISPLAY
  // ==========================================

  entries(object: any): [string, any][] {

    return Object.entries(

      object || {}

    ).filter(

      ([key, value]) =>

        ![

          'deliveryOtp',

          'trackingLogs',

          'partnerId',

          'partnerCode',

          'partnerName',

          'partnerPhone'

        ].includes(key) &&

        (

          typeof value !== 'object' ||

          value === null

        )

    );
  }

  // ==========================================
  // SECURE LOGOUT
  // ==========================================

  logout(): void {

    this.stopGps();

    this.clearNotices();

    this.auth.logout();
  }

}
