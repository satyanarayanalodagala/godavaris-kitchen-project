export type PaymentMode =
  | 'RAZORPAY_UPI'
  | 'RAZORPAY_CARD'
  | 'RAZORPAY_NETBANKING'
  | 'RAZORPAY_WALLET'
  | 'CASH_ON_DELIVERY'
  | 'STORE_WALLET'
  | 'SPLIT_PARTIAL'
  | 'CASH';

export type PaymentOrderType =
  | 'ONLINE_ORDER'
  | 'HOME_DELIVERY'
  | 'DINE_IN_TABLE'
  | 'CHECKOUT_ORDER';

export type PaymentStatus =
  | 'CREATED'
  | 'PENDING'
  | 'PROCESSING'
  | 'SUCCESS'
  | 'PAID'
  | 'CAPTURED'
  | 'PARTIALLY_PAID'
  | 'FAILED'
  | 'CANCELLED'
  | 'REFUNDED'
  | 'REFUND_INITIATED'
  | 'PARTIALLY_REFUNDED'
  | 'REJECTED';

export interface ApiResponse<T> {
  success?: boolean;
  message?: string;
  data: T;
}

// =====================================================
// CUSTOMER PROFILE
// =====================================================

export interface CustomerPaymentProfile {
  id: number;
  firstName?: string;
  lastName?: string;
  fullName?: string;
  email: string;
  mobileNumber?: string;
  phone?: string;
}

// =====================================================
// CREATE PAYMENT ORDER
// =====================================================

export interface CreatePaymentOrderRequest {
  customerId: number;
  customerName: string;
  customerEmail: string;
  customerPhone: string;
  orderType: PaymentOrderType;
  referenceOrderId: number;
  taxableAmount: number;
  paymentMode: PaymentMode;
  allowPartialPayment?: boolean;
  initialPayAmount?: number;
  notes?: string;
}

// =====================================================
// PARTIAL PAYMENT
// Keep this feature disabled until installment
// gateway verification is secured on the backend.
// =====================================================

export interface PartialPaymentRequest {
  installmentAmount: number;
  paymentMode: PaymentMode;
  razorpayPaymentId?: string;
  razorpaySignature?: string;
  upiVpaOrCardLast4?: string;
  note?: string;
}

// =====================================================
// PAYMENT RETRY
// =====================================================

export interface PaymentRetryRequest {
  updatedPaymentMode?: PaymentMode;
  retryNote?: string;
}

// =====================================================
// VERIFY PAYMENT
// =====================================================

export interface VerifyPaymentRequest {
  razorpayOrderId: string;
  razorpayPaymentId: string;
  razorpaySignature: string;
  upiVpaOrCardLast4?: string;
}

// =====================================================
// RECORD FAILED PAYMENT
// =====================================================

export interface RecordFailedPaymentRequest {
  failureCode: string;
  failureReason: string;
  razorpayPaymentId?: string;
}

// =====================================================
// WHATSAPP RECEIPT REQUEST
// =====================================================

export interface WhatsAppReceiptRequest {
  overridePhoneNumber?: string;
}

// =====================================================
// PAYMENT INSTALLMENT — UPDATED
// =====================================================

export interface PaymentInstallment {
  id?: number;

  installmentNumber?: number;

  amount?: number;
  installmentAmount?: number;

  paymentMode?: PaymentMode | string;

  status?: PaymentStatus | string;

  paymentDate?: string;
  paidAt?: string;
  createdAt?: string;

  razorpayOrderId?: string;
  razorpayPaymentId?: string;

  note?: string;
}

// =====================================================
// PAYMENT REFUND
// =====================================================

export interface PaymentRefund {
  id?: number;
  amount?: number;
  status?: string;
  reason?: string;
  createdAt?: string;
}

// =====================================================
// PAYMENT TRANSACTION
// =====================================================

export interface PaymentTransaction {
  id: number;

  internalTransactionRef?: string;
  invoiceNumber?: string;
  receiptNumber?: string;

  customerId?: number;
  customerName?: string;
  customerEmail?: string;
  customerPhone?: string;

  orderType?: PaymentOrderType;
  referenceOrderId?: number;

  paymentMode?: PaymentMode;
  status?: PaymentStatus | string;
  currency?: string;

  taxableAmount?: number;
  cgstAmount?: number;
  sgstAmount?: number;

  totalOrderAmount?: number;
  amountPaid?: number;
  balanceDue?: number;
  checkoutAmount?: number;
  totalRefundedAmount?: number;

  partialPaymentAllowed?: boolean;

