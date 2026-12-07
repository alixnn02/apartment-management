package com.apartment.controller;

import com.apartment.model.PaymentMode;
import com.apartment.model.Tenant;
import com.apartment.service.ApartmentService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
public class DashboardController {

    private final ApartmentService apartmentService;

    public DashboardController(ApartmentService apartmentService) {
        this.apartmentService = apartmentService;
    }

    @GetMapping("/")
    public String adminDashboard(@RequestParam(value = "tenantId", required = false) Long tenantId,
                                 @RequestParam(value = "editId", required = false) Long editId,
                                 Model model) {
        var tenants = apartmentService.getAllTenants();

        Tenant selectedTenant = null;
        if (!tenants.isEmpty()) {
            selectedTenant = (tenantId != null)
                    ? apartmentService.getTenantById(tenantId)
                    : tenants.get(0);
        }

        Tenant editingTenant = (editId != null)
                ? apartmentService.getTenantById(editId)
                : new Tenant();

        model.addAttribute("tenants", tenants);
        model.addAttribute("selectedTenant", selectedTenant);
        model.addAttribute("editingTenant", editingTenant);
        model.addAttribute("isEditing", editId != null);
        model.addAttribute("paymentModes", PaymentMode.values());

        model.addAttribute("totalTenants", tenants.size());
        model.addAttribute("totalOutstanding", apartmentService.getTotalOutstandingBalance());
        model.addAttribute("totalCollected", apartmentService.getTotalCollectedAmount());
        model.addAttribute("totalUnpaidMonths", apartmentService.getTotalUnpaidMonthsCount());

        return "dashboard";
    }

    @PostMapping("/admin/tenants")
    public String addTenant(@Valid @ModelAttribute("editingTenant") Tenant tenant,
                            BindingResult result,
                            @RequestParam(value = "startingMonth", required = false) String startingMonth,
                            RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please fill out all required fields.");
            return "redirect:/";
        }
        try {
            apartmentService.createTenant(tenant, startingMonth);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Tenant added for " + tenant.getDoorNumber() + " (Login: " + tenant.getUsername() + ").");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/";
    }

    @PostMapping("/admin/tenants/{id}/update")
    public String updateTenant(@PathVariable Long id,
                               @Valid @ModelAttribute("editingTenant") Tenant tenant,
                               BindingResult result,
                               RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid tenant update details.");
            return "redirect:/?editId=" + id;
        }
        try {
            apartmentService.updateTenant(id, tenant);
            redirectAttributes.addFlashAttribute("successMessage", "Tenant updated successfully.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/";
    }

    @PostMapping("/admin/tenants/{id}/delete")
    public String deleteTenant(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            apartmentService.deleteTenant(id);
            redirectAttributes.addFlashAttribute("successMessage", "Tenant deleted.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/";
    }

    @PostMapping("/admin/tenants/{id}/bills")
    public String addBill(@PathVariable Long id,
                          @RequestParam String billingMonth,
                          @RequestParam(required = false) BigDecimal amount,
                          RedirectAttributes redirectAttributes) {
        try {
            apartmentService.addMonthlyBill(id, billingMonth, amount);
            redirectAttributes.addFlashAttribute("successMessage", "Added rent bill for " + billingMonth + ".");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/?tenantId=" + id;
    }

    @PostMapping("/bills/{billId}/pay")
    public String payBill(@PathVariable Long billId,
                          @RequestParam PaymentMode paymentMode,
                          @RequestParam(required = false) String reference,
                          @RequestParam Long tenantId,
                          RedirectAttributes redirectAttributes) {
        try {
            apartmentService.recordPayment(billId, paymentMode, reference);
            redirectAttributes.addFlashAttribute("successMessage", "Rent payment recorded via " + paymentMode.getLabel() + ".");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/?tenantId=" + tenantId;
    }
}