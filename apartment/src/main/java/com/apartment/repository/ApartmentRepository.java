package com.apartment.repository;

import com.apartment.model.Apartment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ApartmentRepository extends JpaRepository<Apartment, Long> {
    Optional<Apartment> findByOwnerUsernameIgnoreCase(String ownerUsername);
    boolean existsByOwnerId(Long ownerId);
}
