package com.godavariskitchen;

import java.math.BigDecimal;
import java.util.List;
import com.godavariskitchen.enums.*;
import com.godavariskitchen.service.DiningLoyaltyPolicy;
import com.godavariskitchen.service.DiningLoyaltyPolicy.*;

public class DiningLoyaltyPolicyChecks {
    static BigDecimal money(String amount) { return new BigDecimal(amount); }
    static Bill bill(long id, long cid, DineInOrderStatus status, PaymentStatus payment,
                     String subtotal, String total, String balance) {
        return new Bill(id,cid,status,payment,money(subtotal),money(total),money(balance));
    }
    static Settlement tx(long id,long cid,PaymentOrderType type,PaymentStatus status,
            boolean verified,String subtotal,String total,String paid,String balance,String refunded) {
        return new Settlement(id,cid,type,status,PaymentMode.RAZORPAY_UPI,verified,"INR",
                money(subtotal),money(total),money(paid),money(balance),money(refunded));
    }
    static void eq(long expected,long actual,String message) {
        if (expected != actual) throw new AssertionError(message+": expected "+expected+", got "+actual);
    }
    static long points(List<Bill> bills,List<Settlement> txs) {
        return DiningLoyaltyPolicy.earned(34L,bills,txs);
    }
    public static void run() {
        Bill completed=bill(7,34,DineInOrderStatus.COMPLETED,PaymentStatus.PAID,"800","840","0");
        Bill pending=bill(8,34,DineInOrderStatus.PRE_ORDERED,PaymentStatus.PARTIALLY_PAID,"570","598.50","299.25");
        Settlement captured=tx(7,34,PaymentOrderType.DINE_IN_TABLE,PaymentStatus.CAPTURED,true,"800","840","840","0","0");
        Settlement partial=tx(8,34,PaymentOrderType.DINE_IN_TABLE,PaymentStatus.PARTIALLY_PAID,true,"570","598.50","299.25","299.25","0");
        eq(80,points(List.of(completed,pending),List.of(captured,partial)),"completed and partial");
        eq(80,points(List.of(completed,completed),List.of(captured)),"duplicate order");
        eq(0,points(List.of(completed),List.of(captured,captured)),"ambiguous captured payment records");
        eq(0,points(List.of(completed),List.of()),"missing settlement");
        eq(0,points(List.of(pending),List.of(partial)),"advance only");
        eq(0,points(List.of(completed),List.of(tx(7,34,PaymentOrderType.ONLINE_ORDER,PaymentStatus.CAPTURED,true,"800","840","840","0","0"))),"order type isolation");
        eq(0,points(List.of(completed),List.of(tx(7,35,PaymentOrderType.DINE_IN_TABLE,PaymentStatus.CAPTURED,true,"800","840","840","0","0"))),"customer isolation");
        eq(0,points(List.of(completed),List.of(tx(7,34,PaymentOrderType.DINE_IN_TABLE,PaymentStatus.CAPTURED,false,"800","840","840","0","0"))),"unverified capture");
        eq(0,points(List.of(completed),List.of(tx(7,34,PaymentOrderType.DINE_IN_TABLE,PaymentStatus.CAPTURED,true,"800","840","420","420","0"))),"underpayment");
        eq(0,points(List.of(completed),List.of(tx(7,34,PaymentOrderType.DINE_IN_TABLE,PaymentStatus.PARTIALLY_REFUNDED,true,"800","840","840","0","100"))),"refund");
        eq(0,points(List.of(bill(7,34,DineInOrderStatus.CANCELLED,PaymentStatus.PAID,"800","840","0")),List.of(captured)),"cancellation");
        Bill fraction=bill(9,34,DineInOrderStatus.COMPLETED,PaymentStatus.PAID,"109.99","115.49","0");
        eq(10,points(List.of(fraction),List.of(tx(9,34,PaymentOrderType.DINE_IN_TABLE,PaymentStatus.CAPTURED,true,"109.99","115.49","115.49","0","0"))),"round down without GST");
        Balance first=DiningLoyaltyPolicy.reconcile(0,0,0,80);
        eq(80,first.total(),"first reconciliation");
        eq(80,first.available(),"available");
        Balance repeated=DiningLoyaltyPolicy.reconcile(first.total(),0,first.diningEarned(),80);
        eq(80,repeated.total(),"refresh does not double credit");
        Balance refunded=DiningLoyaltyPolicy.reconcile(100,5,80,0);
        eq(20,refunded.total(),"preserve earlier non-dining credits");
        eq(15,refunded.available(),"preserve redeemed points");
        Balance negative=DiningLoyaltyPolicy.reconcile(80,60,80,0);
        eq(0,negative.available(),"never negative");
        System.out.println("PASS: dining rewards (80 pts), customer ownership, completed/partial/refund/cancellation, verified capture, rounding, repeat reconciliation, preserved previous points");
    }
    public static void main(String[] args) { run(); }
}
