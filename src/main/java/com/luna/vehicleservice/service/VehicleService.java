package com.luna.vehicleservice.service;

import com.luna.vehicleservice.dto.VehicleRequest;
import com.luna.vehicleservice.dto.VehicleResponse;
import com.luna.vehicleservice.exception.DuplicateVinException;
import com.luna.vehicleservice.exception.VehicleNotFoundException;
import com.luna.vehicleservice.exception.VinMismatchException;
import com.luna.vehicleservice.model.Vehicle;
import com.luna.vehicleservice.repository.VehicleRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Business logic for vehicles.
 * <p>
 * VINs are case-insensitive: they are trimmed and upper-cased before every lookup and save.
 * Problems are reported as exceptions ({@link VehicleNotFoundException}, {@link DuplicateVinException},
 * {@link VinMismatchException}), which {@code GlobalExceptionHandler} maps to HTTP statuses.
 */
@Service
public class VehicleService {

    private final VehicleRepository repository;

    public VehicleService(VehicleRepository repository) {
        this.repository = repository;
    }

    /** Returns all vehicles. */
    @Transactional(readOnly = true)
    public List<VehicleResponse> findAll() {
        List<Vehicle> vehicles = repository.findAll();
        List<VehicleResponse> result = new ArrayList<>();
        for (Vehicle v : vehicles) {
            result.add(VehicleResponse.from(v));
        }
        return result;
    }

    /**
     * Returns the vehicle with the given VIN.
     *
     * @throws VehicleNotFoundException if no vehicle has that VIN
     */
    @Transactional(readOnly = true)
    public VehicleResponse findByVin(String vin) {
        return VehicleResponse.from(getExisting(vin));
    }

    /**
     * Creates a vehicle. The database assigns its {@code id}.
     *
     * @throws DuplicateVinException if a vehicle with the same VIN already exists
     */
    @Transactional
    public VehicleResponse create(VehicleRequest request) {
        String vin = normalizeVin(request.vin());
        if (repository.existsByVin(vin)) {
            throw new DuplicateVinException(vin);
        }
        Vehicle vehicle = new Vehicle();
        copyFields(request, vehicle);
        try {
            return VehicleResponse.from(repository.saveAndFlush(vehicle));
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateVinException(vin);
        }
    }

    /**
     * Replaces all fields of an existing vehicle.
     *
     * @param vin     VIN from the URL
     * @param request new values; its VIN must match {@code vin}
     * @throws VinMismatchException     if the body VIN differs from the URL VIN
     * @throws VehicleNotFoundException if no vehicle has that VIN
     */
    @Transactional
    public VehicleResponse update(String vin, VehicleRequest request) {
        String pathVin = normalizeVin(vin);
        String bodyVin = normalizeVin(request.vin());
        if (!pathVin.equals(bodyVin)) {
            throw new VinMismatchException(pathVin, bodyVin);
        }
        Vehicle vehicle = getExisting(pathVin);
        copyFields(request, vehicle);
        return VehicleResponse.from(repository.save(vehicle));
    }

    /**
     * Deletes the vehicle with the given VIN.
     *
     * @throws VehicleNotFoundException if no vehicle has that VIN
     */
    @Transactional
    public void delete(String vin) {
        repository.delete(getExisting(vin));
    }

    // --------------------

    private Vehicle getExisting(String vin) {
        String normalized = normalizeVin(vin);
        Optional<Vehicle> result = repository.findByVin(normalized);
        if (result.isEmpty()) {
            throw new VehicleNotFoundException(normalized);
        }
        return result.get();
    }

    private void copyFields(VehicleRequest request, Vehicle vehicle) {
        vehicle.setVin(normalizeVin(request.vin()));
        vehicle.setManufacturerName(request.manufacturerName());
        vehicle.setDescription(request.description());
        vehicle.setHorsePower(request.horsePower());
        vehicle.setModelName(request.modelName());
        vehicle.setModelYear(request.modelYear());
        vehicle.setPurchasePrice(request.purchasePrice());
        vehicle.setFuelType(request.fuelType());
    }

    /** Trims and upper-cases a VIN so that VIN comparisons are case-insensitive. */
    static String normalizeVin(String vin) {
        return vin == null ? null : vin.trim().toUpperCase(Locale.ROOT);
    }
}