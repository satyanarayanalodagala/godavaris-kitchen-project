import {
  Component,
  Input,
  OnInit,
  OnChanges,
  SimpleChanges,
  signal
} from '@angular/core';

import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';

import { PaymentInvoiceService } from '../../../core/services/payment-invoice.service';

import {
  CreatePaymentOrderRequest,
  CustomerPaymentProfile,
  InvoiceHistoryItem,
  PaymentMode,
  PaymentOrderType,
  PaymentStatusDetails,
  PaymentTransaction,
  RazorpayCheckoutOptions,
  RazorpayCheckoutResponse
} from '../../../core/models/payment-invoice.models';

@Component({
  selector: 'app-payment-invoice',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './payment-invoice.component.html',
  styleUrls: ['./payment-invoice.component.css']
})
export class PaymentInvoiceComponent implements OnInit, OnChanges {

  @Input() view: 'payments' | 'invoices' = 'payments';

  @Input() customerOrders: any[] = [];

  // ==========================================
  // SIGNALS
  // ==========================================

  readonly profile = signal<CustomerPaymentProfile | null>(null);

  readonly payments = signal<PaymentTransaction[]>([]);

  readonly invoices = signal<InvoiceHistoryItem[]>([]);
  readonly invoiceLoadIncomplete = signal(false);

  readonly selectedPayment = signal<PaymentTransaction | null>(null);

  readonly selectedStatus = signal<PaymentStatusDetails | null>(null);

  readonly selectedInvoice = signal<InvoiceHistoryItem | null>(null);

  readonly orderPayments = signal<PaymentTransaction[]>([]);

  readonly loading = signal(false);

  readonly paymentSubmitting = signal(false);

  readonly actionLoading = signal(false);

  readonly errorMessage = signal('');

  readonly successMessage = signal('');

  readonly verificationMessage = signal('');

  // ==========================================
  // DROPDOWN OPTIONS
  // ==========================================

  readonly paymentModes: PaymentMode[] = [
    'RAZORPAY_UPI',
    'RAZORPAY_CARD',
    'RAZORPAY_NETBANKING',
    'RAZORPAY_WALLET'
  ];

  readonly orderTypes: PaymentOrderType[] = [
    'ONLINE_ORDER',
    'HOME_DELIVERY',
    'DINE_IN_TABLE'
  ];

  // ==========================================
  // PAYMENT FORM
  // ==========================================

  orderId: number | null = null;

  orderType: PaymentOrderType = 'ONLINE_ORDER';

  taxableAmount: number | null = null;

  paymentMode: PaymentMode = 'RAZORPAY_UPI';

  // Partial payment remains disabled until backend verification is fixed.
  allowPartialPayment = false;

  initialPayAmount: number | null = null;

  paymentNotes = '';

  // ==========================================
  // ORDER TRANSACTION LOOKUP
  // ==========================================

  transactionOrderId: number | null = null;

  transactionOrderType: PaymentOrderType = 'ONLINE_ORDER';

  // ==========================================
  // RETRY
  // ==========================================

  retryPaymentMode: PaymentMode = 'RAZORPAY_UPI';

  // ==========================================
  // WHATSAPP
  // ==========================================

  // WhatsApp uses the registered customer phone; no customer override field.
  private messageTimer: ReturnType<typeof setTimeout> | null = null;
  private readonly messageDurationMs = 5000;

  // ==========================================
  // INVOICE
  // ==========================================

  invoiceOrderId: number | null = null;

  constructor(
    private readonly paymentService: PaymentInvoiceService
  ) {}

  // ==========================================
  // LIFECYCLE
  // ==========================================

  ngOnInit(): void {
    this.loadProfile();
  }

  ngOnChanges(changes: SimpleChanges): void {

    if (changes['view'] && !changes['view'].firstChange) {
      this.clearMessages();

      if (this.profile()) {
        this.refreshCurrentView();
      }
    }

    if (changes['customerOrders']) {
      this.syncSelectedOrder();
    }
  }

  // ==========================================
  // PROFILE
  // ==========================================

  private loadProfile(): void {

    this.loading.set(true);
    this.clearMessages();

    this.paymentService.getCustomerProfile().subscribe({

      next: profile => {

        this.profile.set(profile);

        this.refreshCurrentView();
      },

      error: error => {

        console.error('Profile loading failed:', error);

        this.errorMessage.set(
          this.getErrorMessage(
            error,
            'Unable to load your customer profile.'
          )
        );
        this.scheduleMessageDismissal();

        this.loading.set(false);
      }
    });
  }

  // ==========================================
  // PAYMENT HISTORY
  // ==========================================

