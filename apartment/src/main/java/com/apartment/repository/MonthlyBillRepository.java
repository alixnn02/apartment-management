package com.apartment.repository;

import com.apartment.model.MonthlyBill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MonthlyBillRepository extends JpaRepository<MonthlyBill, Long> {
    List<MonthlyBill> findByTenantIdOrderByBillingMonthAsc(Long tenantId);
    boolean existsByTenantIdAndBillingMonth(Long tenantId, String billingMonth);
}