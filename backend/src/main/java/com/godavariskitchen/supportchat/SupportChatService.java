package com.godavariskitchen.supportchat;

import com.godavariskitchen.entity.*;
import com.godavariskitchen.enums.PaymentOrderType;
import com.godavariskitchen.repository.*;
import com.godavariskitchen.service.*;
import com.godavariskitchen.security.CustomerScope;
import com.godavariskitchen.dto.response.*;
import com.godavariskitchen.supportchat.SupportChatDtos.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class SupportChatService {
    private static final ZoneId IST=ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd MMM yyyy",Locale.ENGLISH);
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("hh:mm a",Locale.ENGLISH);
    private static final List<Question> QUESTIONS=Arrays.stream(SupportChatTopic.values())
        .map(t -> new Question(t.name(), t.question())).toList();
    private static final Pattern ORDER_REF=Pattern.compile("(?i)\\bGK-[A-Z0-9-]+\\b");
    private final OrderRepository orders;
    private final DeliveryAssignmentRepository deliveries;
    private final PaymentTransactionRepository payments;
    private final PaymentRefundRecordRepository refunds;
    private final ReserveTableService tables;
    private final ReservationHistoryService reservationHistory;
    private final MenuService menu;
    private final SupportFaqRepository faqs;
    private final ContactInformationService contact;
    private final OpeningHoursRepository hours;
    private final SupportChatTurnRepository turns;
    private final SupportChatClassifier classifier;
    public SupportChatService(OrderRepository orders, DeliveryAssignmentRepository deliveries, PaymentTransactionRepository payments,
        PaymentRefundRecordRepository refunds, ReserveTableService tables,
        ReservationHistoryService reservationHistory, MenuService menu,
        SupportFaqRepository faqs, ContactInformationService contact, OpeningHoursRepository hours,
        SupportChatTurnRepository turns, SupportChatClassifier classifier) {
        this.orders=orders; this.deliveries=deliveries; this.payments=payments; this.refunds=refunds; this.tables=tables;
        this.reservationHistory=reservationHistory; this.menu=menu; this.faqs=faqs;
        this.contact=contact; this.hours=hours; this.turns=turns; this.classifier=classifier;
    }

    public Reply welcome(Long customerId) {
        CustomerScope.requireOwner(customerId);
        return new Reply("MENU","Namaste! Welcome to Godavari’s Kitchen. Choose one of these questions or type your own.",
            null,null,QUESTIONS,null,false,List.of());
    }

    public Reply chat(Long customerId, Ask request) {
        CustomerScope.requireOwner(customerId);
        String message=Objects.toString(request.message(),"").trim();
        if (request.questionKey()==null || request.questionKey().isBlank()) {
            if (message.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Enter a question or select a support option.");
            if (SupportChatTopic.greeting(message)) return welcome(customerId);
        }
        Optional<SupportChatTopic> topic=SupportChatTopic.fromKey(request.questionKey());
        if (request.questionKey()!=null && !request.questionKey().isBlank() && topic.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unknown support option.");
        if (topic.isEmpty()) topic=SupportChatTopic.localMatch(message);
        if (topic.isEmpty()) {
            Optional<SupportFaq> exact=exactFaq(message);
            if (exact.isPresent()) return answer(customerId,"FAQ","support_faqs",exact.get().getAnswer());
            if (Boolean.TRUE.equals(request.allowAi())) topic=classifier.classify(message);
        }
        if (topic.isEmpty()) return fallback("I couldn't find a relevant restaurant support answer.");
        SupportChatTopic t=topic.get();
        return switch(t) {
            case ORDER -> order(customerId,request,message);
            case PAYMENT -> payment(customerId,request,message);
            case AVAILABILITY -> availability(customerId,request);
            case RESERVATION -> reservation(customerId,request);
            case MENU -> menu(customerId,request,message);
            case PREORDER, ADVANCE, CANCELLATION -> policy(customerId,t,message);
            case REFUND -> refund(customerId);
            case CONTACT -> contact(customerId);
        };
    }
    @Transactional
    public Reply feedback(Long customerId, Feedback request) {
        CustomerScope.requireOwner(customerId);
        SupportChatTurn turn=turns.findByIdAndCustomerId(request.answerId().toString(),customerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Answer not found."));
        if (turn.getSatisfied()!=null && !turn.getSatisfied().equals(request.satisfied()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Feedback already recorded.");
        turn.setSatisfied(request.satisfied());
        return new Reply("FEEDBACK",request.satisfied()
            ? "Thank you for your feedback! Let me know if you need anything else."
            : "Sorry I couldn't resolve your query. Choose another question, describe your issue, or contact our team.\n"+contactText(),
            null,null,QUESTIONS,null,false,List.of());
    }

    private Optional<Order> ownedOrder(Long customerId, Ask request, String message) {
        String ref=request.orderReference();
        if (ref==null || ref.isBlank()) {
            var matcher=ORDER_REF.matcher(message);
            if (matcher.find()) ref=matcher.group();
        }
        List<Order> own=orders.findByCustomerIdOrderByOrderDateDesc(customerId).stream()
            .filter(o -> Objects.equals(o.getCustomerId(),customerId)).toList();
        if (ref==null || ref.isBlank()) return own.stream().findFirst();
        final String number=ref.trim();
        return own.stream().filter(o -> number.equalsIgnoreCase(o.getOrderNumber())).findFirst();
    }
    private Reply order(Long id, Ask request, String message) {
        return ownedOrder(id,request,message).map(o -> {
            String progress=deliveries.findByReferenceOrderIdOrderByAssignedAtDesc(o.getId()).stream()
                .filter(a -> ("KOT-CHECKOUT-"+o.getId()).equals(a.getKotNumber()))
                .findFirst().map(a -> {
                    String result="\nRecorded delivery status: "+label(a.getStatus());
                    if (a.getEstimatedDeliveryAt()!=null && a.getEstimatedDeliveryAt().isAfter(LocalDateTime.now(IST))
                        && a.getStatus()!=null && Set.of("ASSIGNED","ACCEPTED","PICKED_UP","IN_TRANSIT","NEAR_DESTINATION").contains(a.getStatus().name()))
                        result+="\nEstimated arrival (may change): "+a.getEstimatedDeliveryAt().format(DATE)+" "+a.getEstimatedDeliveryAt().format(TIME);
                    return result;
                }).orElse("");
            return answer(id,"ORDER","orders / delivery_assignments",
                "Order "+o.getOrderNumber()+"\nCurrent status: "+label(o.getStatus())+
                "\nOrder total: "+money(o.getTotalAmount())+progress+"\nSee My Orders for your complete order details.");
        })
            .orElseGet(() -> fallback("I couldn't find a matching order in your account."));
    }
    private Reply payment(Long id, Ask request, String message) {
        Optional<Order> own=ownedOrder(id,request,message);
        if (own.isEmpty()) return fallback("I couldn't find a matching order in your account.");
        Order o=own.get();
        List<PaymentTransaction> matches=payments.findByOrderTypeAndReferenceOrderIdOrderByCreatedAtDesc(PaymentOrderType.CHECKOUT_ORDER,o.getId())
            .stream().filter(p -> Objects.equals(p.getCustomerId(),id)).toList();
        // Do not sum independent gateway attempts or guess a balance.
        if (matches.size()!=1) return fallback("Order "+o.getOrderNumber()+" has no single recorded payment ledger I can summarize safely. Please check My Orders & Payments.");
        PaymentTransaction p=matches.getFirst();
        if (p.getAmountPaid()==null || p.getBalanceDue()==null || p.getStatus()==null)
            return fallback("Payment information is incomplete. Please check My Orders & Payments.");
        return answer(id,"PAYMENT","payment_transactions",
            "Order "+o.getOrderNumber()+"\nRecorded order total: "+money(p.getTotalOrderAmount())+
            "\nRecorded amount paid: "+money(p.getAmountPaid())+"\nRecorded remaining balance: "+money(p.getBalanceDue())+
            "\nPayment status: "+label(p.getStatus())+"\nRefunded amount: "+money(p.getTotalRefundedAmount()));
    }
    private Reply availability(Long id, Ask request) {
        if (request.date()==null || request.guests()==null) {
            List<String> required=new ArrayList<>();
            if(request.date()==null) required.add("date");
            if(request.guests()==null) required.add("guests");
            return new Reply("NEED_DETAILS","Please choose a reservation date and number of guests.",
                "AVAILABILITY",null,List.of(),null,false,List.copyOf(required));
        }
        LocalDate today=LocalDate.now(IST);
        if(request.date().isBefore(today) || request.date().isAfter(today.plusDays(365)))
            return new Reply("NEED_DETAILS","Please choose a date from today to the next 365 days.",
                "AVAILABILITY",null,List.of(),null,false,List.of("date"));
        List<TimeSlotResponse> slots=tables.getAvailableTimeSlots(request.date(),null,request.guests());
        String available=slots.stream().filter(TimeSlotResponse::isAvailable).limit(12)
            .map(s -> s.getDisplayTime()+" ("+s.getRemainingTables()+" matching tables)")
            .collect(Collectors.joining("\n"));
        String text="Availability for "+request.date().format(DATE)+" · "+request.guests()+" guests\n"+
            (available.isBlank() ? "No matching slots are currently available." : available)
            +"\nAvailability may change. Confirm your booking in Reservations.";
        return answer(id,"AVAILABILITY","reservation availability",text);
    }
    private Reply reservation(Long id, Ask request) {
        List<ReserveTableResponse> own=tables.getReserveTablesByCustomerId(id)
            .stream().filter(r -> Objects.equals(r.getCustomerId(),id)).toList();
        if (request.reservationId()!=null)
            own=own.stream().filter(r -> Objects.equals(r.getId(),request.reservationId())).toList();
        if(!own.isEmpty()) {
            ReserveTableResponse r=own.getFirst();
            return answer(id,"RESERVATION","reserve_table",
                "Reservation #"+r.getId()+"\nDate: "+Objects.toString(r.getReservationDate(),"Not recorded")
                +"\nTime: "+Objects.toString(r.getDisplayTime(),"Not recorded")
                +"\nGuests: "+Objects.toString(r.getNumberOfGuests(),"Not recorded")+"\nStatus: "+label(r.getStatus()));
        }
        // Legacy history is only used when the customer did not request a specific reserve-table ID.
        if(request.reservationId()==null) {
            List<ReservationHistoryResponse> legacy=reservationHistory.getReservationHistory(id,null)
                .stream().filter(r -> Objects.equals(r.getCustomerId(),id)).toList();
            if(!legacy.isEmpty()) {
                var r=legacy.getFirst();
                return answer(id,"RESERVATION","reservations","Reservation #"+r.getId()+"\nDate/time: "+
                    Objects.toString(r.getReservationDate(),"Not recorded")+"\nStatus: "+label(r.getStatus()));
            }
        }
        return fallback("I couldn't find a matching reservation in your account.");
    }
    private Reply menu(Long id, Ask request, String message) {
        List<MenuResponse> available=menu.getAvailableMenuItems();
        String query=SupportChatTopic.normalize(request.menuSearch());
        String user=SupportChatTopic.normalize(message);
        if(query.isBlank() && !user.equals(SupportChatTopic.normalize(SupportChatTopic.MENU.question()))) {
            // A full dish name in the question takes precedence over generic menu browsing.
            query=available.stream().map(MenuResponse::getName).filter(Objects::nonNull)
                .map(SupportChatTopic::normalize).filter(n -> !n.isBlank() && (" "+user+" ").contains(" "+n+" "))
                .max(Comparator.comparingInt(String::length)).orElse("");
        }
        final String search=query;
        List<MenuResponse> matches=available.stream().filter(m -> m.getName()!=null &&
            (search.isBlank() || SupportChatTopic.normalize(m.getName()).contains(search)
                || SupportChatTopic.normalize(Objects.toString(m.getCategory(),"")).contains(search))).toList();
        if(matches.isEmpty()) return fallback("No matching available dishes were found in the menu.");
        if(search.isBlank() && !user.isBlank() && !user.equals(SupportChatTopic.normalize(SupportChatTopic.MENU.question()))
            && !Set.of("menu","show menu","show me the menu","what is available").contains(user))
            return new Reply("NEED_DETAILS","Please enter a dish name or category so I can check its current price and availability.",
                "MENU",null,List.of(),null,false,List.of("menuSearch"));
        String listing=matches.stream().limit(8).map(m -> m.getName()+" — "+money(m.getPrice())).collect(Collectors.joining("\n"));
        return answer(id,"MENU","menu",matches.size()+" matching available dishes.\n"+listing+
            (matches.size()>8 ? "\nShowing the first 8. Visit Explore Menu or search for a dish." : ""));
    }
    private Reply policy(Long id, SupportChatTopic topic, String message) {
        Optional<SupportFaq> exact=exactFaq(message);
        if(exact.isEmpty()) exact=exactFaq(topic.question());
        return exact.filter(f -> f.getAnswer()!=null && !f.getAnswer().isBlank())
            .map(f -> answer(id,topic.name(),"support_faqs",f.getAnswer()))
            .orElseGet(() -> fallback("There is no approved FAQ answer for this policy yet."));
    }
    private Optional<SupportFaq> exactFaq(String question) {
        String n=SupportChatTopic.normalize(question);
        if(n.isBlank()) return Optional.empty();
        return faqs.findByActiveTrueOrderByDisplayOrderAsc().stream()
            .filter(f -> SupportChatTopic.normalize(f.getQuestion()).equals(n))
            .filter(f -> f.getAnswer()!=null && !f.getAnswer().isBlank()).findFirst();
    }
    private Reply refund(Long id) {
        List<PaymentTransaction> own=payments.findByCustomerIdOrderByCreatedAtDesc(id).stream()
            .filter(p -> Objects.equals(p.getCustomerId(),id)).toList();
        List<String> rows=new ArrayList<>();
        for(PaymentTransaction payment:own) {
            for(PaymentRefundRecord r:refunds.findByPaymentTransactionIdOrderByCreatedAtDesc(payment.getId())) {
                rows.add("Refund for payment #"+payment.getId()+": "+money(r.getRefundAmount())+" — "+label(r.getStatus()));
                if(rows.size()==3) break;
            }
            if(rows.size()==3) break;
        }
        if(rows.isEmpty()) return answer(id,"REFUND","payment_refund_records","No refund records appear in your account at this time.");
        return answer(id,"REFUND","payment_refund_records","Your recent recorded refund entries:\n"+String.join("\n",rows));
    }
    private String contactText() {
        // Existing public, active contact information is the only source of telephone numbers.
        return contact.getActiveContactInformation().stream().findFirst()
            .map(c -> "Email: "+publicContact(c.getEmail())+"\nPhone: "+publicContact(c.getPhoneNumber()))
            .orElse("Public contact details are not currently listed. Please visit the restaurant Support Center.");
    }
    private static String publicContact(String value) {return value==null || value.isBlank()?"Not listed":value;}
    private Reply contact(Long id) {
        String schedule=hours.findAllByOrderByIdAsc().stream().filter(h -> Boolean.TRUE.equals(h.getActive()))
            .map(h -> label(h.getDayOfWeek())+": "+(Boolean.TRUE.equals(h.getClosed()) ? "Closed"
                : h.getOpenTime()==null || h.getCloseTime()==null ? "Not recorded"
                : h.getOpenTime().format(TIME)+" – "+h.getCloseTime().format(TIME)))
            .collect(Collectors.joining("\n"));
        return answer(id,"CONTACT","contact_information / opening_hours",contactText()+"\nOpening hours (IST):\n"+
            (schedule.isBlank()?"No active opening hours are recorded.":schedule));
    }
    private Reply answer(Long id,String topic,String source,String text) {
        SupportChatTurn turn=turns.save(new SupportChatTurn(id,topic));
        return new Reply("ANSWER",text,topic,source,List.of(),UUID.fromString(turn.getId()),true,List.of());
    }
    private Reply fallback(String text) {
        return new Reply("FALLBACK",text+"\nPlease contact our restaurant administrator or manager.\n"+contactText(),
            null,null,QUESTIONS,null,false,List.of());
    }
    private static String label(Object value) {return value==null?"Not recorded":value.toString().replace('_',' ');}
    private static String money(BigDecimal value) {return value==null?"Not recorded":"₹"+value.toPlainString();}
}