  loadPaymentHistory(): void {

    const customerId = this.profile()?.id;

    if (!customerId) {
      this.loading.set(false);
      this.errorMessage.set('Customer profile is unavailable.');
        this.scheduleMessageDismissal();
      return;
    }

    this.loading.set(true);

    this.paymentService
      .getCustomerPaymentHistory(customerId)
      .subscribe({

        next: data => {

          this.payments.set(
            Array.isArray(data) ? data : []
          );

          this.loading.set(false);
        },

        error: error => {

          console.error('Payment history error:', error);

          this.errorMessage.set(
            this.getErrorMessage(
              error,
              'Unable to load payment history.'
            )
          );
        this.scheduleMessageDismissal();

          this.loading.set(false);
        }
      });
  }

  // ==========================================
  // INVOICE HISTORY
  // ==========================================

  // A paid gateway transaction carries its own invoice/receipt numbers.
  // Keep legacy, regular-order invoice records in their existing history.
  loadInvoiceHistory(): void {
    const customerId = this.profile()?.id;
    if (!customerId) {
      this.loading.set(false);
      this.errorMessage.set('Customer profile is unavailable.');
      this.scheduleMessageDismissal();
      return;
    }

    this.loading.set(true);
    this.payments.set([]);
    this.invoices.set([]);
    this.invoiceLoadIncomplete.set(false);
    const errors: string[] = [];
    forkJoin({
      payments: this.paymentService.getCustomerPaymentHistory(customerId).pipe(
        catchError(error => {
          errors.push(this.getErrorMessage(error, 'Unable to load paid order invoices.'));
          return of([] as PaymentTransaction[]);
        })
      ),
      invoices: this.paymentService.getInvoiceHistory().pipe(
        catchError(error => {
          errors.push(this.getErrorMessage(error, 'Unable to load other invoice records.'));
          return of([] as InvoiceHistoryItem[]);
        })
      )
    }).subscribe({
      next: result => {
        this.payments.set(Array.isArray(result.payments) ? result.payments : []);
        const paymentInvoiceNumbers = new Set(
          this.paidInvoices.map(payment => payment.invoiceNumber)
        );
        this.invoices.set((Array.isArray(result.invoices) ? result.invoices : [])
          .filter(invoice => !invoice.invoiceNumber || !paymentInvoiceNumbers.has(invoice.invoiceNumber)));
        this.invoiceLoadIncomplete.set(errors.length > 0);
        if (errors.length) {
          this.errorMessage.set(errors.join(' '));
          this.scheduleMessageDismissal();
        }
        this.loading.set(false);
      },
      error: error => {
        this.invoiceLoadIncomplete.set(true);
        this.errorMessage.set(this.getErrorMessage(error, 'Unable to load invoices.'));
        this.scheduleMessageDismissal();
        this.loading.set(false);
      }
    });
  }

  isFullyPaid(payment: PaymentTransaction): boolean {
    const total = Number(payment.totalOrderAmount);
    const paid = Number(payment.amountPaid);
    const balance = Number(payment.balanceDue);
    return !!payment.invoiceNumber &&
      ['CAPTURED', 'PAID', 'SUCCESS', 'COMPLETED'].includes((payment.status || '').toUpperCase()) &&
      payment.totalOrderAmount != null && payment.amountPaid != null &&
      payment.balanceDue != null && Number.isFinite(total) && total > 0 &&
      Number.isFinite(paid) && Number.isFinite(balance) &&
      Math.round(paid * 100) >= Math.round(total * 100) &&
      Math.round(balance * 100) === 0 &&
      Number(payment.totalRefundedAmount || 0) === 0;
  }

  invoiceTax(payment: PaymentTransaction): number {
    return Number(payment.cgstAmount || 0) + Number(payment.sgstAmount || 0);
  }

  get paidInvoices(): PaymentTransaction[] {
    return this.payments().filter(payment => this.isFullyPaid(payment));
  }

  // Preserve the regular-order invoice workflow without accepting arbitrary IDs.
  get invoiceEligibleCustomerOrders(): any[] {
    return this.availableCustomerOrders.filter(order =>
      String(order.status || '').toUpperCase() === 'DELIVERED' &&
      order.paymentMethod !== 'RAZORPAY_ADVANCE_COD' &&
      !this.invoices().some(invoice => Number(invoice.orderId) === Number(order.id)) &&
      !this.paidInvoices.some(payment =>
        payment.orderType !== 'DINE_IN_TABLE' &&
        Number(payment.referenceOrderId) === Number(order.id)));
  }

  get hasRetryablePayment(): boolean {
    return this.payments().some(payment =>
      (payment.status || '').toUpperCase() === 'FAILED' &&
      payment.orderType !== 'DINE_IN_TABLE' && payment.orderType !== 'CHECKOUT_ORDER' && Number(payment.balanceDue || 0) > 0);
  }

