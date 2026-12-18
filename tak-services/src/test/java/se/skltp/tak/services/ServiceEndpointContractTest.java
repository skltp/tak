/*
 * Copyright © 2014-2026 Inera.
 * Copyright owner URL: https://www.inera.se/
 * SKLTP overview page: https://inera.atlassian.net/wiki/spaces/SKLTP/overview
 * This library is free software under the GNU Lesser General Public License v2.1 or later.
 * Please refer to the full license files at the project root.
 */
package se.skltp.tak.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;
import se.skltp.tak.core.dao.PubVersionDao;
import se.skltp.tak.core.facade.TakPublishVersion;
import se.skltp.tak.core.memdb.PublishedVersionCache;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.text.SimpleDateFormat;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "management.endpoints.web.exposure.include=health,info,prometheus",
                "management.prometheus.metrics.export.enabled=true"
        })
@AutoConfigureRestTestClient
@ActiveProfiles("test")
class ServiceEndpointContractTest {

    private static final String BASE_PATH = "/tak-services";

    @LocalServerPort
    private int port;

    @Autowired
    private RestTestClient restTestClient;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private PubVersionDao pubVersionDao;

    @MockitoBean
    private TakPublishVersion takPublishVersion;

    private PublishedVersionCache cache;

    @BeforeEach
    void setUp() throws Exception {
        cache = new PublishedVersionCache();
        cache.setFormatVersion(1);
        cache.setTime(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ").parse("2026-03-14T09:26:53+0000"));
        cache.setUtforare("baseline-user");
        cache.setKommentar("baseline comment");
        cache.setVersion(42);

        when(pubVersionDao.getLatestPublishedVersionCache()).thenReturn(cache);
        when(pubVersionDao.getPublishedVersionCacheOnId(42)).thenReturn(cache);
        when(takPublishVersion.getCurrentVersion()).thenReturn(42L);
    }

    @Test
    void exportLatestVersionPreservesJsonContract() throws Exception {
        ResponseEntity<String> response = get("/export/pv");

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getHeaders().getContentType()).hasToString("application/json");

        JsonNode json = jsonMapper.readTree(response.getBody());
        assertThat(json.get("formatVersion").asLong()).isEqualTo(1);
        String timestamp = json.get("tidpunkt").asString();
        assertThat(timestamp).matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}[+-]\\d{4}");
        assertThat(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ").parse(timestamp))
                .isEqualTo(cache.getTime());
        assertThat(json.get("utforare").asString()).isEqualTo("baseline-user");
        assertThat(json.get("kommentar").asString()).isEqualTo("baseline comment");
        assertThat(json.get("version").asLong()).isEqualTo(42);

        JsonNode data = json.get("data");
        assertThat(data.propertyNames()).containsExactlyInAnyOrder(
                "anropsadress", "rivtaprofil", "tjanstekontrakt", "logiskadress",
                "tjanstekomponent", "vagval", "filter", "filtercategorization", "anropsbehorighet");
        assertThat(data.values()).allMatch(JsonNode::isArray);
    }

    @Test
    void exportSelectsRequestedVersionAndSupportsPrettyJson() throws Exception {
        ResponseEntity<String> response = get("/export/pv?version=42&pretty=true");

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).contains(System.lineSeparator());
        assertThat(jsonMapper.readTree(response.getBody()).get("version").asLong()).isEqualTo(42);
        verify(pubVersionDao).getPublishedVersionCacheOnId(42);
    }

    @Test
    void exportReturnsJsonErrorForUnknownVersion() throws Exception {
        when(pubVersionDao.getPublishedVersionCacheOnId(404))
                .thenThrow(new IllegalStateException("No published version with id: 404"));

        ResponseEntity<String> response = get("/export/pv?version=404");
        JsonNode json = jsonMapper.readTree(response.getBody());

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(json.get("Status").asString()).isEqualTo("ERROR");
        assertThat(json.get("message").asString()).contains("404");
    }

    @Test
    void resetReturnsJsonAndResetsRequestedVersion() throws Exception {
        ResponseEntity<String> response = get("/reset/pv?version=42");
        JsonNode json = jsonMapper.readTree(response.getBody());

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(json.get("status").asString()).isEqualTo("OK");
        assertThat(json.get("message").asString()).isEqualTo("Successfully updated server with new published version");
        assertThat(json.get("currentVersion").asLong()).isEqualTo(42);
        assertThat(json.get("servicesList")).isNotNull();
        verify(takPublishVersion).resetPVCache(42);
    }

    @Test
    void resetReturnsJsonErrorWhenCacheResetFails() throws Exception {
        doThrow(new IllegalStateException("Unknown version"))
                .when(takPublishVersion).resetPVCache(404);

        ResponseEntity<String> response = get("/reset/pv?version=404");
        JsonNode json = jsonMapper.readTree(response.getBody());

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(json.get("status").asString()).isEqualTo("ERROR");
        assertThat(json.get("message").asString()).isEqualTo("Unknown version");
    }

    @Test
    void publishedSoapServicesExposeTheirWsdl() {
        List<String> wsdlPaths = List.of(
                "/itintegration/monitoring/pingForConfiguration/1/rivtabp21",
                "/SokVagvalsInfo/v2",
                "/GetSupportedServiceContracts",
                "/GetSupportedServiceContracts/v2",
                "/GetLogicalAddresseesByServiceContract/v2");

        for (String path : wsdlPaths) {
            ResponseEntity<String> response = get(path + "?wsdl");

            assertThat(response.getStatusCode().value()).as(path).isEqualTo(200);
            assertThat(response.getBody()).as(path).contains("definitions");
        }
    }

    @Test
    void publishedSoapEndpointAcceptsARequest() {
        String endpoint = "http://localhost:" + port + BASE_PATH + "/SokVagvalsInfo/v2";

        assertDoesNotThrow(() -> new TestConsumer(endpoint).test());
    }

    @Test
    void actuatorEndpointsAreAvailableOverHttp() {
        assertThat(getApplicationPath("/actuator/health").getStatusCode().value()).isEqualTo(200);
        assertThat(getApplicationPath("/actuator/info").getStatusCode().value()).isEqualTo(200);
        assertThat(getApplicationPath("/actuator/prometheus").getStatusCode().value()).isEqualTo(200);
    }

    private ResponseEntity<String> get(String path) {
        return getApplicationPath(BASE_PATH + path);
    }

    private ResponseEntity<String> getApplicationPath(String path) {
        EntityExchangeResult<String> result = restTestClient.get()
                .uri(path)
                .exchange()
                .expectBody(String.class)
                .returnResult();
        return ResponseEntity.status(result.getStatus())
                .headers(result.getResponseHeaders())
                .body(result.getResponseBody());
    }
}
