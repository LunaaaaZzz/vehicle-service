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

@Service
public class VehicleService {

    private final VehicleRepository repository;

    // Spring passes in the repository automatically (constructor injection)
    public VehicleService(VehicleRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> findAll() {
        List<Vehicle> vehicles = repository.findAll();
        List<VehicleResponse> result = new ArrayList<>();
        for (Vehicle v : vehicles) {
            result.add(VehicleResponse.from(v));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public VehicleResponse findByVin(String vin) {
        return VehicleResponse.from(getExisting(vin));
    }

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

    @Transactional
    public void delete(String vin) {
        repository.delete(getExisting(vin));
    }

    // ---------- helpers ----------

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

    static String normalizeVin(String vin) {
        return vin == null ? null : vin.trim().toUpperCase(Locale.ROOT);
    }
}