  // ==========================================
  // REFRESH
  // ==========================================

  refreshCurrentView(): void {

    this.clearMessages();

    if (this.view === 'payments') {
      this.loadPaymentHistory();
    } else {
      this.loadInvoiceHistory();
    }
  }

  // ==========================================
  // CUSTOMER ORDERS
  // ==========================================

  get availableCustomerOrders(): any[] {

    return (this.customerOrders || []).filter(order =>
      Number.isInteger(Number(order?.id)) &&
      Number(order.id) > 0
    );
  }

  get selectedCustomerOrder(): any | null {

    if (!this.orderId) {
      return null;
    }

    return this.availableCustomerOrders.find(order =>
      Number(order.id) === Number(this.orderId)
    ) ?? null;
  }

  getOrderDisplayNumber(order: any): string {

    return String(
      order?.orderNumber ||
      order?.orderCode ||
      order?.id ||
      'Order'
    );
  }

  getOrderAmount(order: any): number | null {

    const rawAmount =
      order?.totalAmount ??
      order?.total ??
      order?.finalAmount ??
      order?.grandTotal ??
      order?.amount;

    const amount = Number(rawAmount);

    return Number.isFinite(amount) && amount > 0
      ? amount
      : null;
  }

  onCustomerOrderSelected(
    value: number | string | null
  ): void {

    this.clearMessages();

    const id = Number(value);

    const order = this.availableCustomerOrders.find(item =>
      Number(item.id) === id
    );

    if (!order || !Number.isInteger(id) || id <= 0) {

      this.orderId = null;
      this.taxableAmount = null;

      return;
    }

    this.orderId = id;

    this.taxableAmount = this.getOrderAmount(order);

    if (this.taxableAmount === null) {
      this.errorMessage.set(
        'The selected order does not have a valid total amount.'
      );
        this.scheduleMessageDismissal();
    }
  }

  onTransactionOrderSelected(
    value: number | string | null
  ): void {

    this.clearMessages();

    const id = Number(value);

    const exists = this.availableCustomerOrders.some(order =>
      Number(order.id) === id
    );

    this.transactionOrderId =
      exists && Number.isInteger(id) && id > 0
        ? id
        : null;
  }

  private syncSelectedOrder(): void {

    if (!this.orderId) {
      return;
    }

    const order = this.availableCustomerOrders.find(item =>
      Number(item.id) === Number(this.orderId)
    );

    if (!order) {
      this.orderId = null;
      this.taxableAmount = null;
      return;
    }

    this.taxableAmount = this.getOrderAmount(order);
  }

  // ==========================================
  // 1. INITIATE PAYMENT
  // ==========================================

  initiatePayment(): void {

    this.clearMessages();

    const customer = this.profile();

    if (!customer?.id) {
      this.errorMessage.set('Customer profile is unavailable.');
        this.scheduleMessageDismissal();
      return;
    }

    const selectedOrder = this.selectedCustomerOrder;

    if (selectedOrder?.paymentMethod === 'RAZORPAY_ADVANCE_COD') {
      this.errorMessage.set('Pay checkout advances from My Orders.');
      this.scheduleMessageDismissal();
      return;
    }
    if (!selectedOrder) {
      this.errorMessage.set('Please select one of your orders.');
        this.scheduleMessageDismissal();
      return;
    }

    const amount = this.getOrderAmount(selectedOrder);

    if (!amount || amount < 1) {
      this.errorMessage.set('Invalid order amount.');
        this.scheduleMessageDismissal();
      return;
    }

    const customerName =
      customer.fullName ||
      `${customer.firstName || ''} ${customer.lastName || ''}`.trim();

    const customerPhone =
      customer.mobileNumber || customer.phone || '';

    if (!customerName || !customer.email || !customerPhone) {
      this.errorMessage.set(
        'Your name, email and phone number are required.'
      );
        this.scheduleMessageDismissal();
      return;
    }

    // Partial payments must not be activated yet.
    if (this.allowPartialPayment) {
      this.errorMessage.set(
        'Partial payments are temporarily unavailable.'
      );
        this.scheduleMessageDismissal();
      return;
    }

    const payload: CreatePaymentOrderRequest = {

      customerId: customer.id,

      customerName,

      customerEmail: customer.email,

      customerPhone,

      orderType: this.orderType,

      referenceOrderId: Number(selectedOrder.id),

      taxableAmount: amount,

      paymentMode: this.paymentMode,

      allowPartialPayment: false,

      notes: this.paymentNotes.trim() || undefined
    };

    this.paymentSubmitting.set(true);

    this.paymentService.initiatePayment(payload).subscribe({

      next: transaction => {

        this.selectedPayment.set(transaction);

        this.paymentSubmitting.set(false);

        if (
          !transaction.razorpayKeyId ||
          !transaction.razorpayOrderId
        ) {

          this.errorMessage.set(
            'Razorpay key or order ID was not returned by the backend.'
          );
        this.scheduleMessageDismissal();

          this.loadPaymentHistory();

          return;
        }

        this.openRazorpayCheckout(transaction);
      },

      error: error => {

        console.error('Payment initiation failed:', error);

        this.errorMessage.set(
          this.getErrorMessage(
            error,
            'Unable to initiate payment.'
          )
        );
        this.scheduleMessageDismissal();

        this.paymentSubmitting.set(false);
      }
    });
  }

