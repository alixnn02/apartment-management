package com.apartment.model;

import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * The apartment building an owner manages (one per owner).
 * monthlyRent is the default rent pre-filled when the owner adds a tenant.
 */
@Entity
@Table(name = "apartments")
public class Apartment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal monthlyRent;

    @Column(nullable = false)
    private int totalDoors;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false, unique = true)
    private Owner owner;

    public Apartment() {}

    public Apartment(String name, BigDecimal monthlyRent, int totalDoors, Owner owner) {
        this.name = name;
        this.monthlyRent = monthlyRent;
        this.totalDoors = totalDoors;
        this.owner = owner;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public BigDecimal getMonthlyRent() { return monthlyRent; }
    public void setMonthlyRent(BigDecimal monthlyRent) { this.monthlyRent = monthlyRent; }

    public int getTotalDoors() { return totalDoors; }
    public void setTotalDoors(int totalDoors) { this.totalDoors = totalDoors; }

    public Owner getOwner() { return owner; }
    public void setOwner(Owner owner) { this.owner = owner; }
}
