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

import {
  takeUntilDestroyed
} from '@angular/core/rxjs-interop';

import {
  Subject,
  catchError,
  map,
  of,
  startWith,
  switchMap
} from 'rxjs';

import {
  AdminService
} from '../../../core/services/admin.service';

import {
  AuthService
} from '../../../core/services/auth.service';

import {
  environment
} from '../../../../environments/environment';

// ==================================================
// DASHBOARD PERIOD TYPES
// ==================================================

type DashboardPeriod = '7' | '30' | '90' | 'year';

@Component({
  selector: 'app-admin-dashboard',

  standalone: true,

  imports: [
    CommonModule,
    FormsModule,
    RouterLink
  ],

  templateUrl: './admin-dashboard.component.html',

  styleUrl: './admin-dashboard.component.css'
})
export class AdminDashboardComponent implements OnInit {

  // ==================================================
  // SERVICES
  // ==================================================

  readonly api = inject(AdminService);

  private auth = inject(AuthService);

  private destroy = inject(DestroyRef);

  private reload = new Subject<void>();

  // ==================================================
  // PERSISTENT DASHBOARD PERIOD
  // ==================================================

  private readonly PERIOD_STORAGE_KEY =
    'gk_admin_dashboard_period';

  private selectedRange: DashboardPeriod =
    this.restorePeriod();

  get range(): DashboardPeriod {
    return this.selectedRange;
  }

  set range(value: DashboardPeriod) {

    if (!this.isValidPeriod(value)) {
      return;
    }

    this.selectedRange = value;

    try {

      sessionStorage.setItem(
        this.PERIOD_STORAGE_KEY,
        value
      );

    } catch {
      // Keep the selected period in memory
      // if browser storage is unavailable.
    }
  }

  private isValidPeriod(
    value: unknown
  ): value is DashboardPeriod {

    return (
      value === '7' ||
      value === '30' ||
      value === '90' ||
      value === 'year'
    );
  }

  private restorePeriod(): DashboardPeriod {

    try {

      const savedPeriod = sessionStorage.getItem(
        this.PERIOD_STORAGE_KEY
      );

      if (this.isValidPeriod(savedPeriod)) {
        return savedPeriod;
      }

    } catch {
      // Use the default when storage is unavailable.
    }

    return '30';
  }

  // ==================================================
  // DASHBOARD STATE
  // ==================================================

  loading = signal(true);

  error = signal('');

  data = this.api.snapshot;

  private images = signal(
    new Map<string, string>()
  );

  // ==================================================
  // CURRENCY AND NUMBER FORMATTING
  // ==================================================

  readonly money = new Intl.NumberFormat(
    'en-IN',
    {
      style: 'currency',
      currency: 'INR',
      maximumFractionDigits: 2
    }
  );

  readonly count = new Intl.NumberFormat('en-IN');

  // ==================================================
  // QUICK ACTIONS
  // ==================================================

  readonly quick = [

    {
      label: 'Manage Orders',
      path: 'orders',
      icon: '▤'
    },

    {
      label: 'Manage Menu',
      path: 'menu-management',
      icon: '▣'
    },

    {
      label: 'Reservations',
      path: 'reservations-tables',
      icon: '▦'
    },

    {
      label: 'Payments',
      path: 'payments-refunds',
      icon: '₹'
    },

    {
      label: 'View Reports',
      path: 'reports-analytics',
      icon: '▥'
    }

  ];

  // ==================================================
  // ORDER STATUS COLORS
  // ==================================================

  readonly colors = [
    '#ba7b22',
    '#3c8797',
    '#d9a336',
    '#78985a',
    '#637dc1',
    '#2b844e',
    '#bc4a48'
  ];

  // ==================================================
  // ORDER STATUS STATISTICS
  // ==================================================

  readonly statuses = computed(() => {

    const entries = Object.entries(
      this.data()?.statuses ?? {}
    );

    const total = entries.reduce(
      (sum, [, value]) => sum + value,
      0
    );

    return entries.map(
      ([key, value], index) => ({

        key,

        value,

        label: this.humanize(key),

        color:
          this.colors[index % this.colors.length],

        percent:
          total ? (100 * value) / total : 0

      })
    );

  });

  // ==================================================
  // ORDER STATUS DONUT CHART
  // ==================================================

  readonly donut = computed(() => {

    let position = 0;

    const segments = this.statuses()
      .filter(status => status.value > 0)
      .map(status => {

        const beginning = position;

        position += status.percent;

        return (
          status.color +
          ' ' +
          beginning +
          '% ' +
          position +
          '%'
        );

      });

    return segments.length

      ? 'conic-gradient(' +
        segments.join(',') +
        ')'

      : '#e5dfd3';

  });

  // ==================================================
  // REVENUE CHART
  // ==================================================

