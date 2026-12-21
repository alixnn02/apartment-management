package com.apartment.controller;

import com.apartment.model.ApartmentForm;
import com.apartment.service.ApartmentService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/** First-time setup: asks a new owner for their apartment's name, monthly rent and number of doors. */
@Controller
public class SetupController {

    private final ApartmentService apartmentService;

    public SetupController(ApartmentService apartmentService) {
        this.apartmentService = apartmentService;
    }

    @GetMapping("/setup")
    public String setupPage(Principal principal, Model model) {
        if (apartmentService.findApartmentByOwner(principal.getName()).isPresent()) {
            return "redirect:/";
        }
        model.addAttribute("apartmentForm", new ApartmentForm());
        model.addAttribute("ownerName", principal.getName());
        return "setup";
    }

    @PostMapping("/setup")
    public String saveSetup(@Valid @ModelAttribute("apartmentForm") ApartmentForm form,
                            BindingResult result,
                            Principal principal,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        if (apartmentService.findApartmentByOwner(principal.getName()).isPresent()) {
            return "redirect:/";
        }
        model.addAttribute("ownerName", principal.getName());
        if (result.hasErrors()) {
            return "setup";
        }

        try {
            var apartment = apartmentService.createApartment(principal.getName(), form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Welcome! " + apartment.getName() + " is ready. Add your first tenant below.");
        } catch (IllegalArgumentException ex) {
            result.reject("setup.failed", ex.getMessage());
            return "setup";
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            // Double-submit: the apartment was already created a moment ago.
            return "redirect:/";
        }
        return "redirect:/";
    }
}
