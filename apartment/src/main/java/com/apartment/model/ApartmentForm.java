package com.apartment.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Form object for the first-time apartment setup page. */

public class ApartmentForm {

    @NotBlank(message = "Apartment name is required")
    @Size(max = 100, message = "Apartment name must be 100 characters or less")
    private String name;

    @NotNull(message = "Monthly rent is required")
    @DecimalMin(value = "0.01", message = "Monthly rent must be greater than zero")
    @Digits(integer = 10, fraction = 2, message = "Monthly rent can have at most 2 decimal places")
    private BigDecimal monthlyRent;

    @NotNull(message = "Number of doors is required")
    @Min(value = 1, message = "There must be at least 1 door")
    @Max(value = 500, message = "The maximum is 500 doors")
    private Integer totalDoors;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public BigDecimal getMonthlyRent() { return monthlyRent; }
    public void setMonthlyRent(BigDecimal monthlyRent) { this.monthlyRent = monthlyRent; }

    public Integer getTotalDoors() { return totalDoors; }
    public void setTotalDoors(Integer totalDoors) { this.totalDoors = totalDoors; }
}