  // ==========================================
  // RAZORPAY CHECKOUT
  // ==========================================

  private async openRazorpayCheckout(
    transaction: PaymentTransaction
  ): Promise<void> {

    this.clearMessages();

    let loaded = false;

    try {
      loaded = await this.paymentService.loadRazorpayScript();
    } catch (error) {
      console.error('Razorpay script loading failed:', error);
    }

    if (!loaded || !window.Razorpay) {
      this.errorMessage.set(
        'Unable to load Razorpay Checkout. Please check your internet connection and try again.'
      );
        this.scheduleMessageDismissal();
      return;
    }

    // Use the outstanding balance. For a normal full payment this equals
    // totalOrderAmount; for a retry it is the amount still due.
    const amount = Number(
      transaction.balanceDue ?? transaction.totalOrderAmount ?? 0
    );

    if (!Number.isFinite(amount) || amount <= 0) {

      this.errorMessage.set(
        'The backend returned an invalid payment amount.'
      );
        this.scheduleMessageDismissal();

      return;
    }

    const options: RazorpayCheckoutOptions = {

      key: transaction.razorpayKeyId!,

      amount: Math.round(amount * 100),

      currency: transaction.currency || 'INR',

      name: "Godavari's Kitchen",

      description:
        `Order #${transaction.referenceOrderId ?? this.orderId}`,

      order_id: transaction.razorpayOrderId!,

      config: {
        display: {
          hide: [
            {
              method: 'upi',
              flows: ['collect']
            }
          ]
        }
      },

      prefill: {

        name:
          transaction.customerName ||
          this.profile()?.fullName ||
          '',

        email:
          transaction.customerEmail ||
          this.profile()?.email ||
          '',

        contact:
          transaction.customerPhone ||
          this.profile()?.mobileNumber ||
          this.profile()?.phone ||
          ''
      },

      theme: {
        color: '#8b3f26'
      },

      handler: response => {
        this.handlePaymentSuccess(response, transaction);
      },

      modal: {
        ondismiss: () => {

          this.successMessage.set(
            'Payment window closed. You can check the status in payment history.'
          );
        this.scheduleMessageDismissal();

          this.loadPaymentHistory();
        }
      }
    };

    try {
      const checkout = new window.Razorpay(options);

      checkout.on('payment.failed', response => {
        this.handlePaymentFailure(response, transaction);
      });

      checkout.open();
    } catch (error) {
      console.error('Unable to open Razorpay Checkout:', error);
      this.errorMessage.set(
        'Unable to open the Razorpay payment window. Please try again.'
      );
        this.scheduleMessageDismissal();
    }
  }

  // ==========================================
  // 2. VERIFY PAYMENT
  // ==========================================

  private handlePaymentSuccess(
    response: RazorpayCheckoutResponse,
    transaction: PaymentTransaction
  ): void {

    this.paymentSubmitting.set(true);

    this.verificationMessage.set(
      'Verifying payment securely...'
    );

    this.paymentService.verifyPayment({

      razorpayOrderId: response.razorpay_order_id,

      razorpayPaymentId: response.razorpay_payment_id,

      razorpaySignature: response.razorpay_signature

    }).subscribe({

      next: result => {

        this.paymentSubmitting.set(false);

        this.verificationMessage.set('');

        if (result?.signatureValid === true) {
          this.successMessage.set(
            result.securityMessage ||
            result.message ||
            'Payment signature verified successfully.'
          );
        this.scheduleMessageDismissal();
        } else {
          this.errorMessage.set(
            result?.securityMessage ||
            result?.message ||
            'Payment verification failed. Please contact support.'
          );
        this.scheduleMessageDismissal();
        }

        this.loadPaymentHistory();
        this.loadPaymentDetails(transaction.id);
      },

      error: error => {

        console.error('Payment verification failed:', error);

        this.paymentSubmitting.set(false);

        this.verificationMessage.set('');

        this.errorMessage.set(
          this.getErrorMessage(
            error,
            'Payment was submitted, but verification could not be completed. Check payment status before retrying.'
          )
        );
        this.scheduleMessageDismissal();

        this.loadPaymentHistory();
      }
    });
  }

