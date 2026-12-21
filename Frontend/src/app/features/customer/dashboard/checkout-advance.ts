import type { PaymentTransaction } from '../../../core/models/payment-invoice.models';

export interface CheckoutOrder {
  id?: number;
  orderId?: number;
  customerId?: number;
  orderNumber?: string;
  paymentMethod?: string;
  status?: string;
  totalAmount?: number | string;
  subtotal?: number | string;
  discountAmount?: number | string;
  contactPhone?: string;
  requiredAdvanceAmount?: number | string;
}

export interface CheckoutView {
  label: string;
  advance: number | null;
  paid: number | null;
  balance: number | null;
  canPay: boolean;
}

export function paise(value: unknown): number | null {
  if (typeof value !== 'number' && typeof value !== 'string') return null;
  const text = String(value);
  if (!/^\d+(?:\.\d{1,2})?$/.test(text)) return null;
  const [whole, fraction = ''] = text.split('.');
  const result = Number(whole) * 100 + Number(fraction.padEnd(2, '0'));
  return Number.isSafeInteger(result) && result >= 0 ? result : null;
}

export function splitPreview(total: unknown) {
  const cents = paise(total);
  if (cents === null || cents < 2) return null;
  const advance = Math.ceil(cents / 2);
  return { advance: advance / 100, remaining: (cents - advance) / 100 };
}

export function checkoutId(order: CheckoutOrder): number {
  return Number(order.id ?? order.orderId ?? 0);
}

export function isAdvanceCheckout(order: CheckoutOrder): boolean {
  return order.paymentMethod === 'RAZORPAY_ADVANCE_COD';
}

export function matchingPayments(order: CheckoutOrder, rows: PaymentTransaction[]): PaymentTransaction[] {
  return rows.filter(tx => tx.orderType === 'CHECKOUT_ORDER' &&
    Number(tx.referenceOrderId) === checkoutId(order) &&
    Number(tx.customerId) === Number(order.customerId));
}

// This is display logic only. The backend authorizes payment and fulfillment.
export function checkoutView(order: CheckoutOrder, rows: PaymentTransaction[], loaded: boolean): CheckoutView {
  const split = splitPreview(order.totalAmount);
  const empty: CheckoutView = {
    label: 'Payment status unavailable — refresh before paying',
    advance: split?.advance ?? null, paid: null, balance: null, canPay: false
  };
  if (!isAdvanceCheckout(order) || !split || !loaded) return empty;
  const total = paise(order.totalAmount)!;
  const advance = paise(order.requiredAdvanceAmount ?? split.advance);
  if (advance !== paise(split.advance)) return { ...empty, label: 'Advance amount requires reconciliation' };
  const isPlaced = order.status === 'PLACED';
  const linked = matchingPayments(order, rows);
  if (!linked.length) return {
    ...empty, label: isPlaced ? 'Awaiting advance payment' : 'No checkout payment recorded',
    paid: 0, balance: total / 100, canPay: isPlaced
  };
  if (linked.length !== 1) return { ...empty, label: 'Multiple payments — contact restaurant support' };
  const tx = linked[0];
  const paid = paise(tx.amountPaid);
  const balance = paise(tx.balanceDue);
  const refunded = paise(tx.totalRefundedAmount);
  if (paise(tx.totalOrderAmount) !== total || paid === null || balance === null ||
      paid + balance !== total || refunded === null || tx.currency !== 'INR') {
    return { ...empty, label: 'Payment requires reconciliation' };
  }
  const amounts = { ...empty, paid: paid / 100, balance: balance / 100 };
  if (refunded > 0 || ['REFUNDED','PARTIALLY_REFUNDED','REFUND_INITIATED','CANCELLED'].includes(String(tx.status))) {
    return { ...amounts, label: 'Payment cancelled or refunded — contact support' };
  }
  if (tx.signatureVerified === true && tx.status === 'CAPTURED' && paid === total && balance === 0)
    return { ...amounts, label: 'Fully paid' };
  if (tx.signatureVerified === true && tx.status === 'PARTIALLY_PAID' && paid === advance)
    return { ...amounts, label: 'Advance verified · balance due on delivery' };
  if (isPlaced && paid === 0 && ['CREATED','PENDING','FAILED'].includes(String(tx.status))) {
    return { ...amounts, label: 'Advance not yet verified', canPay: true };
  }
  return { ...amounts, label: 'Payment requires reconciliation — refresh or contact support' };
}
