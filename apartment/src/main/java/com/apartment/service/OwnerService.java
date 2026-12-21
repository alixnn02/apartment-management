package com.apartment.service;

import com.apartment.model.Owner;
import com.apartment.repository.OwnerRepository;
import com.apartment.repository.TenantRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OwnerService {

    private final OwnerRepository ownerRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;

    public OwnerService(OwnerRepository ownerRepository,
                        TenantRepository tenantRepository,
                        PasswordEncoder passwordEncoder) {
        this.ownerRepository = ownerRepository;
        this.tenantRepository = tenantRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Creates a new owner account. The password is stored as a BCrypt hash. */
    @Transactional
    public Owner register(String username, String rawPassword) {
        String name = username.trim();
        if (ownerRepository.existsByUsernameIgnoreCase(name) || tenantRepository.existsByUsernameIgnoreCase(name)) {
            throw new IllegalArgumentException("That username is already taken.");
        }
        return ownerRepository.save(new Owner(name, passwordEncoder.encode(rawPassword)));
    }
}