  // ==========================================
  // 3. PAYMENT STATUS
  // ==========================================

  checkPaymentStatus(paymentId: number): void {

    this.clearMessages();

    this.actionLoading.set(true);

    this.paymentService.getPaymentStatus(paymentId).subscribe({

      next: status => {

        this.selectedStatus.set(status);
        this.actionLoading.set(false);
        this.scrollToSection('payment-status-section');
      },

      error: error => {

        this.errorMessage.set(
          this.getErrorMessage(
            error,
            'Unable to retrieve payment status.'
          )
        );
        this.scheduleMessageDismissal();

        this.actionLoading.set(false);
      }
    });
  }

  // ==========================================
  // 4. PAYMENT FAILURE
  // ==========================================

  private handlePaymentFailure(
    response: any,
    transaction: PaymentTransaction
  ): void {

    const failure = response?.error || {};

    const failureCode =
      failure.code || 'RAZORPAY_PAYMENT_FAILED';

    const failureReason =
      failure.description ||
      failure.reason ||
      'Payment was not completed.';

    this.paymentService.recordPaymentFailure(
      transaction.id,
      {
        failureCode,
        failureReason,
        razorpayPaymentId: failure.metadata?.payment_id
      }
    ).subscribe({

      next: () => {

        this.errorMessage.set(failureReason);
        this.scheduleMessageDismissal();

        this.loadPaymentHistory();
      },

      error: error => {

        console.error('Failure recording failed:', error);

        this.errorMessage.set(
          `${failureReason} The failure record could not be saved.`
        );
        this.scheduleMessageDismissal();

        this.loadPaymentHistory();
      }
    });
  }

  // ==========================================
  // 5. RETRY PAYMENT
  // ==========================================

  retryPayment(paymentId: number): void {

    this.clearMessages();

    if (this.actionLoading() || this.paymentSubmitting()) {
      return;
    }

    if (!Number.isInteger(paymentId) || paymentId <= 0) {
      this.errorMessage.set('Invalid payment transaction.');
      this.scheduleMessageDismissal();
      return;
    }

    const payment =
      this.payments().find(item => item.id === paymentId) ??
      (this.selectedPayment()?.id === paymentId
        ? this.selectedPayment()
        : null);

    // Retrieve the transaction first if it is not in the currently loaded history.
    if (!payment) {
      this.actionLoading.set(true);

      this.paymentService.getPaymentDetails(paymentId).subscribe({
        next: details => {
          this.actionLoading.set(false);
          this.startRetry(details);
        },
        error: error => {
          this.actionLoading.set(false);
          this.errorMessage.set(
            this.getErrorMessage(
              error,
              'Unable to retrieve payment details before retrying.'
            )
          );
          this.scheduleMessageDismissal();
        }
      });

      return;
    }

    this.startRetry(payment);
  }

  private startRetry(payment: PaymentTransaction): void {
    if (payment.orderType === 'CHECKOUT_ORDER') {
      this.errorMessage.set('Resume the same checkout advance from My Orders.');
      this.scheduleMessageDismissal();
      return;
    }

    const status = (payment.status || '').toUpperCase();
    const balanceDue = Number(payment.balanceDue ?? 0);
    const retryCount = Number(payment.retryCount ?? 0);

    // The backend remains authoritative; these checks improve the UI experience.
    if (status !== 'FAILED') {
      this.errorMessage.set('Only failed payments can be retried.');
      this.scheduleMessageDismissal();
      return;
    }

    if (!Number.isFinite(balanceDue) || balanceDue <= 0) {
      this.errorMessage.set('There is no outstanding balance to retry.');
      this.scheduleMessageDismissal();
      return;
    }

    if (!Number.isFinite(retryCount) || retryCount >= 5) {
      this.errorMessage.set('The maximum of five payment retries has been reached.');
      this.scheduleMessageDismissal();
      return;
    }

    if (!this.paymentModes.includes(this.retryPaymentMode)) {
      this.errorMessage.set('Please select a supported Razorpay payment method.');
      this.scheduleMessageDismissal();
      return;
    }

    this.clearMessages();
    this.actionLoading.set(true);

    this.paymentService.retryPayment(payment.id, {
      updatedPaymentMode: this.retryPaymentMode,
      retryNote: 'Customer initiated payment retry'
    }).subscribe({

      next: transaction => {

        this.actionLoading.set(false);
        this.selectedPayment.set(transaction);

        if (!transaction.razorpayKeyId || !transaction.razorpayOrderId) {
          this.errorMessage.set(
            'The retry request was accepted, but Razorpay checkout details were not returned. Please refresh payment history before trying again.'
          );
          this.scheduleMessageDismissal();
          this.loadPaymentHistory();
          return;
        }

        this.loadPaymentHistory();
        void this.openRazorpayCheckout(transaction);
      },

      error: error => {

        this.actionLoading.set(false);

        this.errorMessage.set(
          this.getErrorMessage(error, 'Unable to retry payment.')
        );
        this.scheduleMessageDismissal();

        this.loadPaymentHistory();
      }
    });
  }

