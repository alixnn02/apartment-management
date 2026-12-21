package com.apartment.repository;

import com.apartment.model.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TenantRepository extends JpaRepository<Tenant, Long> {
    List<Tenant> findByApartmentIdOrderByDoorNumberAsc(Long apartmentId);
    long countByApartmentId(Long apartmentId);
    boolean existsByApartmentIdAndDoorNumberIgnoreCase(Long apartmentId, String doorNumber);
    boolean existsByUsernameIgnoreCase(String username);
    Optional<Tenant> findByUsername(String username);
}
