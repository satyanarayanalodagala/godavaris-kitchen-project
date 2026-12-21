package com.godavariskitchen.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.LegalDocument;
import com.godavariskitchen.enums.PolicyType;

public interface LegalDocumentRepository extends JpaRepository<LegalDocument, Long> {

    Optional<LegalDocument> findByPolicyType(PolicyType policyType);
}