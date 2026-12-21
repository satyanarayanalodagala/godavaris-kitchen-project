import type {
  OrderDetail,
  OrderStatus,
  CheckoutPaymentView,
  DeliveryOptions,
  DeliveryLocation
} from './admin-orders.models';

// ========================================
// CHECKOUT CONSTANTS
// ========================================

export const ADVANCE_METHOD = 'RAZORPAY_ADVANCE_COD';

export const CHECKOUT_TICKET_TYPE = 'CHECKOUT_ORDER';

// ========================================
// CHECK ADVANCE PAYMENT ORDER
// ========================================

export function isAdvanceOrder(
  method: string | null | undefined
): boolean {

  return method === ADVANCE_METHOD;
}

// ========================================
// ALLOWED ADMIN ORDER ACTIONS
// ========================================

export function allowedAdminActions(
  detail: OrderDetail | null
): OrderStatus[] {

  if (!detail || !Array.isArray(detail.allowedStatuses)) {
    return [];
  }

  if (!isAdvanceOrder(detail.order.paymentMethod)) {
    return detail.allowedStatuses;
  }

  if (
    detail.order.status !== 'PLACED' ||
    !detail.checkoutPayment
  ) {
    return [];
  }

  const payment = detail.checkoutPayment;

  return detail.allowedStatuses.filter(status =>

    (
      status === 'CONFIRMED' &&
      payment.advanceVerified === true &&
      payment.transactionExists === true
    ) ||

    (
      status === 'CANCELLED' &&
      payment.transactionExists === false &&
      payment.advanceVerified === false
    )

  );
}

// ========================================
// ADVANCE PAYMENT STATUS
// ========================================

export function advanceStatus(
  payment: CheckoutPaymentView | null | undefined
): string {

  if (!payment) {
    return 'Payment verification unavailable';
  }

  if (
    payment.paymentStatus === 'RECONCILIATION_REQUIRED'
  ) {
    return 'Reconciliation required';
  }

  if (payment.advanceVerified === true) {
    return 'Advance verified';
  }

  if (
    payment.transactionExists === false &&
    payment.paymentStatus === 'UNPAID'
  ) {
    return 'Awaiting advance payment';
  }

  return 'Advance not verified for fulfillment';
}

// ========================================
// IDENTIFY CHECKOUT KITCHEN TICKET
// ========================================

export function isCheckoutTicket(
  ticket: {
    orderType?: string;
    kotNumber?: string;
  } | null | undefined
): boolean {

  return ticket?.orderType === CHECKOUT_TICKET_TYPE ||

    (
      typeof ticket?.kotNumber === 'string' &&
      ticket.kotNumber.startsWith('KOT-CHECKOUT-')
    );
}

// ========================================
// ALLOWED KITCHEN ACTIONS
// ========================================

export function canRunKitchenAction(
  section: string,
  label: string,
  ticket: {
    orderType?: string;
    kotNumber?: string;
  }
): boolean {

  if (
    section === 'Queue overview' &&
    !isCheckoutTicket(ticket)
  ) {
    return false;
  }

  if (
    isCheckoutTicket(ticket) &&
    label === 'Serve'
  ) {
    return false;
  }

  return true;
}

// ========================================
// PACKED KITCHEN RECONCILIATION
// ========================================

export function canCheckPackedReconciliation(
  detail: OrderDetail | null
): boolean {

  return !!detail &&

    isAdvanceOrder(detail.order.paymentMethod) &&

    (
      detail.order.status === 'CONFIRMED' ||
      detail.order.status === 'PREPARING'
    ) &&

    detail.checkoutPayment?.advanceVerified === true &&

    detail.checkoutPayment?.transactionExists === true &&

    detail.checkoutPayment?.paymentStatus === 'PARTIALLY_PAID';
}

// ========================================
// CHECK WHETHER DELIVERY DETAILS
// CAN BE REQUESTED
// ========================================

export function canRequestDeliveryOptions(
  detail: OrderDetail | null
): boolean {

  if (!detail) {
    return false;
  }

  if (!isAdvanceOrder(detail.order.paymentMethod)) {
    return false;
  }

  return (

    detail.order.status === 'READY' ||

    detail.order.status === 'OUT_FOR_DELIVERY' ||

    detail.order.status === 'DELIVERED'

  );
}

// ========================================
// CHECK DELIVERY ASSIGNMENT ELIGIBILITY
// ========================================

export function canAssignDelivery(
  detail: OrderDetail | null,
  deliveryOptions: DeliveryOptions | null = null
): boolean {

  if (!detail || !deliveryOptions) {
    return false;
  }

  if (!isAdvanceOrder(detail.order.paymentMethod)) {
    return false;
  }

  if (detail.order.status !== 'READY') {
    return false;
  }

  const payment = detail.checkoutPayment;

  if (!payment) {
    return false;
  }

  if (
    payment.advanceVerified !== true ||
    payment.transactionExists !== true ||
    payment.paymentStatus !== 'PARTIALLY_PAID'
  ) {
    return false;
  }

  if (
    payment.balanceDue === null ||
    !Number.isFinite(payment.balanceDue) ||
    payment.balanceDue <= 0
  ) {
    return false;
  }

  // Backend validates the PACKED kitchen ticket,
  // payment verification and assignment eligibility.

  if (deliveryOptions.assignable !== true) {
    return false;
  }

  // Prevent duplicate delivery assignment.

  if (deliveryOptions.assignment !== null) {
    return false;
  }

  // At least one eligible partner must be available.

  if (
    !Array.isArray(deliveryOptions.availablePartners) ||
    deliveryOptions.availablePartners.length === 0
  ) {
    return false;
  }

  return true;
}

