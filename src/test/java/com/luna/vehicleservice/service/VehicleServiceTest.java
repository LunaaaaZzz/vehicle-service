package com.luna.vehicleservice.service;

import com.luna.vehicleservice.dto.VehicleRequest;
import com.luna.vehicleservice.dto.VehicleResponse;
import com.luna.vehicleservice.exception.DuplicateVinException;
import com.luna.vehicleservice.exception.VehicleNotFoundException;
import com.luna.vehicleservice.exception.VinMismatchException;
import com.luna.vehicleservice.model.Vehicle;
import com.luna.vehicleservice.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class VehicleServiceTest {

    private VehicleRepository repository;
    private VehicleService service;

    @BeforeEach
    void setUp() {
        repository = mock(VehicleRepository.class);   // a fake repository: no database needed
        service = new VehicleService(repository);     // constructor injection makes this easy
    }

    // ---------- test data helpers ----------

    private VehicleRequest request(String vin) {
        return new VehicleRequest(vin, "Honda", "Reliable sedan", 192,
                "Accord", 2023, new BigDecimal("27500.00"), "Gasoline");
    }

    private Vehicle vehicle(Long id, String vin) {
        Vehicle v = new Vehicle();
        v.setId(id);
        v.setVin(vin);
        v.setManufacturerName("Honda");
        v.setDescription("Reliable sedan");
        v.setHorsePower(192);
        v.setModelName("Accord");
        v.setModelYear(2023);
        v.setPurchasePrice(new BigDecimal("27500.00"));
        v.setFuelType("Gasoline");
        return v;
    }

    // ---------- normalizeVin ----------

    @Test
    void normalizeVin_trimsAndUppercases() {
        assertThat(VehicleService.normalizeVin("  abc123 ")).isEqualTo("ABC123");
        assertThat(VehicleService.normalizeVin(null)).isNull();
    }

    // ---------- findAll ----------

    @Test
    void findAll_returnsAllVehiclesAsResponses() {
        when(repository.findAll()).thenReturn(List.of(vehicle(1L, "AAA"), vehicle(2L, "BBB")));

        List<VehicleResponse> result = service.findAll();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).vin()).isEqualTo("AAA");
        assertThat(result.get(1).id()).isEqualTo(2L);
    }

    // ---------- findByVin ----------

    @Test
    void findByVin_isCaseInsensitive() {
        when(repository.findByVin("ABC123")).thenReturn(Optional.of(vehicle(1L, "ABC123")));

        VehicleResponse result = service.findByVin("abc123");

        assertThat(result.id()).isEqualTo(1L);
        verify(repository).findByVin("ABC123");   // the lowercase VIN was normalized before searching
    }

    @Test
    void findByVin_throwsWhenMissing() {
        when(repository.findByVin("NOPE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByVin("nope"))
                .isInstanceOf(VehicleNotFoundException.class)
                .hasMessageContaining("NOPE");
    }

    // ---------- create ----------

    @Test
    void create_savesVehicleWithNormalizedVin() {
        when(repository.existsByVin("ABC123")).thenReturn(false);
        when(repository.saveAndFlush(any(Vehicle.class))).thenAnswer(invocation -> {
            Vehicle saved = invocation.getArgument(0);
            saved.setId(1L);                      // pretend the database assigned an id
            return saved;
        });

        VehicleResponse result = service.create(request(" abc123 "));

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.vin()).isEqualTo("ABC123");
        assertThat(result.manufacturerName()).isEqualTo("Honda");
    }

    @Test
    void create_throwsWhenVinAlreadyExists() {
        when(repository.existsByVin("ABC123")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request("abc123")))
                .isInstanceOf(DuplicateVinException.class);
        verify(repository, never()).saveAndFlush(any());   // nothing was saved
    }

    @Test
    void create_translatesDatabaseUniqueViolationToDuplicate() {
        // Simulates two requests racing: the check passes, but the database rejects the insert
        when(repository.existsByVin("ABC123")).thenReturn(false);
        when(repository.saveAndFlush(any(Vehicle.class)))
                .thenThrow(new DataIntegrityViolationException("unique constraint"));

        assertThatThrownBy(() -> service.create(request("ABC123")))
                .isInstanceOf(DuplicateVinException.class);
    }

    // ---------- update ----------

    @Test
    void update_replacesAllFieldsAndKeepsId() {
        when(repository.findByVin("ABC123")).thenReturn(Optional.of(vehicle(1L, "ABC123")));
        when(repository.save(any(Vehicle.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VehicleRequest changes = new VehicleRequest("abc123", "Honda", null, 200,
                "Accord Sport", 2024, new BigDecimal("31000.50"), "Hybrid");
        VehicleResponse result = service.update("ABC123", changes);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.modelName()).isEqualTo("Accord Sport");
        assertThat(result.horsePower()).isEqualTo(200);
        assertThat(result.description()).isNull();   // PUT replaces every field
    }

    @Test
    void update_throwsWhenBodyVinDoesNotMatchUrlVin() {
        assertThatThrownBy(() -> service.update("ABC123", request("XYZ999")))
                .isInstanceOf(VinMismatchException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void update_throwsWhenMissing() {
        when(repository.findByVin("ABC123")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update("ABC123", request("ABC123")))
                .isInstanceOf(VehicleNotFoundException.class);
    }

    // ---------- delete ----------

    @Test
    void delete_removesExistingVehicle() {
        Vehicle existing = vehicle(1L, "ABC123");
        when(repository.findByVin("ABC123")).thenReturn(Optional.of(existing));

        service.delete("abc123");

        verify(repository).delete(existing);
    }

    @Test
    void delete_throwsWhenMissing() {
        when(repository.findByVin("ABC123")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete("ABC123"))
                .isInstanceOf(VehicleNotFoundException.class);
        verify(repository, never()).delete(any());
    }
}