package com.luna.vehicleservice.repository;

import com.luna.vehicleservice.model.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Data access for {@link Vehicle}. Spring Data JPA generates the implementation at startup.
 * VIN arguments must already be normalized (upper case).
 */
public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    Optional<Vehicle> findByVin(String vin);

    boolean existsByVin(String vin);
}