// ========================================
// VALIDATE CUSTOMER DELIVERY COORDINATES
// ========================================

export function isValidDeliveryCoordinates(
  latitude: number | null | undefined,
  longitude: number | null | undefined
): boolean {

  if (
    typeof latitude !== 'number' ||
    typeof longitude !== 'number'
  ) {
    return false;
  }

  if (
    !Number.isFinite(latitude) ||
    !Number.isFinite(longitude)
  ) {
    return false;
  }

  if (
    latitude < -90 ||
    latitude > 90
  ) {
    return false;
  }

  if (
    longitude < -180 ||
    longitude > 180
  ) {
    return false;
  }

  // Prevent accidental placeholder coordinates.

  if (
    latitude === 0 &&
    longitude === 0
  ) {
    return false;
  }

  return true;
}

// ========================================
// CHECK CONFIRMED CUSTOMER LOCATION
// ========================================

export function isConfirmedDeliveryLocation(
  location: DeliveryLocation | null | undefined
): boolean {

  if (!location) {
    return false;
  }

  return (

    location.confirmed === true &&

    isValidDeliveryCoordinates(
      location.latitude,
      location.longitude
    )

  );
}

// ========================================
// CHECK SELECTED DELIVERY PARTNER
// ========================================

export function isValidDeliveryPartner(
  partnerId: number | null | undefined,
  deliveryOptions: DeliveryOptions | null
): boolean {

  if (
    typeof partnerId !== 'number' ||
    !Number.isInteger(partnerId) ||
    partnerId <= 0 ||
    !deliveryOptions
  ) {
    return false;
  }

  if (
    deliveryOptions.assignable !== true ||
    deliveryOptions.assignment !== null
  ) {
    return false;
  }

  if (
    !Array.isArray(deliveryOptions.availablePartners)
  ) {
    return false;
  }

  return deliveryOptions.availablePartners.some(
    partner => partner.id === partnerId
  );
}

// ========================================
// FINAL DELIVERY ASSIGNMENT VALIDATION
// ========================================

export function canSubmitDeliveryAssignment(
  detail: OrderDetail | null,
  deliveryOptions: DeliveryOptions | null,
  partnerId: number | null | undefined,
  location: DeliveryLocation | null | undefined
): boolean {

  return (

    canAssignDelivery(
      detail,
      deliveryOptions
    ) &&

    isValidDeliveryPartner(
      partnerId,
      deliveryOptions
    ) &&

    isConfirmedDeliveryLocation(location)

  );
}

// ========================================
// DELIVERY ASSIGNMENT STATUS MESSAGE
// ========================================

export function deliveryAssignmentMessage(
  detail: OrderDetail | null,
  deliveryOptions: DeliveryOptions | null
): string {

  if (!detail) {
    return 'Select an order to view delivery information.';
  }

  if (!isAdvanceOrder(detail.order.paymentMethod)) {
    return 'This order does not use the advance checkout delivery workflow.';
  }

  if (deliveryOptions?.assignment) {

    return `Delivery assigned to ${deliveryOptions.assignment.partnerName}.`;
  }

  if (detail.order.status === 'DELIVERED') {
    return 'This order has already been delivered.';
  }

  if (detail.order.status === 'OUT_FOR_DELIVERY') {
    return 'This order is currently out for delivery.';
  }

  if (detail.order.status !== 'READY') {
    return 'The order must be READY before delivery assignment.';
  }

  if (
    detail.checkoutPayment?.advanceVerified !== true
  ) {
    return 'Advance payment verification is required.';
  }

  if (
    detail.checkoutPayment?.paymentStatus !== 'PARTIALLY_PAID'
  ) {
    return 'Review the checkout payment status before assignment.';
  }

  if (
    detail.checkoutPayment.balanceDue === null ||
    !Number.isFinite(detail.checkoutPayment.balanceDue) ||
    detail.checkoutPayment.balanceDue <= 0
  ) {
    return 'Review the remaining COD balance before assignment.';
  }

  if (!deliveryOptions) {
    return 'Load delivery information to check assignment eligibility.';
  }

  if (deliveryOptions.assignable !== true) {
    return 'Delivery assignment is not currently permitted by the backend.';
  }

  if (
    !Array.isArray(deliveryOptions.availablePartners) ||
    deliveryOptions.availablePartners.length === 0
  ) {
    return 'No eligible delivery partners are currently available.';
  }

  return 'Select an available delivery partner and confirm the customer delivery location.';
}