  razorpayKeyId?: string;
  razorpayOrderId?: string;
  razorpayPaymentId?: string;
  sandboxTestSignatureHint?: string;

  signatureVerified?: boolean;
  gatewayMode?: string;

  upiVpaOrCardLast4?: string;

  retryCount?: number;
  lastRetryAt?: string;

  failureCode?: string;
  failureReason?: string;

  emailInvoiceSent?: boolean;
  emailInvoiceSentAt?: string;

  whatsappConfirmationSent?: boolean;
  whatsappConfirmationSentAt?: string;
  whatsappMessageId?: string;

  paidAt?: string;

  installments?: PaymentInstallment[];
  refunds?: PaymentRefund[];

  statusMessage?: string;

  createdAt?: string;
  updatedAt?: string;
}

// =====================================================
// PAYMENT STATUS DETAILS
// =====================================================

export interface PaymentStatusDetails {
  paymentId: number;

  internalTransactionRef?: string;
  invoiceNumber?: string;
  receiptNumber?: string;

  orderType?: PaymentOrderType;
  referenceOrderId?: number;

  paymentMode?: PaymentMode;
  status?: PaymentStatus | string;

  totalOrderAmount?: number;
  amountPaid?: number;
  balanceDue?: number;
  checkoutAmount?: number;
  totalRefundedAmount?: number;

  signatureVerified?: boolean;

  retryCount?: number;

  failureCode?: string;
  failureReason?: string;

  paidAt?: string;

  statusSummary?: string;
}

// =====================================================
// SIGNATURE VERIFICATION RESPONSE
// =====================================================

export interface SignatureVerificationResponse {
  paymentId?: number;

  internalTransactionRef?: string;

  razorpayOrderId?: string;
  razorpayPaymentId?: string;

  algorithm?: string;

  signatureValid: boolean;

  updatedStatus?: PaymentStatus | string;

  receiptNumber?: string;

  verifiedAt?: string;

  securityMessage?: string;
  message?: string;
}

// =====================================================
// EMAIL / WHATSAPP NOTIFICATION RESPONSE
// =====================================================

export interface PaymentNotificationResponse {
  paymentId?: number;

  invoiceNumber?: string;
  receiptNumber?: string;

  channel?: string;
  recipient?: string;
  deliveryMode?: string;

  externalMessageId?: string;

  delivered: boolean;

  messagePreview?: string;
  sentAt?: string;
}

// =====================================================
// INVOICE HISTORY
// =====================================================

export interface InvoiceHistoryItem {
  id: number;

  customerId?: number;
  orderId?: number;

  invoiceNumber?: string;

  subtotal?: number;
  taxAmount?: number;
  discountAmount?: number;
  totalAmount?: number;

  status?: string;

  invoiceDate?: string;
  createdAt?: string;
  updatedAt?: string;
}

// =====================================================
// RAZORPAY CHECKOUT RESPONSE
// =====================================================

export interface RazorpayCheckoutResponse {
  razorpay_order_id: string;
  razorpay_payment_id: string;
  razorpay_signature: string;
}

// =====================================================
// RAZORPAY FAILURE RESPONSE
// =====================================================

export interface RazorpayFailureResponse {
  error?: {
    code?: string;
    description?: string;
    reason?: string;

    metadata?: {
      payment_id?: string;
      order_id?: string;
    };
  };
}

// =====================================================
// RAZORPAY CHECKOUT OPTIONS
// =====================================================

export interface RazorpayCheckoutOptions {
  key: string;
  amount: number;
  currency: string;

  name: string;
  description: string;

  order_id: string;

  prefill?: {
    name?: string;
    email?: string;
    contact?: string;
  };

  theme?: {
    color?: string;
  };

  handler: (
    response: RazorpayCheckoutResponse
  ) => void;

  modal?: {
    ondismiss?: () => void;
  };

  config?: {
    display?: {
      hide?: Array<{
        method: string;
        flows: string[];
      }>;
    };
  };
}

// =====================================================
// RAZORPAY INSTANCE
// =====================================================

export interface RazorpayInstance {
  open(): void;

  on(
    event: string,
    callback: (
      response: RazorpayFailureResponse
    ) => void
  ): void;
}

// =====================================================
// RAZORPAY CONSTRUCTOR
// =====================================================

export interface RazorpayConstructor {
  new (
    options: RazorpayCheckoutOptions
  ): RazorpayInstance;
}

// =====================================================
// GLOBAL WINDOW DECLARATION
// =====================================================

declare global {
  interface Window {
    Razorpay?: RazorpayConstructor;
  }
}