export interface AdminProfile {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
  role: string;
}
export interface RevenuePoint { date: string; amount: number; }
export interface AdminOrderRow {
  id: number; number: string; dish: string; image: string | null;
  date: string; amount: number; status: string; customer: string;
}
export interface AdminDish {
  id: number; name: string; image: string | null; units: number;
}
export interface AdminSnapshot {
  customers: number; orders: number; reservations: number; revenue: number;
  testRevenue: number; revenuePoints: RevenuePoint[]; statuses: Record<string, number>;
  recentOrders: AdminOrderRow[]; bestSellers: AdminDish[];
  pendingOrders: number; pendingReservations: number; asOf: string;
  uptimeSeconds: number; heapUsagePercent: number; activeRefreshSessions: number;
}
export const ADMIN_NAV = [
  { label: 'Dashboard', path: 'dashboard', icon: '⌂' },
  { label: 'Orders', path: 'orders', icon: '▤' },
  { label: 'Menu Management', path: 'menu-management', icon: '▣' },
  { label: 'Customers', path: 'customers', icon: '♙' },
  { label: 'Managers', path: 'managers', icon: '♧' },
  { label: 'Delivery Partners', path: 'delivery-partners', icon: '⇢' },
  { label: 'Reservations & Tables', path: 'reservations-tables', icon: '▦' },
  { label: 'Payments & Refunds', path: 'payments-refunds', icon: '₹' },
  { label: 'Reports & Analytics', path: 'reports-analytics', icon: '▥' },
  { label: 'Kitchen Management', path: 'kitchen-management', icon: '♨' },
  { label: 'Support Center', path: 'support-center', icon: '☏' },
  { label: 'CMS Management', path: 'cms-management', icon: '▤' },
  { label: 'Settings', path: 'settings', icon: '⚙' }
] as const;