  readonly chart = computed(() => {

    const points =
      this.data()?.revenuePoints ?? [];

    const min = Math.min(
      0,
      ...points.map(point => point.amount)
    );

    const max = Math.max(
      1,
      ...points.map(point => point.amount)
    );

    const y = (value: number): number =>

      12 +
      ((max - value) / (max - min)) * 146;

    const x = (index: number): number =>

      points.length <= 1

        ? 350

        : 75 +
          (index / (points.length - 1)) * 597;

    const coords = points.map(
      (point, index) => ({

        x: x(index),

        y: y(point.amount),

        ...point

      })
    );

    const ticks = Array.from(

      { length: 5 },

      (_, index) => ({

        y: 12 + (index * 146) / 4,

        value:
          max -
          (index * (max - min)) / 4

      })

    );

    const stride = Math.max(
      1,
      Math.ceil(points.length / 6)
    );

    return {

      coords,

      ticks,

      zero: y(0),

      line: coords
        .map(point => point.x + ',' + point.y)
        .join(' '),

      labels: coords.filter(

        (_, index) =>

          index % stride === 0 ||

          index === coords.length - 1

      )

    };

  });

  // ==================================================
  // ADMINISTRATOR NAME
  // ==================================================

  get name(): string {

    const profile = this.api.profile();

    return (

      [
        profile?.firstName,
        profile?.lastName
      ]
        .filter(Boolean)
        .join(' ')

      ||

      this.auth.session()?.fullName

      ||

      'Administrator'

    );

  }

  // ==================================================
  // COMPONENT INITIALIZATION
  // ==================================================

  ngOnInit(): void {

    // Load existing menu images.

    this.api.getCatalogue()

      .pipe(
        takeUntilDestroyed(this.destroy)
      )

      .subscribe({

        next: items => {

          this.images.set(

            new Map(

              items.map(item => [

                this.key(item.name),

                item.image

              ])

            )

          );

        },

        error: () => {
          // Dashboard can work without menu images.
        }

      });

    // Load dashboard statistics.

    this.reload

      .pipe(

        startWith(undefined),

        switchMap(() => {

          this.loading.set(true);

          this.error.set('');

          this.api.snapshot.set(null);

          const { start, end } = this.dates();

          return this.api

            .getDashboard(start, end)

            .pipe(

              map(() => ''),

              catchError(error => of(

                error?.status === 403

                  ? 'You do not have administrator access.'

                  : error?.status === 404

                    ? 'Dashboard API not found.'

                    : 'Could not load dashboard data. Check the backend connection and try again.'

              ))

            );

        }),

        takeUntilDestroyed(this.destroy)

      )

      .subscribe(message => {

        this.error.set(message);

        this.loading.set(false);

      });

  }

  // ==================================================
  // MANUAL REFRESH
  // ==================================================

  refresh(): void {

    // Refresh only the dashboard data.
    // Do not reset the selected period.

    this.reload.next();

  }

  // ==================================================
  // DATE RANGE CALCULATION
  // ==================================================

  private dates(): {
    start: string;
    end: string;
  } {

    const endParts = new Intl.DateTimeFormat(

      'en-CA',

      {

        timeZone: 'Asia/Kolkata',

        year: 'numeric',

        month: '2-digit',

        day: '2-digit'

      }

    ).formatToParts(new Date());

    const part = (type: string): string =>

      endParts.find(
        item => item.type === type
      )?.value || '';

    const endDate =

      part('year') +

      '-' +

      part('month') +

      '-' +

      part('day');

    const startDate = new Date(

      endDate + 'T00:00:00Z'

    );

    if (this.range === 'year') {

      startDate.setUTCMonth(0, 1);

    } else {

      startDate.setUTCDate(

        startDate.getUTCDate() -

        Number(this.range) +

        1

      );

    }

    return {

      start:
        startDate.toISOString().slice(0, 10),

      end:
        endDate

    };

  }

  // ==================================================
  // FORMAT ORDER STATUS
  // ==================================================

  humanize(value: string): string {

    return value

      .toLowerCase()

      .replace(/_/g, ' ')

      .replace(
        /\b\w/g,
        character => character.toUpperCase()
      );

  }

  // ==================================================
  // NORMALIZE MENU IMAGE NAME
  // ==================================================

  private key(value: string): string {

    return value

      .toLowerCase()

      .replace(/[^a-z0-9]/g, '');

  }

  // ==================================================
  // RESOLVE MENU IMAGES
  // ==================================================

  image(

    name: string,

    url: string | null

  ): string {

    const localImage =
      this.images().get(this.key(name));

    if (localImage?.startsWith('assets/')) {

      return localImage;

    }

    if (url && /^\/?assets\//.test(url)) {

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

  // ==================================================
  // BROKEN IMAGE FALLBACK
  // ==================================================

  hideBroken(event: Event): void {

    const image =
      event.target as HTMLImageElement;

    image.style.display = 'none';

  }

  // ==================================================
  // SERVER UPTIME
  // ==================================================

  uptime(seconds: number): string {

    const days = Math.floor(
      seconds / 86400
    );

    const hours = Math.floor(
      (seconds % 86400) / 3600
    );

    const minutes = Math.floor(
      (seconds % 3600) / 60
    );

    return (

      days + 'd ' +

      hours + 'h ' +

      minutes + 'm'

    );

  }

}