package com.medisync.repository;

import com.medisync.model.DicomRoutingRule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DicomRoutingRuleRepository extends JpaRepository<DicomRoutingRule, Integer> {
}
