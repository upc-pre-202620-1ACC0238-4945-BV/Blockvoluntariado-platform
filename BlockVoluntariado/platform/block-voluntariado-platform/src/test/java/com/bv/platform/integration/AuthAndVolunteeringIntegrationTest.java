package com.bv.platform.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class AuthAndVolunteeringIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void shouldRegisterStudentAndLoginWithJwtAndVolunteerId() throws Exception {
        String email = "student." + UUID.randomUUID().toString().substring(0, 8) + "@upc.edu.pe";
        String registerJson = """
                {"email": "%s", "password": "Password123!"}
                """.formatted(email);

        mockMvc.perform(post("/api/v1/auth/register/student")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value(email));

        String loginJson = """
                {"username": "%s", "password": "Password123!"}
                """.formatted(email);

        var loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(blankOrNullString())))
                .andExpect(jsonPath("$.volunteerId", notNullValue()))
                .andReturn();

        var body = JsonParserFactory.getJsonParser().parseMap(loginResult.getResponse().getContentAsString());
        assertNotNull(body.get("token"));
    }

    @Test
    void shouldCreatePublishAndFilterConvocatorias() throws Exception {
        String ongEmail = "ong." + UUID.randomUUID().toString().substring(0, 8) + "@ngo.org";
        mockMvc.perform(post("/api/v1/auth/register/ong")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "Password123!"}
                                """.formatted(ongEmail)))
                .andExpect(status().isCreated());

        var loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "%s", "password": "Password123!"}
                                """.formatted(ongEmail)))
                .andExpect(status().isOk())
                .andReturn();

        String token = (String) JsonParserFactory.getJsonParser()
                .parseMap(loginRes.getResponse().getContentAsString())
                .get("token");

        LocalDate eventDate = LocalDate.now().plusDays(10);
        String uniqueTitle = "Park Reforestation " + UUID.randomUUID().toString().substring(0, 6);
        String createPayload = """
                {
                  "title": "%s",
                  "description": "Plant native trees in Lima",
                  "causeType": "Environment",
                  "totalVacancies": 15,
                  "horario": {
                    "startDate": "%s",
                    "endDate": "%s",
                    "startTime": "09:00",
                    "endTime": "12:00"
                  },
                  "ubicacion": {
                    "district": "Miraflores",
                    "addressLine": "Malecon 100",
                    "latitude": -12.1157,
                    "longitude": -77.0469
                  }
                }
                """.formatted(uniqueTitle, eventDate, eventDate);

        var createdRes = mockMvc.perform(post("/api/v1/convocatorias")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("BORRADOR"))
                .andReturn();

        Number convId = (Number) JsonParserFactory.getJsonParser()
                .parseMap(createdRes.getResponse().getContentAsString())
                .get("id");

        mockMvc.perform(patch("/api/v1/convocatorias/" + convId.longValue() + "/publicar")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLICADA"));

        mockMvc.perform(get("/api/v1/convocatorias")
                        .param("causa", "Environment")
                        .param("distrito", "Miraflores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", hasItem(uniqueTitle)));
    }
}
