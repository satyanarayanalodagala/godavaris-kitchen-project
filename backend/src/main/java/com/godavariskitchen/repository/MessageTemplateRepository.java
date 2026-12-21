package com.godavariskitchen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.MessageTemplate;
import com.godavariskitchen.enums.TemplateChannel;

public interface MessageTemplateRepository extends JpaRepository<MessageTemplate, Long> {

    List<MessageTemplate> findByChannelOrderByIdAsc(TemplateChannel channel);

    Optional<MessageTemplate> findByIdAndChannel(Long id, TemplateChannel channel);

    boolean existsByChannelAndTemplateCodeIgnoreCase(TemplateChannel channel, String templateCode);

    boolean existsByChannelAndTemplateCodeIgnoreCaseAndIdNot(TemplateChannel channel, String templateCode, Long id);
}