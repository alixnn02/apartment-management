package com.apartment.controller;

import com.apartment.model.Apartment;
import com.apartment.model.PaymentMode;
import com.apartment.model.Tenant;
import com.apartment.service.ApartmentService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;

@Controller
public class DashboardController {

    private final ApartmentService apartmentService;

    public DashboardController(ApartmentService apartmentService) {
        this.apartmentService = apartmentService;
    }

    // The tenant form must never be able to set identity, role, ownership or bills.
    @InitBinder("editingTenant")
    void restrictTenantBinding(WebDataBinder binder) {
        binder.setDisallowedFields("id", "role", "apartment*", "bills*");
    }

    // The owner's apartment, or null if they have not finished setup yet.
    private Apartment currentApartment(Principal principal) {
        return apartmentService.findApartmentByOwner(principal.getName()).orElse(null);
    }

    @GetMapping("/")
    public String adminDashboard(@RequestParam(value = "tenantId", required = false) Long tenantId,
                                 @RequestParam(value = "editId", required = false) Long editId,
                                 Principal principal,
                                 Model model) {
        Apartment apartment = currentApartment(principal);
        if (apartment == null) {
            return "redirect:/setup";
        }

        List<Tenant> tenants = apartmentService.getTenants(apartment);

        // Only pick from this owner's own tenants.
        Tenant selectedTenant = tenants.isEmpty() ? null : tenants.get(0);
        if (tenantId != null) {
            selectedTenant = tenants.stream()
                    .filter(t -> t.getId().equals(tenantId))
                    .findFirst()
                    .orElse(selectedTenant);
        }

        Tenant editingTenant = (editId == null) ? null : tenants.stream()
                .filter(t -> t.getId().equals(editId))
                .findFirst()
                .orElse(null);
        boolean isEditing = editingTenant != null;
        if (!isEditing) {
            editingTenant = new Tenant();
            editingTenant.setMonthlyRent(apartment.getMonthlyRent()); // default rent from setup
        }

        int occupiedDoors = tenants.size();

        model.addAttribute("apartment", apartment);
        model.addAttribute("ownerName", principal.getName());
        model.addAttribute("defaultStartMonth", java.time.YearMonth.now().toString());
        model.addAttribute("tenants", tenants);
        model.addAttribute("selectedTenant", selectedTenant);
        model.addAttribute("editingTenant", editingTenant);
        model.addAttribute("isEditing", isEditing);
        model.addAttribute("paymentModes", PaymentMode.values());

        model.addAttribute("totalTenants", occupiedDoors);
        model.addAttribute("vacantDoors", Math.max(0, apartment.getTotalDoors() - occupiedDoors));
        model.addAttribute("totalOutstanding", apartmentService.getTotalOutstandingBalance(tenants));
        model.addAttribute("totalCollected", apartmentService.getTotalCollectedAmount(tenants));
        model.addAttribute("totalUnpaidMonths", apartmentService.getTotalUnpaidMonthsCount(tenants));

        return "dashboard";
    }

    @PostMapping("/admin/tenants")
    public String addTenant(@Valid @ModelAttribute("editingTenant") Tenant tenant,
                            BindingResult result,
                            @RequestParam(value = "startingMonth", required = false) String startingMonth,
                            Principal principal,
                            RedirectAttributes redirectAttributes) {
        Apartment apartment = currentApartment(principal);
        if (apartment == null) {
            return "redirect:/setup";
        }
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please fill out all required fields.");
            return "redirect:/";
        }
        try {
            apartmentService.createTenant(apartment, tenant, startingMonth);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Tenant added for " + tenant.getDoorNumber() + " (Login: " + tenant.getUsername() + ").");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "That door number or username is already in use.");
        }
        return "redirect:/";
    }

    @PostMapping("/admin/tenants/{id}/update")
    public String updateTenant(@PathVariable Long id,
                               @Valid @ModelAttribute("editingTenant") Tenant tenant,
                               BindingResult result,
                               Principal principal,
                               RedirectAttributes redirectAttributes) {
        Apartment apartment = currentApartment(principal);
        if (apartment == null) {
            return "redirect:/setup";
        }
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid tenant update details.");
            return "redirect:/?editId=" + id;
        }
        try {
            apartmentService.updateTenant(apartment, id, tenant);
            redirectAttributes.addFlashAttribute("successMessage", "Tenant updated successfully.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "That door number or username is already in use.");
        }
        return "redirect:/";
    }

    @PostMapping("/admin/tenants/{id}/delete")
    public String deleteTenant(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        Apartment apartment = currentApartment(principal);
        if (apartment == null) {
            return "redirect:/setup";
        }
        try {
            apartmentService.deleteTenant(apartment, id);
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
                          Principal principal,
                          RedirectAttributes redirectAttributes) {
        Apartment apartment = currentApartment(principal);
        if (apartment == null) {
            return "redirect:/setup";
        }
        try {
            apartmentService.addMonthlyBill(apartment, id, billingMonth, amount);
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
                          Principal principal,
                          RedirectAttributes redirectAttributes) {
        Apartment apartment = currentApartment(principal);
        if (apartment == null) {
            return "redirect:/setup";
        }
        try {
            apartmentService.recordPayment(apartment, billId, paymentMode, reference);
            redirectAttributes.addFlashAttribute("successMessage", "Rent payment recorded via " + paymentMode.getLabel() + ".");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/?tenantId=" + tenantId;
    }
}