  // ==========================================
  // 6. PARTIAL PAYMENT
  // ==========================================

  recordPartialPayment(): void {

    this.clearMessages();

    this.errorMessage.set(
      'Partial payment is temporarily unavailable until the backend securely verifies each installment.'
    );
        this.scheduleMessageDismissal();
  }

  // ==========================================
  // 7. PAYMENT HISTORY
  // ==========================================

  // Loaded by loadPaymentHistory().

  // ==========================================
  // 8. PAYMENT DETAILS
  // ==========================================

  loadPaymentDetails(paymentId: number): void {

    this.clearMessages();

    this.actionLoading.set(true);

    this.paymentService.getPaymentDetails(paymentId).subscribe({

      next: payment => {

        this.selectedPayment.set(payment);
        this.actionLoading.set(false);
        this.scrollToSection('payment-details-section');
      },

      error: error => {

        this.errorMessage.set(
          this.getErrorMessage(
            error,
            'Unable to load payment details.'
          )
        );
        this.scheduleMessageDismissal();

        this.actionLoading.set(false);
      }
    });
  }

  // ==========================================
  // 9. ORDER TRANSACTIONS
  // ==========================================

  loadOrderPayments(): void {

    this.clearMessages();

    if (
      !this.transactionOrderId ||
      this.transactionOrderId <= 0
    ) {

      this.errorMessage.set('Please select an order.');
        this.scheduleMessageDismissal();

      return;
    }

    this.orderPayments.set([]);
    this.actionLoading.set(true);

    this.paymentService.getOrderPayments(
      this.transactionOrderType,
      this.transactionOrderId
    ).subscribe({

      next: data => {

        this.orderPayments.set(Array.isArray(data) ? data : []);
        this.actionLoading.set(false);
        if (!data || data.length === 0) {
          this.errorMessage.set('No payment transactions are associated with this order yet. Check the selected order ID and order type.');
        this.scheduleMessageDismissal();
        }
      },

      error: error => {

        this.errorMessage.set(
          this.getErrorMessage(
            error,
            'Unable to load order transactions.'
          )
        );
        this.scheduleMessageDismissal();

        this.actionLoading.set(false);
      }
    });
  }

  // ==========================================
  // 10. INVOICE PDF
  // ==========================================

  downloadInvoice(paymentId: number): void {

    this.downloadPdf(
      paymentId,
      'invoice',
      `Godavaris_Kitchen_Invoice_${paymentId}.pdf`
    );
  }

  // ==========================================
  // 11. RECEIPT PDF
  // ==========================================

  downloadReceipt(paymentId: number): void {

    this.downloadPdf(
      paymentId,
      'receipt',
      `Godavaris_Kitchen_Receipt_${paymentId}.pdf`
    );
  }

  private downloadPdf(
    paymentId: number,
    type: 'invoice' | 'receipt',
    filename: string
  ): void {

    this.clearMessages();

    this.actionLoading.set(true);

    const request = type === 'invoice'
      ? this.paymentService.downloadInvoicePdf(paymentId)
      : this.paymentService.downloadReceiptPdf(paymentId);

    request.subscribe({

      next: blob => {

        if (!blob || blob.size === 0) {

          this.errorMessage.set(
            'The server returned an empty PDF.'
          );
        this.scheduleMessageDismissal();

          this.actionLoading.set(false);

          return;
        }

        this.paymentService.savePdf(blob, filename);

        this.successMessage.set(
          `${type === 'invoice' ? 'Invoice' : 'Receipt'} downloaded.`
        );
        this.scheduleMessageDismissal();

        this.actionLoading.set(false);
      },

      error: error => {

        this.errorMessage.set(
          this.getErrorMessage(
            error,
            `Unable to download ${type} PDF.`
          )
        );
        this.scheduleMessageDismissal();

        this.actionLoading.set(false);
      }
    });
  }

  // ==========================================
  // 12. EMAIL INVOICE
  // ==========================================

