package com.djarosz.superreductapp.web;

import com.djarosz.superreductapp.algorithm.DistributedExperimentService;
import com.djarosz.superreductapp.algorithm.GreedySuperReductSolver;
import com.djarosz.superreductapp.csv.DecisionTableCsvExporter;
import com.djarosz.superreductapp.csv.DecisionTableCsvParser;
import com.djarosz.superreductapp.domain.DecisionTableCleaner;
import com.djarosz.superreductapp.partition.HorizontalPartitioner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SuperReductControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        var cleaner = new DecisionTableCleaner();
        var parser = new DecisionTableCsvParser(cleaner);
        var exporter = new DecisionTableCsvExporter();
        var partitioner = new HorizontalPartitioner();
        var solver = new GreedySuperReductSolver();
        var experimentService = new DistributedExperimentService(solver);
        var manager = new DatasetExperimentService(parser, exporter, partitioner, experimentService);
        var controller = new SuperReductController(manager);

        this.mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void shouldExecuteFullResearchWorkflowViaRestApi() throws Exception {
        // Symulacja pliku z wierszem typów "c,c,c,c" oraz jedną niespójnością (wiersze 1 i 2)
        String csvContent = """
                attrA,attrB,attrC,class
                c,c,c,c
                high,yes,type 1,positive
                high,yes,type 1,negative
                low,no,type 2,negative
                low,yes,type 1,positive
                medium,no,type 3,negative
                medium,yes,type 2,positive
                """;

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "sample.csv",
                "text/csv",
                csvContent.getBytes(StandardCharsets.UTF_8)
        );

        // 1. Upload i oczyszczanie
        String uploadJson = mockMvc.perform(multipart("/api/datasets/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.initialRowCount").value(6))
                .andExpect(jsonPath("$.finalRowCount").value(5))
                .andExpect(jsonPath("$.attributeCount").value(3))
                .andExpect(jsonPath("$.wasConsistentInitially").value(false))
                .andExpect(jsonPath("$.inconsistentGroupsResolved").value(1))
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        JsonNode uploadNode = objectMapper.readTree(uploadJson);
        String datasetId = uploadNode.get("datasetId").asString();
        assertNotNull(datasetId);

        // 2. Podział horyzontalny na 2 podtablice po 60% wierszy
        String partitionBody = """
                {
                  "subtableCount": 2,
                  "rowPercentage": 60,
                  "seed": 12345
                }
                """;

        mockMvc.perform(post("/api/datasets/{id}/partition", datasetId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(partitionBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtableCount").value(2))
                .andExpect(jsonPath("$.subtables.length()").value(2));

        // 3. Eksport pierwszej podtablicy do CSV
        String exportedCsv = mockMvc.perform(get("/api/datasets/{id}/subtables/1/export", datasetId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("D_1.csv")))
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        assertTrue(exportedCsv.startsWith("f_1,f_2,f_3,d"));

        // 4. Indukcja lokalnych i wspólnego super-reduktu (alfa = 0)
        mockMvc.perform(post("/api/datasets/{id}/induce", datasetId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sharedReduct.attributes").isArray())
                .andExpect(jsonPath("$.localResults.length()").value(2));
    }

    @Test
    void shouldRejectCsvWithMissingValues() throws Exception {
        String invalidCsv = """
                attrA,attrB,class
                1,?,yes
                2,no,no
                """;

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "broken.csv",
                "text/csv",
                invalidCsv.getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/datasets/upload").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("missing value")));
    }
}