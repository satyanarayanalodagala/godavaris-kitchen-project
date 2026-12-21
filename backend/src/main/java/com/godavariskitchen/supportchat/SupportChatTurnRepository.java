package com.godavariskitchen.supportchat;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface SupportChatTurnRepository extends JpaRepository<SupportChatTurn,String> {
    Optional<SupportChatTurn> findByIdAndCustomerId(String id, Long customerId);
}