  sendInvoiceEmail(paymentId: number): void {

    this.clearMessages();

    this.actionLoading.set(true);

    this.paymentService.sendInvoiceEmail(paymentId).subscribe({

      next: response => {

        if (response.delivered === true) {
          this.successMessage.set(`Invoice email accepted by the mail service for ${response.recipient || 'your email address'}.`);
        this.scheduleMessageDismissal();
        } else {
          this.errorMessage.set(`Invoice email was not sent (${response.deliveryMode || 'delivery unavailable'}). Check SMTP configuration and backend logs.`);
        this.scheduleMessageDismissal();
        }

        this.actionLoading.set(false);

        this.loadPaymentDetails(paymentId);
      },

      error: error => {

        this.errorMessage.set(
          this.getErrorMessage(
            error,
            'Unable to send invoice email.'
          )
        );
        this.scheduleMessageDismissal();

        this.actionLoading.set(false);
      }
    });
  }

  // ==========================================
  // 13. WHATSAPP CONFIRMATION
  // ==========================================

  sendWhatsAppConfirmation(paymentId: number): void {

    this.clearMessages();

    this.actionLoading.set(true);

    this.paymentService.sendWhatsAppConfirmation(
      paymentId,
      {}
    ).subscribe({

      next: response => {

        if (response.delivered === true) {
          this.successMessage.set(`WhatsApp message accepted by Meta for ${response.recipient || 'your registered number'}.`);
        this.scheduleMessageDismissal();
        } else {
          this.errorMessage.set(`WhatsApp message was not accepted (${response.deliveryMode || 'delivery unavailable'}). Check WhatsApp Cloud API configuration.`);
        this.scheduleMessageDismissal();
        }

        this.actionLoading.set(false);

        this.loadPaymentDetails(paymentId);
      },

      error: error => {

        this.errorMessage.set(
          this.getErrorMessage(
            error,
            'Unable to send WhatsApp confirmation.'
          )
        );
        this.scheduleMessageDismissal();

        this.actionLoading.set(false);
      }
    });
  }

  // ==========================================
  // 14. INVOICE HISTORY
  // ==========================================

  // Loaded by loadInvoiceHistory().

  // ==========================================
  // 15. INVOICE DETAILS
  // ==========================================

  loadInvoiceDetails(invoiceId: number): void {

    this.clearMessages();

    this.actionLoading.set(true);

    this.paymentService.getInvoiceDetails(invoiceId).subscribe({

      next: invoice => {

        this.selectedInvoice.set(invoice);

        this.actionLoading.set(false);
        this.scrollToSection('invoice-details-section');
      },

      error: error => {

        this.errorMessage.set(
          this.getErrorMessage(
            error,
            'Unable to load invoice details.'
          )
        );
        this.scheduleMessageDismissal();

        this.actionLoading.set(false);
      }
    });
  }

  // ==========================================
  // 16. CREATE INVOICE
  // ==========================================

  createInvoice(): void {
    this.clearMessages();
    const orderId=this.invoiceOrderId;
    if (!orderId || !this.invoiceEligibleCustomerOrders.some(order => Number(order.id)===Number(orderId))) {
      this.errorMessage.set('Select an eligible delivered order.');
      this.scheduleMessageDismissal();
      return;
    }

    this.actionLoading.set(true);

    this.paymentService.createInvoice(orderId).subscribe({

      next: invoice => {

        this.successMessage.set(
          `Invoice ${invoice.invoiceNumber || invoice.id} created successfully.`
        );
        this.scheduleMessageDismissal();

        this.selectedInvoice.set(invoice);
        this.invoiceOrderId = null;
        this.actionLoading.set(false);
        this.scrollToSection('invoice-details-section');
        this.loadInvoiceHistory();
      },

      error: error => {

        this.errorMessage.set(
          this.getErrorMessage(
            error,
            'Unable to create invoice.'
          )
        );
        this.scheduleMessageDismissal();

        this.actionLoading.set(false);
      }
    });
  }

  // ==========================================
  // SUMMARY GETTERS
  // ==========================================

  get successfulPaymentsCount(): number {

    return this.payments().filter(payment =>
      [
        'SUCCESS',
        'PAID',
        'CAPTURED',
        'COMPLETED'
      ].includes(
        (payment.status || '').toUpperCase()
      )
    ).length;
  }

  get failedPaymentsCount(): number {

    return this.payments().filter(payment =>
      [
        'FAILED',
        'REJECTED'
      ].includes(
        (payment.status || '').toUpperCase()
      )
    ).length;
  }

  get totalPendingBalance(): number {

    /*
     * This is a transaction-list total, not an authoritative
     * order-level outstanding balance. Multiple transactions
     * for one order can cause double counting.
     */
    return this.payments().reduce((total, payment) => {

      const balance = Number(payment.balanceDue || 0);

      return total + (
        Number.isFinite(balance) && balance > 0
          ? balance
          : 0
      );

    }, 0);
  }

  // ==========================================
  // UI HELPERS
  // ==========================================

