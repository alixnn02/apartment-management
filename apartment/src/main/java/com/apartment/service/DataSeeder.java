package com.apartment.service;

import com.apartment.model.MonthlyBill;
import com.apartment.model.PaymentMode;
import com.apartment.model.Tenant;
import com.apartment.repository.MonthlyBillRepository;
import com.apartment.repository.TenantRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedDatabase(TenantRepository tenantRepo,
                                   MonthlyBillRepository billRepo,
                                   PasswordEncoder encoder) {
        return args -> {
            if (tenantRepo.count() > 0) return;

            Tenant t1 = tenantRepo.save(new Tenant(
                    "Marco Santos", "0917-555-0101", "Door 1A",
                    new BigDecimal("8500.00"), PaymentMode.GCASH,
                    "marco", encoder.encode("pass123")
            ));
            Tenant t2 = tenantRepo.save(new Tenant(
                    "Elena Reyes", "0918-555-0102", "Door 1B",
                    new BigDecimal("9000.00"), PaymentMode.BANK_TRANSFER,
                    "elena", encoder.encode("pass123")
            ));
            Tenant t3 = tenantRepo.save(new Tenant(
                    "Daniel Cruz", "0919-555-0103", "Door 2A",
                    new BigDecimal("8500.00"), PaymentMode.CASH,
                    "daniel", encoder.encode("pass123")
            ));

            MonthlyBill m1 = new MonthlyBill("2026-10", new BigDecimal("8500.00"), true, t1);
            m1.setPaymentModeUsed(PaymentMode.GCASH);
            m1.setPaymentReference("GC-882910");
            m1.setPaidDate(LocalDate.of(2026, 10, 5));

            MonthlyBill m2 = new MonthlyBill("2026-11", new BigDecimal("8500.00"), false, t1);

            MonthlyBill e1 = new MonthlyBill("2026-11", new BigDecimal("9000.00"), false, t2);

            MonthlyBill d1 = new MonthlyBill("2026-11", new BigDecimal("8500.00"), true, t3);
            d1.setPaymentModeUsed(PaymentMode.CASH);
            d1.setPaymentReference("OR-1002");
            d1.setPaidDate(LocalDate.of(2026, 11, 1));

            billRepo.saveAll(List.of(m1, m2, e1, d1));
        };
    }
}