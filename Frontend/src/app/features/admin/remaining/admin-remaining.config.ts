export interface Field {
  key: string;
  type?: string;
  options?: string[];
  required?: boolean;
  default?: any;
}

export interface Action {
  label: string;
  method: string;
  path: string;
  fields?: Field[];
  states?: string[];
  query?: boolean;
  prefill?: boolean;
  download?: string;
  text?: boolean;
}

export interface Section {
  title: string;
  path: string;
  columns?: string[];
  listKey?: string;
  params?: Field[];
  actions?: Action[];
  rowActions?: Action[];
  cards?: { key: string; label: string }[];
  note?: string;
}

interface Page {
  title: string;
  description: string;
  sections: Section[];
}

const f = (
  key: string,
  type = 'text',
  required = false,
  options?: string[],
  value?: any
): Field => ({
  key,
  type,
  required,
  options,
  default: value
});

const choose = (
  key: string,
  options: string[],
  required = true
) => f(key, 'text', required, options);

const a = (
  label: string,
  method: string,
  path: string,
  fields: Field[] = [],
  extra: Partial<Action> = {}
): Action => ({
  label,
  method,
  path,
  fields,
  ...extra
});

const s = (
  title: string,
  path: string,
  columns: string[] = [],
  extra: Partial<Section> = {}
): Section => ({
  title,
  path,
  columns,
  ...extra
});

const fields = (keys: string) =>
  keys.split(' ').map(k => f(k));

const numeric = (keys: string) =>
  keys.split(' ').map(k => f(k, 'number', true));

const types = [
  'STANDARD',
  'BOOTH',
  'WINDOW_VIEW',
  'ROOFTOP',
  'OUTDOOR',
  'PRIVATE_DINING',
  'VIP'
];

const tableStatus = [
  'AVAILABLE',
  'OCCUPIED',
  'RESERVED',
  'OUT_OF_SERVICE'
];

const tableFields = [
  f('tableNumber', 'text', true),
  f('capacity', 'number', true),
  choose('tableType', types),
  choose('status', tableStatus),
  f('locationDescription')
];

const date = [
  f('startDate', 'date'),
  f('endDate', 'date')
];

const reservation = '/reserve-table';
const payment = '/payments';
const reports = '/admin/reports';
const kitchen = '/kitchen/orders';
const support = '/admin/support';
const cms = '/admin/cms';
const settings = '/admin/settings';

const report = (
  title: string,
  path: string,
  key?: string,
  columns?: string[],
  params: Field[] = date,
  exportType?: string
) => s(title, reports + path, columns, {
  listKey: key,
  params,
  actions: exportType
    ? ['pdf', 'excel'].map(ext =>
        a(
          'Export ' + ext.toUpperCase(),
          'GET',
          reports + '/export/' + ext,
          [
            f('reportType', 'text', true, undefined, exportType),
            ...date
          ],
          {
            query: true,
            download: 'report.' + (ext === 'excel' ? 'xlsx' : 'pdf')
          }
        )
      )
    : []
});

const editSingle = (
  title: string,
  path: string,
  fs: Field[],
  readPath = path
) => s(title, readPath, [], {
  actions: [
    a('Edit ' + title, 'PUT', path, fs, {
      prefill: true
    })
  ]
});

const crud = (
  title: string,
  path: string,
  cols: string[],
  fs: Field[]
) => s(title, path, cols, {
  actions: [
    a('Add ' + title, 'POST', path, fs)
  ],
  rowActions: [
    a('Edit', 'PUT', path + '/:id', fs),
    a('Delete', 'DELETE', path + '/:id')
  ]
});

