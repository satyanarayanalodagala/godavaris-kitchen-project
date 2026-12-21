package com.godavariskitchen.repository;

import com.godavariskitchen.entity.BusinessRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BusinessRuleRepository extends JpaRepository<BusinessRule, Long> {
    Optional<BusinessRule> findByRuleKeyIgnoreCase(String ruleKey);
    List<BusinessRule> findByActiveTrue();
}