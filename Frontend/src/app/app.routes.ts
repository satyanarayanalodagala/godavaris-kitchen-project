import { Routes } from '@angular/router';

import { HomeComponent } from './features/storefront/home.component';
import { AuthHubComponent } from './features/auth/auth-hub.component';

import { CustomerDashboardComponent } from './features/customer/dashboard/customer-dashboard.component';

import { ManagerDashboardComponent } from './features/manager/dashboard/manager-dashboard.component';

import { DeliveryDashboardComponent } from './features/delivery/dashboard/delivery-dashboard.component';

import { roleGuard } from './core/guards/role.guard';
import { ADMIN_NAV } from './core/models/admin.models';

export const routes: Routes = [

  // ==========================================
  // PUBLIC STOREFRONT
  // ==========================================

  {
    path: '',
    component: HomeComponent,
    pathMatch: 'full'
  },
  {
    path: 'home',
    component: HomeComponent,
    pathMatch: 'full'
  },

  // ==========================================
  // CUSTOMER AUTHENTICATION
  // ==========================================

  {
    path: 'login',
    component: AuthHubComponent
  },
  {
    path: 'register',
    component: AuthHubComponent
  },
  {
    path: 'verify-email',
    component: AuthHubComponent
  },
  {
    path: 'forgot-password',
    component: AuthHubComponent
  },
  {
    path: 'reset-password',
    component: AuthHubComponent
  },

  // ==========================================
  // STAFF PORTAL LOGIN
  // ==========================================

  {
    path: 'portal',

    children: [

      {
        path: 'login',
        component: AuthHubComponent
      },

      {
        path: '',
        redirectTo: 'login',
        pathMatch: 'full'
      }

    ]
  },

  // ==========================================
  // CUSTOMER PROFILE
  // ==========================================

  {
    path: 'profile',
    component: CustomerDashboardComponent,

    canActivate: [
      roleGuard(['CUSTOMER'])
    ]
  },

  // ==========================================
  // CUSTOMER DASHBOARD
  // ==========================================

  {
    path: 'customer',

    // Protect all customer child routes.

    canActivateChild: [
      roleGuard(['CUSTOMER'])
    ],

    children: [

      {
        path: 'support-chat',
        loadComponent: () =>
          import('./features/customer/support-chat/support-chat.component')
            .then(m => m.SupportChatComponent)
      },



      {
        path: 'dashboard',
        component: CustomerDashboardComponent
      },

      {
        path: '',
        redirectTo: 'dashboard',
        pathMatch: 'full'
      }

    ]
  },

  // ==========================================
  // ADMIN PORTAL
  // ==========================================

  {
    path: 'admin',

    // Protect entire Admin Portal

    canActivate: [
      roleGuard(['ADMIN'])
    ],

    // Protect every Admin child route

    canActivateChild: [
      roleGuard(['ADMIN'])
    ],

    // Persistent Sidebar and Top Navigation

    loadComponent: () =>
      import(
        './features/admin/layout/admin-layout.component'
      ).then(
        m => m.AdminLayoutComponent
      ),

    children: [

      // ======================================
      // MODULE 1: ADMIN DASHBOARD
      // ======================================

      {
        path: 'dashboard',

        loadComponent: () =>
          import(
            './features/admin/dashboard/admin-dashboard.component'
          ).then(
            m => m.AdminDashboardComponent
          )
      },

      // ======================================
      // MODULE 2: ORDERS MANAGEMENT
      // ======================================

      {
        path: 'orders',

        loadComponent: () =>
          import(
            './features/admin/orders/admin-orders.component'
          ).then(
            m => m.AdminOrdersComponent
          )
      },

      // ======================================
      // MODULE 3: MENU MANAGEMENT
      // ======================================

      {
        path: 'menu-management',

        loadComponent: () =>
          import(
            './features/admin/menu/admin-menu-management.component'
          ).then(
            m => m.AdminMenuManagementComponent
          )
      },

      // ======================================
      // MODULE 4: CUSTOMER MANAGEMENT
      // ======================================

      {
        path: 'customers',

        loadComponent: () =>
          import(
            './features/admin/customers/admin-customers.component'
          ).then(
            m => m.AdminCustomersComponent
          )
      },

      // ======================================
      // MODULE 5: MANAGER MANAGEMENT
      // ======================================

      {
        path: 'managers',

        loadComponent: () =>
          import(
            './features/admin/managers/admin-managers.component'
          ).then(
            m => m.AdminManagersComponent
          )
      },

      // ======================================
      // MODULE 6: DELIVERY PARTNER MANAGEMENT
      // ======================================

      {
        path: 'delivery-partners',

        loadComponent: () =>
          import(
            './features/admin/delivery-partners/admin-delivery-partners.component'
          ).then(
            m => m.AdminDeliveryPartnersComponent
          )
      },

      // ======================================
      // MODULES 7 - 13: ADMIN MANAGEMENT
      // ======================================

      // MODULE 7  - Reservations & Tables
      // MODULE 8  - Payments & Refunds
      // MODULE 9  - Reports & Analytics
      // MODULE 10 - Kitchen Management
      // MODULE 11 - Support Center
      // MODULE 12 - CMS Management
      // MODULE 13 - Settings

      ...ADMIN_NAV

        .filter(
          item =>
            item.path !== 'dashboard' &&
            item.path !== 'orders' &&
            item.path !== 'menu-management' &&
            item.path !== 'customers' &&
            item.path !== 'managers' &&
            item.path !== 'delivery-partners'
        )

        .map(item => ({

          path: item.path,

          data: {

            title: item.label,

            module:

              /reserv|table/i.test(item.label) ? 7 :

              /payment|refund/i.test(item.label) ? 8 :

              /report|analytic/i.test(item.label) ? 9 :

              /kitchen/i.test(item.label) ? 10 :

              /support/i.test(item.label) ? 11 :

              /cms/i.test(item.label) ? 12 :

              13

          },

          loadComponent: () =>
            import(
              './features/admin/remaining/admin-remaining.component'
            ).then(
              m => m.AdminRemainingComponent
            )

        })),

      // ======================================
      // DEFAULT ADMIN ROUTE
      // ======================================

      {
        path: '',
        redirectTo: 'dashboard',
        pathMatch: 'full'
      },

      // ======================================
      // INVALID ADMIN ROUTES
      // ======================================

      {
        path: '**',
        redirectTo: 'dashboard'
      }

    ]
  },

  // ==========================================
  // MANAGER DASHBOARD
  // ==========================================

  {
    path: 'manager',

    children: [

      {
        path: 'dashboard',
        component: ManagerDashboardComponent,

        canActivate: [
          roleGuard(['MANAGER'])
        ]
      },

      {
        path: '',
        redirectTo: 'dashboard',
        pathMatch: 'full'
      }

    ]
  },

  // ==========================================
  // DELIVERY PARTNER DASHBOARD
  // ==========================================

  {
    path: 'delivery',

    children: [

      {
        path: 'dashboard',

        component: DeliveryDashboardComponent,

        canActivate: [

          roleGuard([

            'DELIVERY_PARTNER',

            'DELIVERY'

          ])

        ]
      },

      {
        path: '',
        redirectTo: 'dashboard',
        pathMatch: 'full'
      }

    ]
  },

  // ==========================================
  // INVALID APPLICATION ROUTES
  // ==========================================

  {
    path: '**',
    redirectTo: ''
  }

];