export const PAGES: Record<number, Page> = {

  // ==========================================
  // RESERVATIONS & TABLES
  // ==========================================

  7: {
    title: 'Reservations & Tables',
    description:
      'Manage dining bookings, table capacity and availability.',

    sections: [

      s(
        'Reservations',
        reservation,
        [
          'id',
          'customerId',
          'reservationDate',
          'displayTime',
          'numberOfGuests',
          'tableNumber',
          'status'
        ],
        {
          cards: [
            { key: 'PENDING', label: 'Pending' },
            { key: 'CONFIRMED', label: 'Confirmed' },
            { key: 'CHECKED_IN', label: 'Checked in' },
            { key: 'COMPLETED', label: 'Completed' },
            { key: 'CANCELLED', label: 'Cancelled' }
          ],

          rowActions: [

            a(
              'Confirm',
              'PUT',
              reservation + '/:id/confirm',
              [],
              { states: ['PENDING'] }
            ),

            a(
              'Auto allocate',
              'POST',
              reservation + '/:id/auto-allocate',
              [],
              { states: ['PENDING'] }
            ),

            a(
              'View QR',
              'GET',
              reservation + '/:id/qr',
              [],
              { states: ['CONFIRMED'] }
            ),

            a(
              'Check in',
              'PUT',
              reservation + '/:id/check-in',
              [],
              { states: ['CONFIRMED'] }
            ),

            a(
              'Complete',
              'PUT',
              reservation + '/:id/complete',
              [],
              { states: ['CHECKED_IN'] }
            ),

            a(
              'Special request',
              'PUT',
              reservation + '/:id/special-request',
              [f('specialRequest', 'text', true)],
              { states: ['PENDING', 'CONFIRMED'] }
            ),

            a(
              'Cancel',
              'PUT',
              reservation + '/:id/cancel',
              [],
              { states: ['PENDING', 'CONFIRMED'] }
            )
          ]
        }
      ),

      crud(
        'Tables',
        '/tables',
        [
          'id',
          'tableNumber',
          'capacity',
          'tableType',
          'status',
          'locationDescription'
        ],
        tableFields
      ),

      s('Calendar', reservation + '/calendar', [], {
        params: date
      }),

      s('Capacity check', reservation + '/capacity-check', [], {
        params: [
          f('date', 'date', true),
          f('time', 'text', true),
          choose('tableType', types, false),
          f('guests', 'number', true)
        ],
        note: 'Enter time in 12-hour format, for example 07:30 PM.'
      }),

      s(
        'Time slots',
        reservation + '/time-slots',
        [
          'displayTime',
          'available',
          'remainingTables',
          'statusReason'
        ],
        {
          params: [
            f('date', 'date', true),
            choose('tableType', types, false),
            f('guestCount', 'number')
          ]
        }
      ),

      s(
        'Waitlist',
        '/waitlist',
        [
          'id',
          'customerName',
          'requestedDate',
          'displayTime',
          'numberOfGuests',
          'queuePosition',
          'status'
        ],
        {
          params: [f('date', 'date')],

          rowActions: [
            a(
              'Promote',
              'POST',
              '/waitlist/:id/promote',
              [],
              { states: ['WAITING', 'NOTIFIED'] }
            ),
            a(
              'Cancel',
              'PUT',
              '/waitlist/:id/cancel',
              [],
              { states: ['WAITING', 'NOTIFIED'] }
            )
          ]
        }
      )
    ]
  },

  // ==========================================
  // PAYMENTS & REFUNDS
  // ==========================================

  8: {
    title: 'Payments & Refunds',
    description:
      'Review customer transactions, gateway status, refunds and invoices.',

    sections: [

      s(
        'All transactions',
        '/admin/payment-transactions',
        [
          'id',
          'internalTransactionRef',
          'customerName',
          'status',
          'paymentMode',
          'amountPaid',
          'balanceDue',
          'totalRefundedAmount'
        ],
        {
          rowActions: [
            a('Status', 'GET', payment + '/:id/status'),

            a(
              'Invoice PDF',
              'GET',
              payment + '/:id/invoice/pdf',
              [],
              { download: 'invoice.pdf' }
            ),

            a(
              'Refund',
              'POST',
              payment + '/:id/refund',
              [
                f('refundAmount', 'number', true),
                f('reason', 'text', true)
              ]
            )
          ]
        }
      ),

      s(
        'Customer directory',
        '/admin/users?role=CUSTOMER',
        ['id', 'fullName', 'email', 'role', 'active'],
        {
          note:
            'Open Customer transactions and enter the customer ID shown here.'
        }
      ),

      s(
        'Customer transactions',
        payment + '/customer/:customerId/history',
        [
          'id',
          'internalTransactionRef',
          'orderType',
          'referenceOrderId',
          'paymentMode',
          'status',
          'amountPaid',
          'balanceDue',
          'totalRefundedAmount'
        ],
        {
          params: [f('customerId', 'number', true)],

          rowActions: [
            a('Status', 'GET', payment + '/:id/status'),

            a(
              'Invoice PDF',
              'GET',
              payment + '/:id/invoice/pdf',
              [],
              { download: 'invoice.pdf' }
            ),

            a(
              'Receipt',
              'GET',
              payment + '/:id/receipt/download',
              [],
              { download: 'receipt.pdf' }
            ),

            a('Email invoice', 'POST', payment + '/:id/invoice/email'),

            a(
              'Refund',
              'POST',
              payment + '/:id/refund',
              [
                f('refundAmount', 'number', true),
                f('reason', 'text', true)
              ]
            )
          ]
        }
      ),

      report(
        'Payment reconciliation',
        '/payments',
        undefined,
        undefined,
        date,
        'PAYMENTS'
      )
    ]
  },

  // ==========================================
  // REPORTS & ANALYTICS
  // ==========================================

  9: {
    title: 'Reports & Analytics',
    description:
      'Real revenue, sales, dish performance and customer statistics.',

    sections: [
      report(
        'Revenue',
        '/revenue',
        'salesBreakdown',
        ['periodLabel', 'grossRevenue', 'netRevenue', 'orderCount'],
        date,
        'REVENUE'
      ),

      report(
        'Daily sales',
        '/sales/daily',
        'salesBreakdown',
        ['periodLabel', 'grossRevenue', 'netRevenue', 'orderCount'],
        [f('date', 'date')],
        'DAILY_SALES'
      ),

      report(
        'Weekly sales',
        '/sales/weekly',
        'salesBreakdown',
        ['periodLabel', 'grossRevenue', 'netRevenue', 'orderCount'],
        [f('weekStartDate', 'date')],
        'WEEKLY_SALES'
      ),

      report(
        'Monthly sales',
        '/sales/monthly',
        'salesBreakdown',
        ['periodLabel', 'grossRevenue', 'netRevenue', 'orderCount'],
        [f('year', 'number'), f('month', 'number')],
        'MONTHLY_SALES'
      ),

      report(
        'Best-selling dishes',
        '/menu/best-selling',
        'bestSellingFood',
        ['itemName', 'category', 'unitsSold', 'revenueGenerated'],
        date,
        'BEST_SELLING'
      ),

      report(
        'Customers', '/customers',
        'customerAnalytics.topRepeatCustomers', ['customerId', 'customerName', 'orderCount', 'totalSpent', 'lastOrderAt'], date, 'CUSTOMERS'
      ),

      report(
        'Orders', '/orders',
        undefined, ['status', 'orderCount', 'revenue'], date, 'ORDERS'
      ),

      report(
        'Reservations', '/reservations',
        undefined, ['status', 'count'], date, 'RESERVATIONS'
      ),

      report(
        'Deliveries', '/deliveries',
        undefined, ['status', 'count'], date, 'DELIVERIES'
      ),

      report(
        'Peak hours',
        '/peak-hours',
        'peakHours',
        ['hourWindow', 'orderCount', 'revenue'], date, 'PEAK_HOURS'
      )
    ]
  },

  // ==========================================
  // KITCHEN MANAGEMENT
  // ==========================================

  10: {
    title: 'Kitchen Management',
    description: 'Monitor the live queue and preparation workflow.',

    sections: [

      s(
        'Live kitchen dashboard',
        '/kitchen/dashboard',
        [
          'id',
          'kotNumber',
          'orderType',
          'referenceOrderId',
          'orderItemsSummary',
          'priority',
          'status',
          'estimatedPrepMinutes',
          'remainingMinutes'
        ],
        {
          listKey: 'activeQueuePreview',
          note: 'Verified delivery checkouts appear as KOT-CHECKOUT-<order ID>. Accept, prepare, ready and pack; delivery handover is separate. If a ticket is not in this preview, open Queue overview.',

          cards: [
            { key: 'newOrdersCount', label: 'New' },
            { key: 'preparingOrdersCount', label: 'Preparing' },
            { key: 'readyOrdersCount', label: 'Ready' },
            { key: 'delayedOrdersCount', label: 'Delayed' }
          ],

          rowActions: [

            ...([
              ['Accept', 'accept', 'NEW'],
              ['Prepare', 'preparing', 'ACCEPTED'],
              ['Ready', 'ready', 'PREPARING'],
              ['Pack', 'packed', 'READY'],
              ['Serve', 'served', 'READY,PACKED']
            ]).map(([label, path, states]) =>
              a(
                label,
                'POST',
                kitchen + '/:id/' + path,
                [],
                { states: states.split(',') }
              )
            ),

            a(
              'Priority',
              'PATCH',
              kitchen + '/:id/priority',
              [
                choose('priority', ['LOW', 'NORMAL', 'HIGH', 'URGENT']),
                f('reason')
              ]
            ),

            a(
              'ETA',
              'PATCH',
              kitchen + '/:id/eta',
              [
                f('estimatedPrepMinutes', 'number', true),
                f('reason')
              ]
            ),

            a('Timeline', 'GET', kitchen + '/:id/timeline')
          ]
        }
      ),

      // Verified dining bookings have a separate lifecycle from delivery KOTs.
      s(
        'Dining Orders',
        '/dine-in-orders/kitchen-queue',
        [
          'orderNumber', 'reservationId', 'tableNumber', 'scheduledAt',
          'items', 'estimatedPrepMinutes', 'advancePaidAmount',
          'remainingBalanceAmount', 'reservationStatus', 'status'
        ],
        {
          note: 'Only eligible dining orders enter this queue. Coordinate preparation with the reservation time. Ready orders remain here until served; check in the guest at the assigned table first.',
          rowActions: [
            a('Mark Ready', 'PUT', '/dine-in-orders/:id/ready', [], {
              states: ['PRE_ORDERED', 'PLACED', 'PREPARING']
            }),
            a('Mark Served', 'PUT', '/dine-in-orders/:id/serve', [], {
              states: ['READY']
            })
          ]
        }
      ),

      s(
        'Priority queue',
        '/kitchen/priority-queue',
        [
          'id',
          'kotNumber',
          'orderItemsSummary',
          'priority',
          'status',
          'remainingMinutes'
        ]
      ),

      s('Daily summary', '/kitchen/daily-summary', [], {
        params: [f('date', 'date')]
      }),
      s('Performance', '/kitchen/performance', [], {
        params: [f('days', 'number', false, undefined, 7)]
      }),
      s('Queue overview', '/kitchen/queue',
        ['queuePosition', 'id', 'kotNumber', 'orderType', 'referenceOrderId', 'orderItemsSummary', 'station',
          'assignedChef', 'priority', 'status', 'remainingMinutes'], {
          listKey: 'orderedActiveQueue',
          note: 'Full active queue. Delivery checkout tickets can be accepted, prepared, marked ready and packed here; other tickets retain their live dashboard controls.',
          rowActions: [
            a('Accept', 'POST', kitchen + '/:id/accept', [], { states: ['NEW'] }),
            a('Prepare', 'POST', kitchen + '/:id/preparing', [], { states: ['ACCEPTED'] }),
            a('Ready', 'POST', kitchen + '/:id/ready', [], { states: ['PREPARING'] }),
            a('Pack', 'POST', kitchen + '/:id/packed', [], { states: ['READY'] })
          ]
        })
    ]
  },

  // ==========================================
  // SUPPORT CENTER
  // ==========================================

  11: {
    title: 'Support Center',
    description: 'Resolve customer complaints and support tickets.',

    sections: [

      s(
        'Tickets',
        support + '/tickets',
        [
          'id',
          'ticketNumber',
          'customerName',
          'subject',
          'priority',
          'status',
          'createdAt'
        ],
        {
          rowActions: [

            a('Conversation', 'GET', '/support/tickets/:id'),

            a(
              'Reply',
              'POST',
              support + '/tickets/:id/reply',
              [
                f('message', 'text', true),
                f('internalNote', 'boolean')
              ]
            ),

            a(
              'Priority',
              'PATCH',
              support + '/tickets/:id/priority',
              [choose('priority', ['LOW', 'MEDIUM', 'HIGH', 'URGENT'])],
              { query: true }
            ),

            a(
              'Update status',
              'PATCH',
              support + '/tickets/:id/status',
              [
                choose('status', [
                  'OPEN',
                  'IN_PROGRESS',
                  'WAITING_FOR_CUSTOMER',
                  'RESOLVED',
                  'CLOSED',
                  'REOPENED'
                ])
              ],
              { query: true }
            ),

            a(
              'Close ticket',
              'PATCH',
              support + '/tickets/:id/close'
            )
          ]
        }
      ),

      s('Dashboard', support + '/dashboard'),
      s('Analytics', support + '/analytics')
    ]
  },

  // ==========================================
  // CMS MANAGEMENT
  // ==========================================

  12: {
    title: 'CMS Management',
    description: 'Manage homepage content and restaurant information.',

    sections: [

      crud(
        'Banners',
        cms + '/banners',
        ['id', 'title', 'imageUrl', 'displayOrder', 'active'],
        [
          f('title', 'text', true),
          ...fields('subtitle imageUrl ctaText ctaUrl'),
          f('displayOrder', 'number'),
          f('active', 'boolean', false, undefined, true),
          f('startDate', 'date'),
          f('endDate', 'date')
        ]
      ),

      editSingle(
        'About',
        cms + '/about',
        [
          ...fields('aboutTitle aboutStory missionStatement aboutImageUrl'),
          f('establishedYear', 'number')
        ],
        '/cms/about'
      ),

      editSingle(
        'Contact',
        cms + '/contact',
        fields(
          'primaryPhone secondaryPhone contactEmail supportEmail addressLine1 addressLine2 city state pincode googleMapsUrl'
        ),
        '/cms/contact'
      ),

      editSingle(
        'Restaurant profile',
        cms + '/restaurant-info',
        fields('restaurantName tagline cuisineType fssaiNumber gstNumber currencyCode'),
        '/cms/restaurant-info'
      ),

      s(
        'Announcements',
        '/admin/announcements',
        ['id', 'title', 'message', 'targetAudience', 'active'],
        {
          actions: [
            a(
              'Create announcement',
              'POST',
              '/admin/announcements',
              [
                f('title', 'text', true),
                f('message', 'text', true),

                choose('targetAudience', [
                  'ALL',
                  'CUSTOMERS',
                  'MANAGERS',
                  'DELIVERY_PARTNERS'
                ]),

                f('active', 'boolean', false, undefined, true),
                f('validFrom', 'datetime-local'),
                f('validUntil', 'datetime-local')
              ]
            )
          ],

          rowActions: [
            a('Delete', 'DELETE', '/admin/announcements/:id')
          ]
        }
      ),

      s(
        'CMS pages',
        cms,
        ['id', 'slug', 'title', 'contentType', 'published'],
        {
          actions: [
            a(
              'Publish content',
              'POST',
              cms,
              [
                f('slug', 'text', true),
                f('title', 'text', true),
                f('contentBody', 'text', true),
                choose('contentType', ['PAGE', 'BANNER', 'FAQ', 'POLICY']),
                f('published', 'boolean', false, undefined, true)
              ]
            )
          ],

          rowActions: [
            a(
              'Update',
              'POST',
              cms,
              [
                f('slug', 'text', true),
                f('title', 'text', true),
                f('contentBody', 'text', true),
                choose('contentType', ['PAGE', 'BANNER', 'FAQ', 'POLICY']),
                f('published', 'boolean')
              ]
            ),

            a('Delete', 'DELETE', cms + '/:id')
          ]
        }
      )
    ]
  },

  // ==========================================
  // SETTINGS
  // ==========================================

  13: {
    title: 'Settings',
    description:
      'Configure restaurant operations, payments and notification rules.',

    sections: [

      s('System configuration', settings + '/overview', [], {
        actions: [

          a(
            'General',
            'PUT',
            settings + '/general',
            [
              ...fields('siteName timezone defaultCurrency'),
              f('maintenanceMode', 'boolean')
            ],
            { prefill: true }
          ),

          a(
            'Tax configuration',
            'PUT',
            settings + '/tax',
            numeric(
              'cgstPercentage sgstPercentage serviceChargePercentage packagingTaxPercentage'
            ),
            { prefill: true }
          ),

          a(
            'Delivery charges',
            'PUT',
            settings + '/delivery-charges',
            numeric('baseDeliveryCharge perKmDeliveryCharge freeDeliveryAboveAmount'),
            { prefill: true }
          ),

          a(
            'Delivery radius',
            'PUT',
            settings + '/delivery-radius',
            numeric('maxDeliveryRadiusKm originLatitude originLongitude'),
            { prefill: true }
          ),

          a(
            'Reservation limits',
            'PUT',
            settings + '/max-reservations',
            numeric(
              'maxReservationsPerSlot maxReservationsPerDay maxPartySize advanceBookingDays'
            ),
            { prefill: true }
          ),

          a(
            'Notifications',
            'PUT',
            settings + '/notifications',
            [
              'emailNotificationsEnabled',
              'smsNotificationsEnabled',
              'whatsappNotificationsEnabled',
              'pushNotificationsEnabled'
            ].map(k => f(k, 'boolean')),
            { prefill: true }
          ),

          a(
            'Reservation advance',
            'PUT',
            settings + '/reservation-advance',
            numeric('reservationAdvancePercentage'),
            { prefill: true }
          ),

          a(
            'Delivery advance',
            'PUT',
            settings + '/delivery-advance',
            numeric('deliveryAdvancePercentage'),
            { prefill: true }
          ),

          a(
            'Change password',
            'PUT',
            '/admin/change-password',
            [
              'currentPassword',
              'newPassword',
              'confirmPassword'
            ].map(k => f(k, 'password', true))
          )
        ]
      }),

      editSingle(
        'Restaurant profile',
        cms + '/restaurant-info',
        fields('restaurantName tagline cuisineType fssaiNumber gstNumber currencyCode'),
        '/cms/restaurant-info'
      ),

      s(
        'Opening hours',
        '/cms/opening-hours',
        ['dayOfWeek', 'openingTime', 'closingTime', 'closed', 'active'],
        {
          note:
            'Existing API updates the full weekly schedule. This view is read-only in this package.'
        }
      ),

      s(
        'Security logs',
        '/admin/security-logs',
        ['id', 'eventType', 'severity', 'message', 'createdAt']
      ),

      s(
        'Audit logs',
        '/admin/audit-logs',
        ['id', 'action', 'details', 'createdAt']
      )
    ]
  }
};