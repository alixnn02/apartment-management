package com.apartment.service;

import com.apartment.model.Apartment;
import com.apartment.model.ApartmentForm;
import com.apartment.model.MonthlyBill;
import com.apartment.model.Owner;
import com.apartment.model.PaymentMode;
import com.apartment.model.Tenant;
import com.apartment.repository.ApartmentRepository;
import com.apartment.repository.MonthlyBillRepository;
import com.apartment.repository.OwnerRepository;
import com.apartment.repository.TenantRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Every tenant/bill operation takes the owner's Apartment and refuses to touch
 * anything that belongs to a different apartment, so owners can never see or
 * change each other's data.
 */
@Service
@Transactional
public class ApartmentService {

    private final TenantRepository tenantRepository;
    private final MonthlyBillRepository billRepository;
    private final OwnerRepository ownerRepository;
    private final ApartmentRepository apartmentRepository;
    private final PasswordEncoder passwordEncoder;

    public ApartmentService(TenantRepository tenantRepository,
                            MonthlyBillRepository billRepository,
                            OwnerRepository ownerRepository,
                            ApartmentRepository apartmentRepository,
                            PasswordEncoder passwordEncoder) {
        this.tenantRepository = tenantRepository;
        this.billRepository = billRepository;
        this.ownerRepository = ownerRepository;
        this.apartmentRepository = apartmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ---------- Apartment setup ----------

    @Transactional(readOnly = true)
    public Optional<Apartment> findApartmentByOwner(String ownerUsername) {
        return apartmentRepository.findByOwnerUsernameIgnoreCase(ownerUsername);
    }

    public Apartment createApartment(String ownerUsername, ApartmentForm form) {
        Owner owner = ownerRepository.findByUsernameIgnoreCase(ownerUsername)
                .orElseThrow(() -> new IllegalArgumentException("Owner account not found."));
        if (apartmentRepository.existsByOwnerId(owner.getId())) {
            throw new IllegalArgumentException("Your apartment is already set up.");
        }
        return apartmentRepository.save(new Apartment(
                form.getName().trim(), form.getMonthlyRent(), form.getTotalDoors(), owner));
    }

    // ---------- Tenants ----------

    @Transactional(readOnly = true)
    public List<Tenant> getTenants(Apartment apartment) {
        return tenantRepository.findByApartmentIdOrderByDoorNumberAsc(apartment.getId());
    }

    /** Used by the tenant portal: a tenant looks up only their own account. */
    @Transactional(readOnly = true)
    public Tenant getTenantByUsername(String username) {
        return tenantRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Tenant account not found: " + username));
    }

    private Tenant getOwnedTenant(Apartment apartment, Long id) {
        return tenantRepository.findById(id)
                .filter(t -> belongsTo(apartment, t))
                .orElseThrow(() -> new IllegalArgumentException("Tenant not found: " + id));
    }

    private boolean belongsTo(Apartment apartment, Tenant tenant) {
        return tenant != null
                && tenant.getApartment() != null
                && tenant.getApartment().getId().equals(apartment.getId());
    }

    private boolean isUsernameTaken(String username) {
        return tenantRepository.existsByUsernameIgnoreCase(username)
                || ownerRepository.existsByUsernameIgnoreCase(username);
    }

    public Tenant createTenant(Apartment apartment, Tenant tenant, String startingMonth) {
        String doorNumber = tenant.getDoorNumber().trim();
        String username = tenant.getUsername().trim();

        if (tenantRepository.countByApartmentId(apartment.getId()) >= apartment.getTotalDoors()) {
            throw new IllegalArgumentException("All " + apartment.getTotalDoors()
                    + " doors in " + apartment.getName() + " are already assigned.");
        }
        if (tenantRepository.existsByApartmentIdAndDoorNumberIgnoreCase(apartment.getId(), doorNumber)) {
            throw new IllegalArgumentException("Door " + doorNumber + " is already assigned.");
        }
        if (isUsernameTaken(username)) {
            throw new IllegalArgumentException("Username '" + username + "' is already taken.");
        }
        if (tenant.getPassword() == null || tenant.getPassword().isBlank()) {
            throw new IllegalArgumentException("Initial password is required for the tenant account.");
        }

        // Never trust identity/ownership fields that came from the submitted form.
        tenant.setId(null);
        tenant.setBills(new ArrayList<>());
        tenant.setDoorNumber(doorNumber);
        tenant.setUsername(username);
        tenant.setPassword(passwordEncoder.encode(tenant.getPassword()));
        tenant.setRole("TENANT");
        tenant.setApartment(apartment);
        Tenant saved = tenantRepository.save(tenant);

        YearMonth start;
        try {
            start = (startingMonth == null || startingMonth.isBlank())
                    ? YearMonth.now()
                    : YearMonth.parse(startingMonth);
        } catch (java.time.format.DateTimeParseException ex) {
            throw new IllegalArgumentException("Invalid billing start month.");
        }
        YearMonth now = YearMonth.now();

        for (YearMonth ym = start; !ym.isAfter(now); ym = ym.plusMonths(1)) {
            MonthlyBill bill = new MonthlyBill(ym.toString(), saved.getMonthlyRent(), false, saved);
            billRepository.save(bill);
            saved.getBills().add(bill);
        }
        return saved;
    }

    public Tenant updateTenant(Apartment apartment, Long id, Tenant updatedData) {
        Tenant existing = getOwnedTenant(apartment, id);
        String doorNumber = updatedData.getDoorNumber().trim();
        String username = updatedData.getUsername().trim();

        if (!existing.getDoorNumber().equalsIgnoreCase(doorNumber)
                && tenantRepository.existsByApartmentIdAndDoorNumberIgnoreCase(apartment.getId(), doorNumber)) {
            throw new IllegalArgumentException("Door " + doorNumber + " is already assigned.");
        }
        if (!existing.getUsername().equalsIgnoreCase(username) && isUsernameTaken(username)) {
            throw new IllegalArgumentException("Username '" + username + "' is already taken.");
        }

        existing.setFullName(updatedData.getFullName());
        existing.setPhone(updatedData.getPhone());
        existing.setDoorNumber(doorNumber);
        existing.setMonthlyRent(updatedData.getMonthlyRent());
        existing.setPreferredPaymentMode(updatedData.getPreferredPaymentMode());
        existing.setUsername(username);

        // Only update password if the owner entered a new one
        if (updatedData.getPassword() != null && !updatedData.getPassword().isBlank()) {
            existing.setPassword(passwordEncoder.encode(updatedData.getPassword()));
        }
        return tenantRepository.save(existing);
    }

    public void deleteTenant(Apartment apartment, Long id) {
        Tenant tenant = getOwnedTenant(apartment, id);
        tenantRepository.delete(tenant);
    }

    // ---------- Bills ----------

    public void addMonthlyBill(Apartment apartment, Long tenantId, String billingMonth, BigDecimal amount) {
        Tenant tenant = getOwnedTenant(apartment, tenantId);
        if (billRepository.existsByTenantIdAndBillingMonth(tenantId, billingMonth)) {
            throw new IllegalArgumentException("Rent bill for " + billingMonth + " already exists for this tenant.");
        }
        BigDecimal chargeAmount = (amount != null && amount.compareTo(BigDecimal.ZERO) > 0)
                ? amount
                : tenant.getMonthlyRent();
        MonthlyBill bill = new MonthlyBill(billingMonth, chargeAmount, false, tenant);
        billRepository.save(bill);
    }

    public void recordPayment(Apartment apartment, Long billId, PaymentMode paymentMode, String reference) {
        MonthlyBill bill = billRepository.findById(billId)
                .filter(b -> belongsTo(apartment, b.getTenant()))
                .orElseThrow(() -> new IllegalArgumentException("Bill not found: " + billId));
        bill.setPaid(true);
        bill.setPaymentModeUsed(paymentMode);
        bill.setPaymentReference((reference == null || reference.isBlank()) ? "PAID-DIRECT" : reference.trim());
        bill.setPaidDate(LocalDate.now());
        billRepository.save(bill);
    }

    // ---------- Dashboard totals (for one apartment's tenants) ----------

    public BigDecimal getTotalOutstandingBalance(List<Tenant> tenants) {
        return tenants.stream()
                .map(Tenant::getTotalBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getTotalCollectedAmount(List<Tenant> tenants) {
        return tenants.stream()
                .flatMap(t -> t.getBills().stream())
                .filter(MonthlyBill::isPaid)
                .map(MonthlyBill::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public long getTotalUnpaidMonthsCount(List<Tenant> tenants) {
        return tenants.stream()
                .flatMap(t -> t.getBills().stream())
                .filter(b -> !b.isPaid())
                .count();
    }
}
