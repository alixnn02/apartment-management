package com.apartment.model;

public enum PaymentMode {
    CASH("Cash"),
    GCASH("GCash"),
    BANK_TRANSFER("Bank Transfer"),
    CHECK("Check");

    private final String label;

    PaymentMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}