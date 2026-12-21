export const ORDER_STATUSES = [
  'PLACED',
  'CONFIRMED',
  'PREPARING',
  'READY',
  'OUT_FOR_DELIVERY',
  'DELIVERED',
  'CANCELLED'
] as const;

export type OrderStatus = typeof ORDER_STATUSES[number];

export type OrderFilterStatus =
  OrderStatus | '' | 'IN_PROGRESS';

export type OrderSort =
  'newest' | 'oldest' | 'amount-high' | 'amount-low';

// ========================================
// ORDER ROW
// ========================================

export interface OrderRow {
  id: number;
  number: string;
  customerId: number;
  customer: string;
  profileAvailable: boolean;
  date: string;
  status: OrderStatus;

  paymentMethod:
    | 'CASH_ON_DELIVERY'
    | 'UPI'
    | 'CARD'
    | 'NET_BANKING'
    | 'RAZORPAY_ADVANCE_COD';

  total: number;
}

// ========================================
// ORDER PAGE
// ========================================

export interface OrderPage {
  rows: OrderRow[];
  statusCounts: Record<OrderStatus, number>;
  total: number;
  page: number;
  size: number;
  pages: number;
}

// ========================================
// ORDER FILTERS
// ========================================

export interface OrderFilters {
  search: string;
  status: OrderFilterStatus;
  startDate: string;
  endDate: string;
  page: number;
  size: number;
  sort: OrderSort;
}

// ========================================
// ORDER ITEMS
// ========================================

export interface OrderItem {
  id: number;
  name: string;
  image: string | null;
  quantity: number;
  unitPrice: number;
  total: number;
}

// ========================================
// ORDER HISTORY
// ========================================

export interface OrderHistoryEntry {
  date: string;
  actor: string;
  description: string;
}

// ========================================
// CHECKOUT PAYMENT
// ========================================

export interface CheckoutPaymentView {
  requiredAdvanceAmount: number;
  amountPaid: number | null;
  balanceDue: number | null;
  paymentStatus: string;
  advanceVerified: boolean;
  transactionId: number | null;
  transactionExists: boolean;
}

// ========================================
// AVAILABLE DELIVERY PARTNER
// Matches backend Partner record
// ========================================

export interface DeliveryPartnerOption {
  id: number;
  userId: number;
  name: string;
  code: string;
}

// ========================================
// DELIVERY ASSIGNMENT
// Matches backend Assignment record
// ========================================

export interface DeliveryAssignmentView {
  id: number;
  code: string;
  partnerName: string;
  status: string;
  balanceDue: number;
}

// ========================================
// DELIVERY ASSIGNMENT REQUEST
// Matches backend AssignRequest record
// ========================================

export interface DeliveryAssignmentRequest {
  partnerId: number;
  dropLatitude: number;
  dropLongitude: number;
}

// ========================================
// DELIVERY OPTIONS
// Matches backend View record
// ========================================

export interface DeliveryOptions {
  assignment: DeliveryAssignmentView | null;
  availablePartners: DeliveryPartnerOption[];
  assignable: boolean;
}

// ========================================
// CUSTOMER DELIVERY LOCATION
// Frontend-only form model
// ========================================

export interface DeliveryLocation {
  latitude: number | null;
  longitude: number | null;
  confirmed: boolean;
}

// ========================================
// COMPLETE ORDER DETAILS
// ========================================

export interface OrderDetail {
  order: OrderRow;

  email: string | null;
  phone: string | null;
  address: string | null;

  cookingInstructions: string | null;
  deliveryInstructions: string | null;

  subtotal: number;
  couponCode: string | null;
  discount: number;

  cgst: number;
  sgst: number;
  tax: number;
  deliveryCharge: number;

  items: OrderItem[];
  history: OrderHistoryEntry[];

  allowedStatuses: OrderStatus[];

  paymentNotice: string;
  workflowNotice: string;

  checkoutPayment?: CheckoutPaymentView | null;
}

// ========================================
// ORDER STATUS UPDATE
// ========================================

export interface StatusUpdate {
  expectedStatus: OrderStatus;
  status: OrderStatus;
  reason: string;
}

// ========================================
// PACKED KITCHEN RECONCILIATION
// ========================================

export interface PackedKitchenReconciliation {
  orderId: number;
  orderNumber: string;
  orderStatus: OrderStatus;
  kotNumber: string;
  kitchenStatus: string;
}