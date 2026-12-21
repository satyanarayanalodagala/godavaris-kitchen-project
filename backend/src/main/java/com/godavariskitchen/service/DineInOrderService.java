package com.godavariskitchen.service;

import java.util.List;

import com.godavariskitchen.dto.request.DineInOrderCreateRequest;
import com.godavariskitchen.dto.request.DineInReorderRequest;
import com.godavariskitchen.dto.request.DiningFeedbackRequest;
import com.godavariskitchen.dto.request.PreOrderFoodRequest;
import com.godavariskitchen.dto.request.RemainingPaymentRequest;
import com.godavariskitchen.dto.response.DineInInvoiceResponse;
import com.godavariskitchen.dto.response.DineInOrderResponse;
import com.godavariskitchen.dto.response.TableBillResponse;

public interface DineInOrderService {

    // FEATURE #104: PRE-ORDER FOOD
    DineInOrderResponse createPreOrder(PreOrderFoodRequest request);

    // FEATURE #105: ORDER CREATION (LIVE TABLE DINE-IN)
    DineInOrderResponse createDineInOrder(DineInOrderCreateRequest request);

    // FEATURE #106: ORDER STATUS
    DineInOrderResponse getOrderStatus(Long orderId);

    // FEATURE #107: KITCHEN QUEUE
    List<DineInOrderResponse> getKitchenQueue();

    // FEATURE #108: READY STATUS
    DineInOrderResponse markOrderReady(Long orderId);

    // FEATURE #109: SERVED STATUS
    DineInOrderResponse markOrderServed(Long orderId);

    // FEATURE #110: REMAINING PAYMENT
    DineInOrderResponse payRemainingBalance(Long orderId, RemainingPaymentRequest request);

    // FEATURE #111: INVOICE
    DineInInvoiceResponse generateInvoice(Long orderId);

    // FEATURE #112: DINING FEEDBACK
    DineInOrderResponse submitDiningFeedback(Long orderId, DiningFeedbackRequest request);

    // FEATURE #113: DINING HISTORY
    List<DineInOrderResponse> getCustomerDiningHistory(Long customerId);

    // FEATURE #114: REORDER
    DineInOrderResponse reorderDineInOrder(Long orderId, DineInReorderRequest request);

    // FEATURE #115: TABLE BILLING
    TableBillResponse getTableBill(Long tableId);
}