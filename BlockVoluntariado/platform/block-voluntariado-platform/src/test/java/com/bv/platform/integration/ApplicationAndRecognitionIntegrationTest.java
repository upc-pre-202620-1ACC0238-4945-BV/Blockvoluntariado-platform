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

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class ApplicationAndRecognitionIntegrationTest {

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
    void shouldPreventDuplicateApplicationsAcceptRecordAttendanceAndVerifyCertificate() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String ongEmail = "ong." + suffix + "@ngo.org";
        String studentEmail = "student." + suffix + "@upc.edu.pe";

        mockMvc.perform(post("/api/v1/auth/register/ong")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + ongEmail + "\",\"password\":\"Password123!\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/auth/register/student")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + studentEmail + "\",\"password\":\"Password123!\"}"))
                .andExpect(status().isCreated());

        var ongLogin = JsonParserFactory.getJsonParser().parseMap(
                mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"username\":\"" + ongEmail + "\",\"password\":\"Password123!\"}"))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString());
        String ongToken = (String) ongLogin.get("token");

        var studentLogin = JsonParserFactory.getJsonParser().parseMap(
                mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"username\":\"" + studentEmail + "\",\"password\":\"Password123!\"}"))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString());
        String studentToken = (String) studentLogin.get("token");
        long volunteerId = ((Number) studentLogin.get("volunteerId")).longValue();
        long studentUserId = ((Number) studentLogin.get("id")).longValue();
        long ongUserId = ((Number) ongLogin.get("id")).longValue();

        // Student can update DNI, student code, and phone number
        String customDni = "7" + String.format("%07d", Math.abs(suffix.hashCode()) % 10_000_000);
        mockMvc.perform(put("/api/v1/volunteers/" + volunteerId + "/profile")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Camila",
                                  "lastName": "Rojas",
                                  "dniDocument": "%s",
                                  "universityName": "UPC",
                                  "studentCode": "U202499999",
                                  "phoneNumber": "+51 987654321"
                                }
                                """.formatted(customDni)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dniDocument").value(customDni))
                .andExpect(jsonPath("$.studentCode").value("U202499999"))
                .andExpect(jsonPath("$.phoneNumber").value("+51 987654321"));

        LocalDate date = LocalDate.now().plusDays(7);
        var convMap = JsonParserFactory.getJsonParser().parseMap(
                mockMvc.perform(post("/api/v1/convocatorias")
                                .header("Authorization", "Bearer " + ongToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "title": "Digital Literacy %s",
                                          "description": "Tech workshops",
                                          "causeType": "Education",
                                          "totalVacancies": 5,
                                          "horario": {"startDate":"%s","endDate":"%s","startTime":"10:00","endTime":"13:00"},
                                          "ubicacion": {"district":"Barranco","addressLine":"Plaza 10","latitude":-12.1492,"longitude":-77.0218}
                                        }
                                        """.formatted(suffix, date, date)))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString());
        long convocatoriaId = ((Number) convMap.get("id")).longValue();

        mockMvc.perform(patch("/api/v1/convocatorias/" + convocatoriaId + "/publicar")
                        .header("Authorization", "Bearer " + ongToken))
                .andExpect(status().isOk());

        // Student applies once -> 201 Created
        var postulacionMap = JsonParserFactory.getJsonParser().parseMap(
                mockMvc.perform(post("/api/v1/convocatorias/" + convocatoriaId + "/postulaciones")
                                .header("Authorization", "Bearer " + studentToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"volunteerId\":" + volunteerId + "}"))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.status").value("PENDIENTE"))
                        .andReturn().getResponse().getContentAsString());
        long postulacionId = ((Number) postulacionMap.get("id")).longValue();

        // Vacancy is immediately reserved upon student registration (5 total -> 1 occupied, 4 remaining)
        mockMvc.perform(get("/api/v1/convocatorias/" + convocatoriaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.occupiedVacancies").value(1))
                .andExpect(jsonPath("$.remainingVacancies").value(4));

        // Duplicate application -> 409 Conflict
        mockMvc.perform(post("/api/v1/convocatorias/" + convocatoriaId + "/postulaciones")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"volunteerId\":" + volunteerId + "}"))
                .andExpect(status().isConflict());

        // NGO accepts application -> 200 OK (keeps reserved spot at 1, no double increment)
        mockMvc.perform(patch("/api/v1/postulaciones/" + postulacionId + "/aceptar")
                        .header("Authorization", "Bearer " + ongToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACEPTADA"));

        mockMvc.perform(get("/api/v1/convocatorias/" + convocatoriaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.occupiedVacancies").value(1))
                .andExpect(jsonPath("$.remainingVacancies").value(4));

        // Reject certificate issuance before activity starts/completes
        mockMvc.perform(post("/api/v1/volunteers/" + volunteerId + "/certificados")
                        .header("Authorization", "Bearer " + ongToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"convocatoriaId\": " + convocatoriaId + "}"))
                .andExpect(status().is4xxClientError());

        // Create activity, start it, record attendance (using schedule duration 3h), and complete activity
        var actMap = JsonParserFactory.getJsonParser().parseMap(
                mockMvc.perform(post("/api/v1/actividades")
                                .header("Authorization", "Bearer " + ongToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"convocatoriaId": %d, "titulo": "Workshop Day", "fechaActividad": "%s"}
                                        """.formatted(convocatoriaId, date)))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString());
        long actividadId = ((Number) actMap.get("id")).longValue();

        mockMvc.perform(patch("/api/v1/actividades/" + actividadId + "/iniciar")
                        .header("Authorization", "Bearer " + ongToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/actividades/" + actividadId + "/asistencias")
                        .header("Authorization", "Bearer " + ongToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"attendances": [{"postulacionId": %d, "volunteerId": %d, "isPresent": true, "certifiedHours": 0, "supervisorNotes": "Completed"}]}
                                """.formatted(postulacionId, volunteerId)))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/actividades/" + actividadId + "/finalizar")
                        .header("Authorization", "Bearer " + ongToken))
                .andExpect(status().isOk());

        // Update NGO profile and verify enriched names on certificates & applications
        mockMvc.perform(put("/api/v1/organizations/me")
                        .header("Authorization", "Bearer " + ongToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"organizationName": "Fundacion Impacto Peru", "ruc": "20123456789", "district": "Barranco"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.organizationName").value("Fundacion Impacto Peru"));

        // Issue certificate & verify enriched details + calculated schedule hours (10:00..13:00 = 3h)
        var certMap = JsonParserFactory.getJsonParser().parseMap(
                mockMvc.perform(post("/api/v1/volunteers/" + volunteerId + "/certificados")
                                .header("Authorization", "Bearer " + ongToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"convocatoriaId\": " + convocatoriaId + "}"))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.integrityVerified").value(true))
                        .andExpect(jsonPath("$.verificationMethod").value("SHA-256 + Server HMAC-SHA256"))
                        .andExpect(jsonPath("$.accreditedHours").value(3))
                        .andExpect(jsonPath("$.convocatoriaTitle").value("Digital Literacy " + suffix))
                        .andExpect(jsonPath("$.organizationName").value("Fundacion Impacto Peru"))
                        .andReturn().getResponse().getContentAsString());
        String hash = (String) certMap.get("verificationHash");

        mockMvc.perform(get("/api/v1/convocatorias/" + convocatoriaId + "/postulantes")
                        .header("Authorization", "Bearer " + ongToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].volunteerUsername").value(studentEmail))
                .andExpect(jsonPath("$[0].convocatoriaTitle").value("Digital Literacy " + suffix));

        mockMvc.perform(get("/api/v1/certificados/verificar/" + hash))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationHash").value(hash))
                .andExpect(jsonPath("$.integrityVerified").value(true))
                .andExpect(jsonPath("$.convocatoriaTitle").value("Digital Literacy " + suffix))
                .andExpect(jsonPath("$.organizationId").value(ongUserId));

        // Student evaluates ONG and ONG evaluates student -> notifications + participant summary
        mockMvc.perform(post("/api/v1/evaluaciones/ong/" + ongUserId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\": 5, \"feedback\": \"Excelente organizacion\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.evaluadorName").value("Camila Rojas"))
                .andExpect(jsonPath("$.evaluadorUsername").value(studentEmail));

        mockMvc.perform(post("/api/v1/evaluaciones/voluntarios/" + volunteerId)
                        .header("Authorization", "Bearer " + ongToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\": 5, \"feedback\": \"Voluntaria muy comprometida\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/evaluaciones/convocatoria/" + convocatoriaId + "/participantes")
                        .header("Authorization", "Bearer " + ongToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].volunteerUsername").value(studentEmail))
                .andExpect(jsonPath("$[0].averageScore").value(5.0))
                .andExpect(jsonPath("$[0].totalReviews").value(1));

        // Both ONG and student received event notifications
        mockMvc.perform(get("/api/v1/usuarios/" + ongUserId + "/notificaciones")
                        .header("Authorization", "Bearer " + ongToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(3)));

        mockMvc.perform(get("/api/v1/usuarios/" + studentUserId + "/notificaciones")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(5)));
    }
}
