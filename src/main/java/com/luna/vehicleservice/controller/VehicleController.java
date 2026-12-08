package com.luna.vehicleservice.controller;

import com.luna.vehicleservice.dto.VehicleRequest;
import com.luna.vehicleservice.dto.VehicleResponse;
import com.luna.vehicleservice.service.VehicleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * REST endpoints for vehicles under {@code /vehicle}.
 * Delegates to {@link VehicleService}; errors are handled by
 * {@link com.luna.vehicleservice.exception.GlobalExceptionHandler}.
 */
@RestController
@RequestMapping("/vehicle")
public class VehicleController {

    private final VehicleService service;

    public VehicleController(VehicleService service) {
        this.service = service;
    }

    // GET /vehicle → 200 OK + list of all vehicles
    @GetMapping
    public List<VehicleResponse> getAll() {
        return service.findAll();
    }

    // POST /vehicle → 201 Created + the new vehicle
    @PostMapping
    public ResponseEntity<VehicleResponse> create(@Valid @RequestBody VehicleRequest request) {
        VehicleResponse created = service.create(request);
        URI location = URI.create("/vehicle/" + created.vin());
        return ResponseEntity.created(location).body(created);
    }

    // GET /vehicle/{vin} → 200 OK + one vehicle
    @GetMapping("/{vin}")
    public VehicleResponse getByVin(@PathVariable String vin) {
        return service.findByVin(vin);
    }

    // PUT /vehicle/{vin} → 200 OK + the updated vehicle
    @PutMapping("/{vin}")
    public VehicleResponse update(@PathVariable String vin,
                                  @Valid @RequestBody VehicleRequest request) {
        return service.update(vin, request);
    }

    // DELETE /vehicle/{vin} → 204 No Content
    @DeleteMapping("/{vin}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String vin) {
        service.delete(vin);
    }
}