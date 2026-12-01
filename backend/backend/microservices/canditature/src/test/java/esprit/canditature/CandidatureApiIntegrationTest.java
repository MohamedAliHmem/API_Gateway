package esprit.canditature;

import com.fasterxml.jackson.databind.ObjectMapper;
import esprit.canditature.dto.Address;
import esprit.canditature.dto.Candidat;
import esprit.canditature.dto.CategoryResponse;
import esprit.canditature.dto.JobResponse;
import esprit.canditature.feignclient.CandidatClient;
import esprit.canditature.feignclient.JobClient;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CandidatureApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @MockBean
    private CandidatClient candidatClient;

    @MockBean
    private JobClient jobClient;

    private Candidat sampleCandidat(Long id) {
        return new Candidat(
                id,
                "Badia",
                "Abouhdid",
                "badia@example.com",
                new Address(1L, "Avenue Habib Bourguiba", "12B", "1001", id)
        );
    }

    private JobResponse sampleJob(Long id, boolean available) {
        return new JobResponse(
                id,
                "Java Spring Boot Developer",
                "Build microservices",
                available,
                LocalDate.of(2026, 9, 28),
                new CategoryResponse(1L, "Software Development", "Backend")
        );
    }

    private Request dummyRequest(String url) {
        return Request.create(Request.HttpMethod.GET, url, Map.of(), null, StandardCharsets.UTF_8, new RequestTemplate());
    }

    @Test
    void demoEndpointReturnsCandidat() throws Exception {
        when(candidatClient.findById(1L)).thenReturn(sampleCandidat(1L));

        mvc.perform(get("/mic3/candidature/candidat/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstname").value("Badia"))
                .andExpect(jsonPath("$.address.zipCode").value("1001"));
    }

    @Test
    void fullCrudAndFiltersWork() throws Exception {
        when(candidatClient.findById(1L)).thenReturn(sampleCandidat(1L));
        when(jobClient.findById(10L)).thenReturn(sampleJob(10L, true));

        String createdJson = mvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":1,"jobId":10,"motivation":"Very motivated"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.candidateId").value(1))
                .andExpect(jsonPath("$.jobId").value(10))
                .andExpect(jsonPath("$.applicationDate").value(LocalDate.now().toString()))
                .andReturn().getResponse().getContentAsString();

        long id = mapper.readTree(createdJson).get("id").asLong();

        mvc.perform(get("/mic3/candidature/applications").param("candidateId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mvc.perform(get("/mic3/candidature/applications/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidate.firstname").value("Badia"))
                .andExpect(jsonPath("$.job.name").value("Java Spring Boot Developer"));

        mvc.perform(put("/mic3/candidature/applications/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motivation":"Updated motivation","applicationDate":"2026-10-01"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.motivation").value("Updated motivation"))
                .andExpect(jsonPath("$.applicationDate").value("2026-10-01"));

        mvc.perform(delete("/mic3/candidature/applications/{id}", id))
                .andExpect(status().isNoContent());

        mvc.perform(get("/mic3/candidature/applications/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsDuplicateApplicationWith409() throws Exception {
        when(candidatClient.findById(1L)).thenReturn(sampleCandidat(1L));
        when(jobClient.findById(10L)).thenReturn(sampleJob(10L, true));

        String body = """
                {"candidateId":1,"jobId":10,"motivation":"First try"}
                """;
        mvc.perform(post("/mic3/candidature/applications").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mvc.perform(post("/mic3/candidature/applications").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsUnavailableJobWith409() throws Exception {
        when(candidatClient.findById(1L)).thenReturn(sampleCandidat(1L));
        when(jobClient.findById(10L)).thenReturn(sampleJob(10L, false));

        mvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":1,"jobId":10,"motivation":"Closed job"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsFutureDateWith400() throws Exception {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        mvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":1,"jobId":10,"motivation":"Future","applicationDate":"%s"}
                                """.formatted(tomorrow)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void mapsRemoteNotFoundServiceUnavailableAndDecodeErrors() throws Exception {
        Request req = dummyRequest("http://CANDIDAT/mic1/candidates/999");

        when(candidatClient.findById(999L))
                .thenThrow(new FeignException.NotFound("Not found", req, null, Collections.emptyMap()));
        mvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":999,"jobId":10,"motivation":"Missing candidate"}
                                """))
                .andExpect(status().isNotFound());

        when(candidatClient.findById(2L))
                .thenThrow(new RetryableException(503, "Down", Request.HttpMethod.GET, (Long) null, req));
        mvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":2,"jobId":10,"motivation":"Service down"}
                                """))
                .andExpect(status().isServiceUnavailable());

        when(candidatClient.findById(3L))
                .thenThrow(new DecodeException(502, "Bad JSON", req));
        mvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":3,"jobId":10,"motivation":"Corrupted JSON"}
                                """))
                .andExpect(status().isBadGateway());
    }
}
