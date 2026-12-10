package com.apartment.service;

import com.apartment.model.MonthlyBill;
import com.apartment.model.PaymentMode;
import com.apartment.model.Tenant;
import com.apartment.repository.MonthlyBillRepository;
import com.apartment.repository.TenantRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
@Transactional
public class ApartmentService {

    private final TenantRepository tenantRepository;
    private final MonthlyBillRepository billRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsername;

    public ApartmentService(TenantRepository tenantRepository,
                            MonthlyBillRepository billRepository,
                            PasswordEncoder passwordEncoder,
                            @Value("${app.admin.username}") String adminUsername) {
        this.tenantRepository = tenantRepository;
        this.billRepository = billRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
    }

    public List<Tenant> getAllTenants() {
        return tenantRepository.findAllByOrderByDoorNumberAsc();
    }

    public Tenant getTenantById(Long id) {
        return tenantRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tenant not found: " + id));
    }

    public Tenant getTenantByUsername(String username) {
        return tenantRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Tenant account not found: " + username));
    }

    public Tenant createTenant(Tenant tenant, String startingMonth) {
        if (tenantRepository.existsByDoorNumberIgnoreCase(tenant.getDoorNumber())) {
            throw new IllegalArgumentException("Door " + tenant.getDoorNumber() + " is already assigned.");
        }
        if (tenantRepository.existsByUsernameIgnoreCase(tenant.getUsername()) || adminUsername.equalsIgnoreCase(tenant.getUsername())) {
            throw new IllegalArgumentException("Username '" + tenant.getUsername() + "' is already taken.");
        }
        if (tenant.getPassword() == null || tenant.getPassword().isBlank()) {
            throw new IllegalArgumentException("Initial password is required for the tenant account.");
        }

        tenant.setPassword(passwordEncoder.encode(tenant.getPassword()));
        tenant.setRole("TENANT");
        Tenant saved = tenantRepository.save(tenant);

        YearMonth start = (startingMonth == null || startingMonth.isBlank())
                ? YearMonth.now()
                : YearMonth.parse(startingMonth);
        YearMonth now = YearMonth.now();

        for (YearMonth ym = start; !ym.isAfter(now); ym = ym.plusMonths(1)) {
            MonthlyBill bill = new MonthlyBill(ym.toString(), saved.getMonthlyRent(), false, saved);
            billRepository.save(bill);
            saved.getBills().add(bill);
        }
        return saved;
    }

    public Tenant updateTenant(Long id, Tenant updatedData) {
        Tenant existing = getTenantById(id);
        existing.setFullName(updatedData.getFullName());
        existing.setPhone(updatedData.getPhone());
        existing.setDoorNumber(updatedData.getDoorNumber());
        existing.setMonthlyRent(updatedData.getMonthlyRent());
        existing.setPreferredPaymentMode(updatedData.getPreferredPaymentMode());
        existing.setUsername(updatedData.getUsername());

        // Only update password if admin entered a new one
        if (updatedData.getPassword() != null && !updatedData.getPassword().isBlank()) {
            existing.setPassword(passwordEncoder.encode(updatedData.getPassword()));
        }
        return tenantRepository.save(existing);
    }

    public void deleteTenant(Long id) {
        if (!tenantRepository.existsById(id)) {
            throw new IllegalArgumentException("Tenant not found: " + id);
        }
        tenantRepository.deleteById(id);
    }

    public void addMonthlyBill(Long tenantId, String billingMonth, BigDecimal amount) {
        Tenant tenant = getTenantById(tenantId);
        if (billRepository.existsByTenantIdAndBillingMonth(tenantId, billingMonth)) {
            throw new IllegalArgumentException("Rent bill for " + billingMonth + " already exists for this tenant.");
        }
        BigDecimal chargeAmount = (amount != null && amount.compareTo(BigDecimal.ZERO) > 0)
                ? amount
                : tenant.getMonthlyRent();
        MonthlyBill bill = new MonthlyBill(billingMonth, chargeAmount, false, tenant);
        billRepository.save(bill);
    }

    public void recordPayment(Long billId, PaymentMode paymentMode, String reference) {
        MonthlyBill bill = billRepository.findById(billId)
                .orElseThrow(() -> new IllegalArgumentException("Bill not found: " + billId));
        bill.setPaid(true);
        bill.setPaymentModeUsed(paymentMode);
        bill.setPaymentReference((reference == null || reference.isBlank()) ? "PAID-DIRECT" : reference.trim());
        bill.setPaidDate(LocalDate.now());
        billRepository.save(bill);
    }

    public BigDecimal getTotalOutstandingBalance() {
        return getAllTenants().stream()
                .map(Tenant::getTotalBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getTotalCollectedAmount() {
        return billRepository.findAll().stream()
                .filter(MonthlyBill::isPaid)
                .map(MonthlyBill::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public long getTotalUnpaidMonthsCount() {
        return billRepository.findAll().stream()
                .filter(b -> !b.isPaid())
                .count();
    }
}