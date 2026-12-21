package com.apartment.repository;

import com.apartment.model.Owner;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OwnerRepository extends JpaRepository<Owner, Long> {
    Optional<Owner> findByUsernameIgnoreCase(String username);
    boolean existsByUsernameIgnoreCase(String username);
}