  displayStatus(status?: string): string {
    const value = (status || 'UNKNOWN').toUpperCase();
    if (['CAPTURED', 'SUCCESS', 'PAID', 'COMPLETED'].includes(value)) return 'SUCCESS';
    if (value === 'PARTIALLY_PAID') return 'PARTIALLY PAID';
    if (['CREATED', 'PENDING', 'PROCESSING'].includes(value)) return 'PENDING';
    if (['FAILED', 'REJECTED'].includes(value)) return 'FAILED';
    if (value === 'PARTIALLY_REFUNDED') return 'PARTIALLY REFUNDED';
    if (value === 'REFUNDED') return 'REFUNDED';
    if (value === 'CANCELLED') return 'CANCELLED';
    return value;
  }

  statusClass(status?: string): string {

    const value = (status || '').toUpperCase();

    if (
      [
        'SUCCESS',
        'PAID',
        'CAPTURED',
        'COMPLETED'
      ].includes(value)
    ) {
      return 'status-success';
    }

    if (
      [
        'FAILED',
        'CANCELLED',
        'REJECTED'
      ].includes(value)
    ) {
      return 'status-failed';
    }

    if (
      [
        'PENDING',
        'CREATED',
        'PROCESSING',
        'PARTIALLY_PAID'
      ].includes(value)
    ) {
      return 'status-pending';
    }

    if (
      [
        'REFUNDED',
        'PARTIALLY_REFUNDED'
      ].includes(value)
    ) {
      return 'status-refunded';
    }

    return 'status-neutral';
  }

  /**
   * Converts API date values into a Date that Angular DatePipe can render.
   * Supports ISO timestamps and the backend format: dd-MM-yyyy hh:mm:ss am/pm.
   */
  toDate(value: string | Date | null | undefined): Date | null {

    if (value === null || value === undefined || value === '') {
      return null;
    }

    if (value instanceof Date) {
      return Number.isNaN(value.getTime()) ? null : value;
    }

    const raw = String(value).trim();

    // Handle values such as "27-11-2026 11:33:08 am".
    const localDateMatch = raw.match(
      /^(\d{1,2})-(\d{1,2})-(\d{4})\s+(\d{1,2}):(\d{2})(?::(\d{2}))?\s*(am|pm)$/i
    );

    if (localDateMatch) {
      const day = Number(localDateMatch[1]);
      const month = Number(localDateMatch[2]);
      const year = Number(localDateMatch[3]);
      let hour = Number(localDateMatch[4]);
      const minute = Number(localDateMatch[5]);
      const second = Number(localDateMatch[6] || 0);
      const meridiem = localDateMatch[7].toLowerCase();

      if (hour < 1 || hour > 12 || minute > 59 || second > 59 ||
          month < 1 || month > 12 || day < 1 || day > 31) {
        return null;
      }

      if (meridiem === 'am' && hour === 12) {
        hour = 0;
      } else if (meridiem === 'pm' && hour !== 12) {
        hour += 12;
      }

      const parsed = new Date(year, month - 1, day, hour, minute, second);

      // Reject impossible calendar dates such as 31-02-2026.
      if (parsed.getFullYear() !== year || parsed.getMonth() !== month - 1 ||
          parsed.getDate() !== day) {
        return null;
      }

      return parsed;
    }

    // Standard ISO strings and other JavaScript-supported date values.
    const parsed = new Date(raw);
    return Number.isNaN(parsed.getTime()) ? null : parsed;
  }

  formatAmount(amount?: number | null): string {

    return Number(amount || 0).toLocaleString(
      'en-IN',
      {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
      }
    );
  }

  closePaymentDetails(): void {

    this.selectedPayment.set(null);

    this.selectedStatus.set(null);
  }

  closeStatusDetails(): void {

    this.selectedStatus.set(null);
  }

  closeInvoiceDetails(): void {

    this.selectedInvoice.set(null);
  }

  private scrollToSection(elementId: string): void {
    setTimeout(() => {
      document.getElementById(elementId)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }, 50);
  }

  clearMessages(): void {
    if (this.messageTimer) {
      clearTimeout(this.messageTimer);
      this.messageTimer = null;
    }
    this.errorMessage.set('');
    this.successMessage.set('');
    this.verificationMessage.set('');
  }

  private scheduleMessageDismissal(): void {
    if (this.messageTimer) {
      clearTimeout(this.messageTimer);
    }
    this.messageTimer = setTimeout(() => {
      this.errorMessage.set('');
      this.successMessage.set('');
      this.messageTimer = null;
    }, this.messageDurationMs);
  }

  private getErrorMessage(
    error: any,
    fallback: string
  ): string {

    return (
      error?.error?.message ||
      error?.error?.error ||
      error?.message ||
      fallback
    );
  }
}