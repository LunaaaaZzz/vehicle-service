package com.luna.vehicleservice.controller;

import com.luna.vehicleservice.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class VehicleControllerIntegrationTest {

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private VehicleRepository repository;

    @BeforeEach
    void cleanDatabase() {
        repository.deleteAll();
    }

    // ---------- test data helpers ----------

    private String vehicleJson(String vin) {
        return """
                {
                  "vin": "%s",
                  "manufacturerName": "Honda",
                  "description": "Reliable sedan",
                  "horsePower": 192,
                  "modelName": "Accord",
                  "modelYear": 2023,
                  "purchasePrice": 27500.00,
                  "fuelType": "Gasoline"
                }
                """.formatted(vin);
    }

    private void createVehicle(String vin) throws Exception {
        mockMvc.perform(post("/vehicle")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson(vin)))
                .andExpect(status().isCreated());
    }

    // ---------- happy paths ----------

    @Test
    void getAll_emptyDatabase_returnsEmptyList() throws Exception {
        mockMvc.perform(get("/vehicle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void create_returns201WithIdAndLocation() throws Exception {
        mockMvc.perform(post("/vehicle")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson("1hgcm82633a004352")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/vehicle/1HGCM82633A004352"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.vin").value("1HGCM82633A004352"))
                .andExpect(jsonPath("$.manufacturerName").value("Honda"))
                .andExpect(jsonPath("$.purchasePrice").value(27500.00));
    }

    @Test
    void getByVin_isCaseInsensitive() throws Exception {
        createVehicle("ABC123");

        mockMvc.perform(get("/vehicle/abc123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vin").value("ABC123"));
    }

    @Test
    void getAll_returnsCreatedVehicles() throws Exception {
        createVehicle("AAA111");
        createVehicle("BBB222");

        mockMvc.perform(get("/vehicle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void update_returns200WithNewValues() throws Exception {
        createVehicle("ABC123");
        String updated = vehicleJson("ABC123")
                .replace("\"Accord\"", "\"Accord Sport\"")
                .replace("192", "200");

        mockMvc.perform(put("/vehicle/ABC123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updated))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modelName").value("Accord Sport"))
                .andExpect(jsonPath("$.horsePower").value(200));
    }

    @Test
    void delete_returns204AndRemovesVehicle() throws Exception {
        createVehicle("ABC123");

        mockMvc.perform(delete("/vehicle/ABC123"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        mockMvc.perform(get("/vehicle/ABC123"))
                .andExpect(status().isNotFound());
    }

    // ---------- error paths ----------

    @Test
    void getByVin_unknown_returns404() throws Exception {
        mockMvc.perform(get("/vehicle/NOPE"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Vehicle with VIN 'NOPE' not found"));
    }

    @Test
    void create_duplicateVinDifferentCase_returns409() throws Exception {
        createVehicle("ABC123");

        mockMvc.perform(post("/vehicle")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson("abc123")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void create_malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/vehicle")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"vin\": \"ABC\", "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void create_emptyBody_returns400() throws Exception {
        mockMvc.perform(post("/vehicle")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_missingAndInvalidFields_returns422WithFieldErrors() throws Exception {
        String invalid = """
                { "vin": "", "horsePower": -5, "modelYear": 2023, "purchasePrice": 1.234 }
                """;

        mockMvc.perform(post("/vehicle")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalid))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.errors", hasSize(6)))
                .andExpect(jsonPath("$.errors[?(@.field == 'horsePower')].message")
                        .value("horsePower must be greater than 0"))
                .andExpect(jsonPath("$.errors[?(@.field == 'vin')].message")
                        .value("vin is required"));
    }

    @Test
    void create_wrongFieldType_returns422() throws Exception {
        String wrongType = vehicleJson("ABC123").replace("192", "\"abc\"");

        mockMvc.perform(post("/vehicle")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongType))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errors[0].field").value("horsePower"));
    }

    @Test
    void update_vinMismatch_returns422() throws Exception {
        createVehicle("ABC123");

        mockMvc.perform(put("/vehicle/ABC123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson("XYZ999")))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errors[0].field").value("vin"));
    }

    @Test
    void update_unknownVin_returns404() throws Exception {
        mockMvc.perform(put("/vehicle/ABC123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson("ABC123")))
                .andExpect(status().isNotFound());
    }

    @Test
    void delete_unknownVin_returns404() throws Exception {
        mockMvc.perform(delete("/vehicle/NOPE"))
                .andExpect(status().isNotFound());
    }

    @Test
    void create_vinWithCharactersNotAllowedInUrl_returns422AndSavesNothing() throws Exception {
        mockMvc.perform(post("/vehicle")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson("AB C123")))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errors[0].field").value("vin"));

        mockMvc.perform(post("/vehicle")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson("AB/123")))
                .andExpect(status().isUnprocessableContent());

        mockMvc.perform(get("/vehicle"))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void database_rejectsLowercaseVinWrittenDirectly() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbcTemplate.update(
                        "INSERT INTO vehicle (vin, manufacturer_name, horse_power, model_name, model_year, purchase_price, fuel_type) "
                                + "VALUES ('abc123', 'Honda', 192, 'Accord', 2023, 1, 'Gas')"))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }
}