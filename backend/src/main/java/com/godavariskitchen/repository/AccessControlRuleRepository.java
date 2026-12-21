package com.godavariskitchen.repository;

import com.godavariskitchen.entity.AccessControlRule;
import com.godavariskitchen.enums.AccessControlRuleType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AccessControlRuleRepository extends JpaRepository<AccessControlRule, Long> {
    List<AccessControlRule> findByActiveTrueOrderByCreatedAtDesc();
    List<AccessControlRule> findByRuleTypeOrderByCreatedAtDesc(AccessControlRuleType ruleType);
}