package com.datamesh.catalog.controller;

import com.datamesh.catalog.domain.OwnerType;
import com.datamesh.catalog.dto.DatasetCreateRequest;
import com.datamesh.catalog.dto.DatasetResponse;
import com.datamesh.catalog.dto.LifecycleUpdateRequest;
import com.datamesh.catalog.dto.OwnerRequest;
import com.datamesh.common.web.ErrorResponse;
import com.datamesh.common.web.PageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DatasetCatalogIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("datamesh")
            .withUsername("datamesh")
            .withPassword("datamesh");

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    private String baseUrl() {
        return "http://localhost:" + port + "/api/v1/datasets";
    }

    private DatasetCreateRequest sampleRequest(String name) {
        return new DatasetCreateRequest(
                name,
                "commerce",
                "Order transactions",
                "s3://datamesh/commerce/" + name,
                List.of(new OwnerRequest("Ada Lovelace", "ada@datamesh.io", OwnerType.TEAM, true)),
                List.of("pii")
        );
    }

    @Test
    void fullDatasetLifecycle_registerSearchPublish() {
        ResponseEntity<DatasetResponse> createResponse = restTemplate.postForEntity(
                baseUrl(), sampleRequest("orders"), DatasetResponse.class);
        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        DatasetResponse created = createResponse.getBody();
        assertThat(created).isNotNull();
        assertThat(created.owners()).hasSize(1);

        ResponseEntity<DatasetResponse> getResponse = restTemplate.getForEntity(
                baseUrl() + "/" + created.id(), DatasetResponse.class);
        assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getResponse.getBody().name()).isEqualTo("orders");

        // Publishing before ACTIVE should fail with 422
        ResponseEntity<ErrorResponse> prematurePublish = restTemplate.postForEntity(
                baseUrl() + "/" + created.id() + "/publish", null, ErrorResponse.class);
        assertThat(prematurePublish.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);

        // Move to ACTIVE then publish succeeds
        restTemplate.exchange(baseUrl() + "/" + created.id() + "/lifecycle", HttpMethod.PATCH,
                new HttpEntity<>(new LifecycleUpdateRequest(com.datamesh.catalog.domain.LifecycleStage.ACTIVE)),
                DatasetResponse.class);

        ResponseEntity<DatasetResponse> publishResponse = restTemplate.postForEntity(
                baseUrl() + "/" + created.id() + "/publish", null, DatasetResponse.class);
        assertThat(publishResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(publishResponse.getBody().publishingStatus().name()).isEqualTo("PUBLISHED");

        // Duplicate registration is rejected
        ResponseEntity<ErrorResponse> duplicate = restTemplate.postForEntity(
                baseUrl(), sampleRequest("orders"), ErrorResponse.class);
        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Search with filtering, pagination
        ResponseEntity<PageResponse<DatasetResponse>> searchResponse = restTemplate.exchange(
                baseUrl() + "?namespace=commerce&tag=pii&page=0&size=10",
                HttpMethod.GET, null, new ParameterizedTypeReference<>() {
                });
        assertThat(searchResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(searchResponse.getBody().content()).extracting(DatasetResponse::name).contains("orders");

        // Delete removes the dataset
        restTemplate.delete(baseUrl() + "/" + created.id());
        ResponseEntity<ErrorResponse> afterDelete = restTemplate.getForEntity(
                baseUrl() + "/" + created.id(), ErrorResponse.class);
        assertThat(afterDelete.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
