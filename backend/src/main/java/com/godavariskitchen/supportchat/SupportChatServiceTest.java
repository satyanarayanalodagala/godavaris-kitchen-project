package com.godavariskitchen.supportchat;

import com.godavariskitchen.entity.Order;
import com.godavariskitchen.entity.PaymentTransaction;
import com.godavariskitchen.enums.PaymentOrderType;
import com.godavariskitchen.enums.PaymentStatus;
import com.godavariskitchen.enums.OrderStatus;
import com.godavariskitchen.repository.*;
import com.godavariskitchen.service.*;
import com.godavariskitchen.supportchat.SupportChatDtos.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SupportChatServiceTest {
    private OrderRepository orders;
    private PaymentTransactionRepository payments;
    private SupportChatTurnRepository turns;
    private SupportChatClassifier classifier;
    private SupportChatService service;
    @BeforeEach void setUp() {
        orders=mock(OrderRepository.class);
        payments=mock(PaymentTransactionRepository.class);
        turns=mock(SupportChatTurnRepository.class);
        classifier=mock(SupportChatClassifier.class);
        when(classifier.classify(anyString())).thenReturn(Optional.empty());
        when(turns.save(any(SupportChatTurn.class))).thenAnswer(x -> x.getArgument(0));
        service=new SupportChatService(orders,mock(DeliveryAssignmentRepository.class),payments,
            mock(PaymentRefundRecordRepository.class),mock(ReserveTableService.class),
            mock(ReservationHistoryService.class),mock(MenuService.class),
            mock(SupportFaqRepository.class),mock(ContactInformationService.class),
            mock(OpeningHoursRepository.class),turns,classifier);
    }
    private Ask request(String message,String key,String ref) {
        return new Ask(message,key,ref,null,null,null,null);
    }
    @Test void greetingReturnsTenButtonsWithoutCallingAI() {
        assertEquals(10,service.chat(7L,request("Hello",null,null)).questions().size());
        verifyNoInteractions(classifier);
    }
    @Test void actualOwnedOrderStatus() {
        Order order=Order.builder().id(6L).customerId(7L).orderNumber("GK-OWN").status(OrderStatus.READY)
            .totalAmount(new BigDecimal("460.00")).build();
        when(orders.findByCustomerIdOrderByOrderDateDesc(7L)).thenReturn(List.of(order));
        Reply reply=service.chat(7L,request(null,"ORDER","GK-OWN"));
        assertEquals("ANSWER",reply.type());
        assertTrue(reply.answer().contains("READY"));
        assertTrue(reply.answer().contains("460.00"));
        assertTrue(reply.askFeedback());
        assertNotNull(reply.answerId());
    }
    @Test void partialPaymentUsesRecordedBalance() {
        Order order=Order.builder().id(6L).customerId(7L).orderNumber("GK-OWN").build();
        PaymentTransaction payment=PaymentTransaction.builder().customerId(7L)
            .totalOrderAmount(new BigDecimal("460.00")).amountPaid(new BigDecimal("230.00"))
            .balanceDue(new BigDecimal("230.00")).totalRefundedAmount(BigDecimal.ZERO)
            .status(PaymentStatus.PARTIALLY_PAID).build();
        when(orders.findByCustomerIdOrderByOrderDateDesc(7L)).thenReturn(List.of(order));
        when(payments.findByOrderTypeAndReferenceOrderIdOrderByCreatedAtDesc(PaymentOrderType.CHECKOUT_ORDER,6L)).thenReturn(List.of(payment));
        Reply reply=service.chat(7L,request(null,"PAYMENT","GK-OWN"));
        assertEquals("ANSWER",reply.type());
        assertTrue(reply.answer().contains("Recorded remaining balance: ₹230.00"));
        assertTrue(reply.answer().contains("PARTIALLY PAID"));
    }
    @Test void wrongOwnerOrderCannotBeReturned() {
        Order order=Order.builder().id(6L).customerId(9L).orderNumber("GK-OTHER").status(OrderStatus.READY)
            .totalAmount(new BigDecimal("460.00")).build();
        when(orders.findByCustomerIdOrderByOrderDateDesc(7L)).thenReturn(List.of(order));
        assertEquals("FALLBACK",service.chat(7L,request(null,"ORDER","GK-OTHER")).type());
        verifyNoInteractions(payments);
    }
    @Test void unknownQuestionFallsBackWithoutConsent() {
        assertEquals("FALLBACK",service.chat(7L,request("Who invented the telephone?",null,null)).type());
        verifyNoInteractions(classifier);
    }
    @Test void externalClassificationRequiresConsentAndStillUsesTheDatabase() {
        String typed="Could you guide me towards a way to speak with someone?";
        when(classifier.classify(typed)).thenReturn(Optional.of(SupportChatTopic.CONTACT));
        Reply reply=service.chat(7L,new Ask(typed,null,null,null,null,null,null,true));
        verify(classifier).classify(typed);
        assertEquals("CONTACT",reply.topic());
        assertEquals("ANSWER",reply.type());
    }
    @Test void missingAvailabilityDetailsAreRequested() {
        Reply reply=service.chat(7L,request(null,"AVAILABILITY",null));
        assertEquals("NEED_DETAILS",reply.type());
        assertEquals(List.of("date","guests"),reply.requiredFields());
    }
    @Test void feedbackForUnknownOrOtherCustomerAnswerIsRejected() {
        UUID answerId=UUID.randomUUID();
        when(turns.findByIdAndCustomerId(answerId.toString(),7L)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class,()->service.feedback(7L,new Feedback(answerId,false)));
    }
    @Test void noFeedbackReturnsQuestions() {
        SupportChatTurn turn=new SupportChatTurn(7L,"ORDER");
        when(turns.findByIdAndCustomerId(turn.getId(),7L)).thenReturn(Optional.of(turn));
        Reply reply=service.feedback(7L,new Feedback(UUID.fromString(turn.getId()),false));
        assertEquals(10,reply.questions().size());
        assertEquals(Boolean.FALSE,turn.getSatisfied());
    }
}
