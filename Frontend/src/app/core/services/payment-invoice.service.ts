
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';

import {
  Observable,
  map,
  throwError
} from 'rxjs';

import { environment } from '../../../environments/environment';

import {
  ApiResponse,
  CreatePaymentOrderRequest,
  CustomerPaymentProfile,
  InvoiceHistoryItem,
  PartialPaymentRequest,
  PaymentNotificationResponse,
  PaymentOrderType,
  PaymentRetryRequest,
  PaymentStatusDetails,
  PaymentTransaction,
  RecordFailedPaymentRequest,
  SignatureVerificationResponse,
  VerifyPaymentRequest,
  WhatsAppReceiptRequest
} from '../models/payment-invoice.models';

@Injectable({
  providedIn: 'root'
})
export class PaymentInvoiceService {

  private readonly baseUrl = environment.apiBaseUrl;

  private readonly paymentUrl =
    `${this.baseUrl}/api/payments`;

  private readonly invoiceUrl =
    `${this.baseUrl}/api/customer/invoices`;

  private razorpayScriptPromise?: Promise<boolean>;

  constructor(
    private readonly http: HttpClient
  ) {}

  // ==========================================
  // RESPONSE HANDLING
  // ==========================================

  private unwrap<T>(response: T | ApiResponse<T>): T {
    if (
      response !== null &&
      typeof response === 'object' &&
      'data' in response
    ) {
      return (response as ApiResponse<T>).data;
    }

    return response as T;
  }

  // ==========================================
  // CUSTOMER PROFILE
  // ==========================================

