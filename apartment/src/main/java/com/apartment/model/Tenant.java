package com.apartment.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tenants", uniqueConstraints = @UniqueConstraint(columnNames = {"apartment_id", "door_number"}))
public class Tenant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Full name is required")
    @Column(nullable = false)
    private String fullName;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9]{11}$", message = "Phone number must be exactly 11 digits (numbers only)")
    private String phone;

    @NotBlank(message = "Door number is required")
    @Column(name = "door_number", nullable = false)
    private String doorNumber;

    @NotNull(message = "Monthly rent is required")
    @DecimalMin(value = "0.01", message = "Monthly rent must be greater than zero")
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal monthlyRent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMode preferredPaymentMode = PaymentMode.GCASH;

    @NotBlank(message = "Username is required")
    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String role = "TENANT";

    @OneToMany(mappedBy = "tenant", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("billingMonth ASC")
    private List<MonthlyBill> bills = new ArrayList<>();

    // The apartment this tenant lives in. Nullable only so databases created before
    // multi-owner support can be upgraded in place.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "apartment_id")
    private Apartment apartment;

    public Tenant() {}

    public Tenant(String fullName, String phone, String doorNumber, BigDecimal monthlyRent,
                  PaymentMode preferredPaymentMode, String username, String password) {
        this.fullName = fullName;
        this.phone = phone;
        this.doorNumber = doorNumber;
        this.monthlyRent = monthlyRent;
        this.preferredPaymentMode = preferredPaymentMode;
        this.username = username;
        this.password = password;
        this.role = "TENANT";
    }

    public BigDecimal getTotalBalance() {
        return bills.stream()
                .filter(b -> !b.isPaid())
                .map(MonthlyBill::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public List<MonthlyBill> getUnpaidMonths() {
        return bills.stream()
                .filter(b -> !b.isPaid())
                .toList();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getDoorNumber() { return doorNumber; }
    public void setDoorNumber(String doorNumber) { this.doorNumber = doorNumber; }

    public BigDecimal getMonthlyRent() { return monthlyRent; }
    public void setMonthlyRent(BigDecimal monthlyRent) { this.monthlyRent = monthlyRent; }

    public PaymentMode getPreferredPaymentMode() { return preferredPaymentMode; }
    public void setPreferredPaymentMode(PaymentMode preferredPaymentMode) { this.preferredPaymentMode = preferredPaymentMode; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public List<MonthlyBill> getBills() { return bills; }
    public void setBills(List<MonthlyBill> bills) { this.bills = bills; }

    public Apartment getApartment() { return apartment; }
    public void setApartment(Apartment apartment) { this.apartment = apartment; }
}