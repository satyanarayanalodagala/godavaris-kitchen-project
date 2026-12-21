package com.godavariskitchen.supportchat;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="ai_support_chat_turns", indexes=@Index(name="idx_ai_turn_customer", columnList="customer_id"))
public class SupportChatTurn {
    @Id @Column(name="id", length=36) private String id;
    @Column(name="customer_id",nullable=false) private Long customerId;
    @Column(nullable=false,length=32) private String topic;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    private Boolean satisfied;
    @Version private Long version;
    protected SupportChatTurn() {}
    SupportChatTurn(Long customerId, String topic) {
        this.id=UUID.randomUUID().toString(); this.customerId=customerId; this.topic=topic; this.createdAt=Instant.now();
    }
    public String getId() {return id;}
    public Boolean getSatisfied() {return satisfied;}
    public void setSatisfied(boolean value) {satisfied=value;}
}
