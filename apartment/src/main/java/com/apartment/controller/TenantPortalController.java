package com.apartment.controller;

import com.apartment.model.Tenant;
import com.apartment.service.ApartmentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.math.BigDecimal;
import java.security.Principal;

@Controller
public class TenantPortalController {

    private final ApartmentService apartmentService;

    public TenantPortalController(ApartmentService apartmentService) {
        this.apartmentService = apartmentService;
    }

    @GetMapping("/tenant/status")
    public String viewRentStatus(Principal principal, Model model) {
        Tenant tenant = apartmentService.getTenantByUsername(principal.getName());
        BigDecimal currentBalance = tenant.getTotalBalance();
        boolean hasUnpaidRent = currentBalance.compareTo(BigDecimal.ZERO) > 0;

        model.addAttribute("tenantName", tenant.getFullName());
        model.addAttribute("doorNumber", tenant.getDoorNumber());
        model.addAttribute("monthlyRent", tenant.getMonthlyRent());
        model.addAttribute("currentBalance", currentBalance);
        model.addAttribute("hasUnpaidRent", hasUnpaidRent);
        model.addAttribute("rentStatus", hasUnpaidRent ? "UNPAID RENT" : "RENT PAID / UP TO DATE");
        model.addAttribute("unpaidMonths", tenant.getUnpaidMonths());

        return "tenant-status";
    }
}