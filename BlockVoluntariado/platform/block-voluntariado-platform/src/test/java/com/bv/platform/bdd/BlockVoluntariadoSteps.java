package com.bv.platform.bdd;

import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

public class BlockVoluntariadoSteps {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;
    private String ongToken;
    private String studentToken;
    private long volunteerId;
    private long convocatoriaId;
    private long postulacionId;
    private String createdTitle;
    private String verificationHash;
    private MvcResult lastCatalogResult;

    @Before
    public void initMockMvc() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Given("an NGO account is registered and authenticated")
    public void registerAndAuthOng() throws Exception {
        String email = "bdd.ong." + UUID.randomUUID().toString().substring(0, 8) + "@ngo.org";
        mockMvc.perform(post("/api/v1/auth/register/ong")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Password123!\"}"))
                .andExpect(status().isCreated());

        var login = JsonParserFactory.getJsonParser().parseMap(
                mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"username\":\"" + email + "\",\"password\":\"Password123!\"}"))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString());
        this.ongToken = (String) login.get("token");
    }

    @When("the NGO creates and publishes a volunteering opportunity for cause {string} in district {string}")
    public void createAndPublishConvocatoria(String cause, String district) throws Exception {
        this.createdTitle = "BDD Opportunity " + UUID.randomUUID().toString().substring(0, 6);
        LocalDate date = LocalDate.now().plusDays(8);
        var created = JsonParserFactory.getJsonParser().parseMap(
                mockMvc.perform(post("/api/v1/convocatorias")
                                .header("Authorization", "Bearer " + ongToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "title": "%s",
                                          "description": "BDD scenario opportunity",
                                          "causeType": "%s",
                                          "totalVacancies": 10,
                                          "horario": {"startDate":"%s","endDate":"%s","startTime":"08:00","endTime":"12:00"},
                                          "ubicacion": {"district":"%s","addressLine":"Av. Principal 123","latitude":-12.1642,"longitude":-77.0246}
                                        }
                                        """.formatted(createdTitle, cause, date, date, district)))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString());
        this.convocatoriaId = ((Number) created.get("id")).longValue();

        mockMvc.perform(patch("/api/v1/convocatorias/" + convocatoriaId + "/publicar")
                        .header("Authorization", "Bearer " + ongToken))
                .andExpect(status().isOk());
    }

    @When("a student account registers, signs in, and queries opportunities for cause {string}")
    public void studentRegistersAndQueries(String cause) throws Exception {
        registerAndAuthStudent();
        this.lastCatalogResult = mockMvc.perform(get("/api/v1/convocatorias")
                        .param("causa", cause))
                .andExpect(status().isOk())
                .andReturn();
    }

    @Then("the published opportunity is returned in the catalog with available spots")
    public void assertCatalogContainsOpportunity() throws Exception {
        List<Object> items = JsonParserFactory.getJsonParser()
                .parseList(lastCatalogResult.getResponse().getContentAsString());
        boolean found = items.stream()
                .filter(Map.class::isInstance)
                .map(Map.class::cast)
                .anyMatch(item -> createdTitle.equals(item.get("title"))
                        && ((Number) item.get("remainingVacancies")).intValue() > 0);
        assertTrue(found, "Expected published opportunity in filtered catalog");
    }

    @Given("a published volunteering opportunity with {int} vacancies")
    public void givenPublishedOpportunity(int vacancies) throws Exception {
        registerAndAuthOng();
        this.createdTitle = "BDD Field Activity " + UUID.randomUUID().toString().substring(0, 6);
        LocalDate date = LocalDate.now().plusDays(9);
        var created = JsonParserFactory.getJsonParser().parseMap(
                mockMvc.perform(post("/api/v1/convocatorias")
                                .header("Authorization", "Bearer " + ongToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "title": "%s",
                                          "description": "Field volunteering",
                                          "causeType": "Community",
                                          "totalVacancies": %d,
                                          "horario": {"startDate":"%s","endDate":"%s","startTime":"09:00","endTime":"14:00"},
                                          "ubicacion": {"district":"Miraflores","addressLine":"Parque Central","latitude":-12.1157,"longitude":-77.0469}
                                        }
                                        """.formatted(createdTitle, vacancies, date, date)))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString());
        this.convocatoriaId = ((Number) created.get("id")).longValue();
        mockMvc.perform(patch("/api/v1/convocatorias/" + convocatoriaId + "/publicar")
                        .header("Authorization", "Bearer " + ongToken))
                .andExpect(status().isOk());
    }

    @Given("an authenticated student with an initialized volunteer profile")
    public void registerAndAuthStudent() throws Exception {
        String email = "bdd.student." + UUID.randomUUID().toString().substring(0, 8) + "@upc.edu.pe";
        mockMvc.perform(post("/api/v1/auth/register/student")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Password123!\"}"))
                .andExpect(status().isCreated());

        var login = JsonParserFactory.getJsonParser().parseMap(
                mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"username\":\"" + email + "\",\"password\":\"Password123!\"}"))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString());
        this.studentToken = (String) login.get("token");
        this.volunteerId = ((Number) login.get("volunteerId")).longValue();
    }

    @When("the student applies to the volunteering opportunity")
    public void studentApplies() throws Exception {
        var res = JsonParserFactory.getJsonParser().parseMap(
                mockMvc.perform(post("/api/v1/convocatorias/" + convocatoriaId + "/postulaciones")
                                .header("Authorization", "Bearer " + studentToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"volunteerId\":" + volunteerId + "}"))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString());
        this.postulacionId = ((Number) res.get("id")).longValue();
    }

    @When("the NGO accepts the application and records {int} hours of attendance")
    public void ngoAcceptsAndRecordsAttendance(int hours) throws Exception {
        mockMvc.perform(patch("/api/v1/postulaciones/" + postulacionId + "/aceptar")
                        .header("Authorization", "Bearer " + ongToken))
                .andExpect(status().isOk());

        var act = JsonParserFactory.getJsonParser().parseMap(
                mockMvc.perform(post("/api/v1/actividades")
                                .header("Authorization", "Bearer " + ongToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"convocatoriaId": %d, "titulo": "BDD Session", "fechaActividad": "%s"}
                                        """.formatted(convocatoriaId, LocalDate.now())))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString());
        long actividadId = ((Number) act.get("id")).longValue();

        mockMvc.perform(patch("/api/v1/actividades/" + actividadId + "/iniciar")
                        .header("Authorization", "Bearer " + ongToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/actividades/" + actividadId + "/asistencias")
                        .header("Authorization", "Bearer " + ongToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"attendances": [{"postulacionId": %d, "volunteerId": %d, "isPresent": true, "certifiedHours": %d, "supervisorNotes": "Verified"}]}
                                """.formatted(postulacionId, volunteerId, hours)))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/actividades/" + actividadId + "/finalizar")
                        .header("Authorization", "Bearer " + ongToken))
                .andExpect(status().isOk());
    }

    @When("the NGO issues a digital certificate for the volunteer")
    public void issueCertificate() throws Exception {
        var cert = JsonParserFactory.getJsonParser().parseMap(
                mockMvc.perform(post("/api/v1/volunteers/" + volunteerId + "/certificados")
                                .header("Authorization", "Bearer " + ongToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"convocatoriaId\": " + convocatoriaId + "}"))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse().getContentAsString());
        this.verificationHash = (String) cert.get("verificationHash");
        assertNotNull(this.verificationHash);
    }

    @Then("public verification of the certificate succeeds with SHA-256 and HMAC-SHA256 integrity confirmed")
    public void verifyPublicCertificate() throws Exception {
        mockMvc.perform(get("/api/v1/certificados/verificar/" + verificationHash))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.integrityVerified").value(true))
                .andExpect(jsonPath("$.verificationMethod").value("SHA-256 + Server HMAC-SHA256"));
    }
}