  getCustomerProfile(): Observable<CustomerPaymentProfile> {
    return this.http
      .get<
        CustomerPaymentProfile |
        ApiResponse<CustomerPaymentProfile>
      >(
        `${this.baseUrl}/api/customer/profile`
      )
      .pipe(
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // INITIATE PAYMENT
  // ==========================================

  initiatePayment(
    request: CreatePaymentOrderRequest
  ): Observable<PaymentTransaction> {

    return this.http
      .post<
        PaymentTransaction |
        ApiResponse<PaymentTransaction>
      >(
        `${this.paymentUrl}/initiate`,
        request
      )
      .pipe(
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // VERIFY PAYMENT
  // ==========================================

  verifyPayment(
    request: VerifyPaymentRequest
  ): Observable<SignatureVerificationResponse> {

    return this.http
      .post<
        SignatureVerificationResponse |
        ApiResponse<SignatureVerificationResponse>
      >(
        `${this.paymentUrl}/verify-signature`,
        request
      )
      .pipe(
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // RECORD FAILED PAYMENT
  // ==========================================

  recordPaymentFailure(
    paymentId: number,
    request: RecordFailedPaymentRequest
  ): Observable<PaymentTransaction> {

    return this.http
      .post<
        PaymentTransaction |
        ApiResponse<PaymentTransaction>
      >(
        `${this.paymentUrl}/${paymentId}/record-failure`,
        request
      )
      .pipe(
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // CUSTOMER PAYMENT HISTORY
  // ==========================================

  getCustomerPaymentHistory(
    customerId: number
  ): Observable<PaymentTransaction[]> {

    return this.http
      .get<
        PaymentTransaction[] |
        ApiResponse<PaymentTransaction[]>
      >(
        `${this.paymentUrl}/customer/${customerId}/history`
      )
      .pipe(
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // PAYMENT STATUS
  // ==========================================

  getPaymentStatus(
    paymentId: number
  ): Observable<PaymentStatusDetails> {

    return this.http
      .get<
        PaymentStatusDetails |
        ApiResponse<PaymentStatusDetails>
      >(
        `${this.paymentUrl}/${paymentId}/status`
      )
      .pipe(
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // RETRY PAYMENT
  // ==========================================

  retryPayment(
    paymentId: number,
    request: PaymentRetryRequest
  ): Observable<PaymentTransaction> {

    // Basic client-side validation improves feedback, but the backend remains
    // authoritative for ownership, payment status, balance and retry limits.
    if (!Number.isSafeInteger(paymentId) || paymentId <= 0) {
      return throwError(
        () => new Error('A valid payment ID is required to retry payment.')
      );
    }

    const allowedRetryModes = [
      'RAZORPAY_UPI',
      'RAZORPAY_CARD',
      'RAZORPAY_NETBANKING',
      'RAZORPAY_WALLET'
    ];

    const updatedPaymentMode = request?.updatedPaymentMode;

    if (
      !updatedPaymentMode ||
      !allowedRetryModes.includes(updatedPaymentMode)
    ) {
      return throwError(
        () => new Error('Choose a supported Razorpay payment method.')
      );
    }

    return this.http
      .post<
        PaymentTransaction |
        ApiResponse<PaymentTransaction>
      >(
        `${this.paymentUrl}/${paymentId}/retry`,
        request
      )
      .pipe(
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // PARTIAL PAYMENT
  // Keep the UI action disabled until backend
  // installment verification is secured.
  // ==========================================

  recordPartialPayment(
    paymentId: number,
    request: PartialPaymentRequest
  ): Observable<PaymentTransaction> {

    return this.http
      .post<
        PaymentTransaction |
        ApiResponse<PaymentTransaction>
      >(
        `${this.paymentUrl}/${paymentId}/partial`,
        request
      )
      .pipe(
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // PAYMENT DETAILS
  // ==========================================

  getPaymentDetails(
    paymentId: number
  ): Observable<PaymentTransaction> {

    return this.http
      .get<
        PaymentTransaction |
        ApiResponse<PaymentTransaction>
      >(
        `${this.paymentUrl}/${paymentId}`
      )
      .pipe(
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // ORDER PAYMENT TRANSACTIONS
  // ==========================================

  getOrderPayments(
    orderType: PaymentOrderType,
    referenceOrderId: number
  ): Observable<PaymentTransaction[]> {

    return this.http
      .get<
        PaymentTransaction[] |
        ApiResponse<PaymentTransaction[]>
      >(
        `${this.paymentUrl}/order/${orderType}/${referenceOrderId}`
      )
      .pipe(
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // DOWNLOAD INVOICE PDF
  // ==========================================

  downloadInvoicePdf(
    paymentId: number
  ): Observable<Blob> {

    return this.http.get(
      `${this.paymentUrl}/${paymentId}/invoice/pdf`,
      {
        responseType: 'blob'
      }
    );
  }

  // ==========================================
  // DOWNLOAD PAYMENT RECEIPT PDF
  // ==========================================

  downloadReceiptPdf(
    paymentId: number
  ): Observable<Blob> {

    return this.http.get(
      `${this.paymentUrl}/${paymentId}/receipt/download`,
      {
        responseType: 'blob'
      }
    );
  }

  // ==========================================
  // EMAIL INVOICE
  // ==========================================

  sendInvoiceEmail(
    paymentId: number
  ): Observable<PaymentNotificationResponse> {

    return this.http
      .post<
        PaymentNotificationResponse |
        ApiResponse<PaymentNotificationResponse>
      >(
        `${this.paymentUrl}/${paymentId}/invoice/email`,
        {}
      )
      .pipe(
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // WHATSAPP PAYMENT CONFIRMATION
  // ==========================================

  sendWhatsAppConfirmation(
    paymentId: number,
    request: WhatsAppReceiptRequest
  ): Observable<PaymentNotificationResponse> {

    return this.http
      .post<
        PaymentNotificationResponse |
        ApiResponse<PaymentNotificationResponse>
      >(
        `${this.paymentUrl}/${paymentId}/whatsapp-confirmation`,
        request
      )
      .pipe(
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // INVOICE HISTORY
  // ==========================================

  getInvoiceHistory(
    status?: string
  ): Observable<InvoiceHistoryItem[]> {

    let params = new HttpParams();

    if (status) {
      params = params.set('status', status);
    }

    return this.http
      .get<
        InvoiceHistoryItem[] |
        ApiResponse<InvoiceHistoryItem[]>
      >(
        `${this.invoiceUrl}/history`,
        { params }
      )
      .pipe(
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // SINGLE INVOICE DETAILS
  // ==========================================

  getInvoiceDetails(
    invoiceId: number
  ): Observable<InvoiceHistoryItem> {

    return this.http
      .get<
        InvoiceHistoryItem |
        ApiResponse<InvoiceHistoryItem>
      >(
        `${this.invoiceUrl}/history/${invoiceId}`
      )
      .pipe(
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // CREATE INVOICE FOR ORDER
  // ==========================================

  createInvoice(
    orderId: number
  ): Observable<InvoiceHistoryItem> {

    return this.http
      .post<
        InvoiceHistoryItem |
        ApiResponse<InvoiceHistoryItem>
      >(
        `${this.invoiceUrl}/create/${orderId}`,
        {}
      )
      .pipe(
        map(response => this.unwrap(response))
      );
  }

  // ==========================================
  // SAVE / DOWNLOAD PDF
  // ==========================================

  savePdf(
    blob: Blob,
    filename: string
  ): void {

    const url = window.URL.createObjectURL(blob);

    const anchor = document.createElement('a');

    anchor.href = url;
    anchor.download = filename;

    document.body.appendChild(anchor);

    anchor.click();
    anchor.remove();

    window.setTimeout(() => {
      window.URL.revokeObjectURL(url);
    }, 1000);
  }

  // ==========================================
  // LOAD RAZORPAY CHECKOUT SCRIPT
  // ==========================================

  loadRazorpayScript(): Promise<boolean> {

    // Avoid loading the script again if it is ready.
    if (window.Razorpay) {
      return Promise.resolve(true);
    }

    // Reuse an existing loading request.
    if (this.razorpayScriptPromise) {
      return this.razorpayScriptPromise;
    }

    this.razorpayScriptPromise = new Promise<boolean>(
      resolve => {

        const scriptUrl =
          'https://checkout.razorpay.com/v1/checkout.js';

        let script = document.querySelector(
          `script[src="${scriptUrl}"]`
        ) as HTMLScriptElement | null;

        const finish = (loaded: boolean): void => {
          const available = loaded && !!window.Razorpay;

          if (!available) {
            this.razorpayScriptPromise = undefined;
          }

          resolve(available);
        };

        if (script) {

          // Reuse an existing script element.
          script.addEventListener(
            'load',
            () => finish(true),
            { once: true }
          );

          script.addEventListener(
            'error',
            () => finish(false),
            { once: true }
          );

          // Handle the case where it became available
          // between the initial check and event registration.
          if (window.Razorpay) {
            finish(true);
          }

          return;
        }

        script = document.createElement('script');

        script.src = scriptUrl;
        script.async = true;

        script.onload = () => finish(true);

        script.onerror = () => {
          script?.remove();
          finish(false);
        };

        document.body.appendChild(script);
      }
    );

    return this.razorpayScriptPromise;
  }
}
