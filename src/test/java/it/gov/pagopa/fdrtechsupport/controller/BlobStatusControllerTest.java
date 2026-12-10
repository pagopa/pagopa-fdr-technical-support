package it.gov.pagopa.fdrtechsupport.controller;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

import com.azure.core.util.BinaryData;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.common.mapper.TypeRef;
import it.gov.pagopa.fdrtechsupport.controller.model.blob.response.BlobStatusItem;
import it.gov.pagopa.fdrtechsupport.controller.model.blob.response.BlobStatusResponse;
import it.gov.pagopa.fdrtechsupport.util.ContainersTestResource;
import jakarta.ws.rs.core.MediaType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.restassured.config.ObjectMapperConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.specification.RequestSpecification;

@QuarkusTest
@QuarkusTestResource(ContainersTestResource.class)
class BlobStatusControllerTest {

  private static final String URL = "/fdr/blobs/status";

  private static final String FDR1_CONTAINER = "fdr1-flows";
  private static final String FDR3_CONTAINER = "fdr3-flows";

  private static final String DATE_FROM = "2026-11-10T00:00:00Z";
  private static final String DATE_TO = "2026-11-10T23:59:59Z";
  private static final String UPDATED_AT = "2026-11-10T14:00:00Z";

  @ConfigProperty(name = "blob-storage.fdr.connection-string")
  String blobConnString;

  @ConfigProperty(name = "blob-storage.fdr1.container-name")
  String fdr1ContainerName;

  @ConfigProperty(name = "blob-storage.fdr3.container-name")
  String fdr3ContainerName;

  private BlobContainerClient fdr1Container;
  private BlobContainerClient fdr3Container;

  private final List<Runnable> cleanupActions = new ArrayList<>();

  @BeforeEach
  void setup() {

    BlobServiceClient blobServiceClient =
        new BlobServiceClientBuilder()
            .connectionString(blobConnString)
            .buildClient();

    blobServiceClient.createBlobContainerIfNotExists(fdr1ContainerName);
    blobServiceClient.createBlobContainerIfNotExists(fdr3ContainerName);

    fdr1Container =
        blobServiceClient.getBlobContainerClient(fdr1ContainerName);

    fdr3Container =
        blobServiceClient.getBlobContainerClient(fdr3ContainerName);
  }

  @AfterEach
  void cleanup() {
    cleanupActions.forEach(Runnable::run);
    cleanupActions.clear();
  }

  @Test
  @DisplayName("Get FDR1 blob status - OK")
  void getBlobStatus_fdr1_ok() {

    String blobName = uploadBlob(
        fdr1Container,
        ".xml.zip",
        Map.of(
            "processingStatus", "PENDING",
            "processingAttempt", "0",
            "processingUpdatedAt", UPDATED_AT));

    BlobStatusResponse res =
        givenRequest()
            .param("container", FDR1_CONTAINER)
            .param("status", "PENDING")
            .param("dateFrom", DATE_FROM)
            .param("dateTo", DATE_TO)
            .when()
            .get(URL)
            .then()
            .statusCode(200)
            .contentType(MediaType.APPLICATION_JSON)
            .extract()
            .as(new TypeRef<BlobStatusResponse>() {});

    BlobStatusItem item = findItem(res, blobName);

    assertEquals(fdr1ContainerName, item.getContainer());
    assertEquals(blobName, item.getBlobName());
    assertEquals("PENDING", item.getProcessingStatus());
    assertEquals(0, item.getProcessingAttempt());
    assertEquals(UPDATED_AT, item.getProcessingUpdatedAt());
  }

  @Test
  @DisplayName("Get FDR3 blob status - OK")
  void getBlobStatus_fdr3_ok() {

    String blobName = uploadBlob(
        fdr3Container,
        ".json.zip",
        Map.of(
            "processingStatus", "ERROR",
            "processingAttempt", "2",
            "processingUpdatedAt", UPDATED_AT));

    BlobStatusResponse res =
        givenRequest()
            .param("container", FDR3_CONTAINER)
            .param("status", "ERROR")
            .param("dateFrom", DATE_FROM)
            .param("dateTo", DATE_TO)
            .param("pageSize", 100)
            .when()
            .get(URL)
            .then()
            .statusCode(200)
            .extract()
            .as(new TypeRef<BlobStatusResponse>() {});

    BlobStatusItem item = findItem(res, blobName);

    assertEquals(fdr3ContainerName, item.getContainer());
    assertEquals(blobName, item.getBlobName());
    assertEquals("ERROR", item.getProcessingStatus());
    assertEquals(2, item.getProcessingAttempt());
    assertEquals(UPDATED_AT, item.getProcessingUpdatedAt());
  }

  @Test
  @DisplayName("Get blob status by container only - OK")
  void getBlobStatus_containerOnly_ok() {

    String blobName = uploadBlob(
        fdr3Container,
        ".json.zip",
        Map.of(
            "processingStatus", "PROCESSING",
            "processingAttempt", "1",
            "processingUpdatedAt", UPDATED_AT));

    BlobStatusResponse res =
        givenRequest()
            .param("container", FDR3_CONTAINER)
            .when()
            .get(URL)
            .then()
            .statusCode(200)
            .extract()
            .as(new TypeRef<BlobStatusResponse>() {});

    BlobStatusItem item = findItem(res, blobName);

    assertEquals("PROCESSING", item.getProcessingStatus());
    assertEquals(1, item.getProcessingAttempt());
    assertEquals(UPDATED_AT, item.getProcessingUpdatedAt());
  }

  @Test
  @DisplayName("Get blob status with empty results - OK")
  void getBlobStatus_emptyResponse_ok() {

    BlobStatusResponse res =
        givenRequest()
            .param("container", FDR3_CONTAINER)
            .param("status", "ERROR")
            .param("dateFrom", "2000-01-01T00:00:00Z")
            .param("dateTo", "2000-01-01T23:59:59Z")
            .when()
            .get(URL)
            .then()
            .statusCode(200)
            .extract()
            .as(new TypeRef<BlobStatusResponse>() {});

    assertNotNull(res);
    assertNotNull(res.getItems());
    assertTrue(res.getItems().isEmpty());
    assertEquals(0, res.getCount());
    assertNull(res.getContinuationToken());
  }

  @Test
  @DisplayName("Get blob status with pagination - OK")
  void getBlobStatus_pagination_ok() {

    Map<String, String> tags = Map.of(
        "processingStatus", "ERROR",
        "processingAttempt", "2",
        "processingUpdatedAt", UPDATED_AT);

    String firstBlob =
        uploadBlob(fdr3Container, ".json.zip", tags);

    String secondBlob =
        uploadBlob(fdr3Container, ".json.zip", tags);

    BlobStatusResponse firstPage =
        givenRequest()
            .param("container", FDR3_CONTAINER)
            .param("status", "ERROR")
            .param("dateFrom", DATE_FROM)
            .param("dateTo", DATE_TO)
            .param("pageSize", 1)
            .when()
            .get(URL)
            .then()
            .statusCode(200)
            .extract()
            .as(new TypeRef<BlobStatusResponse>() {});

    assertNotNull(firstPage);
    assertEquals(1, firstPage.getCount());
    assertEquals(1, firstPage.getItems().size());
    assertNotNull(firstPage.getContinuationToken());
    assertFalse(firstPage.getContinuationToken().isBlank());

    BlobStatusResponse secondPage =
        givenRequest()
            .param("container", FDR3_CONTAINER)
            .param("status", "ERROR")
            .param("dateFrom", DATE_FROM)
            .param("dateTo", DATE_TO)
            .param("pageSize", 1)
            .param("continuationToken", firstPage.getContinuationToken())
            .when()
            .get(URL)
            .then()
            .statusCode(200)
            .extract()
            .as(new TypeRef<BlobStatusResponse>() {});

    assertNotNull(secondPage);
    assertEquals(1, secondPage.getCount());
    assertEquals(1, secondPage.getItems().size());

    String firstResult =
        firstPage.getItems().get(0).getBlobName();

    String secondResult =
        secondPage.getItems().get(0).getBlobName();

    assertNotEquals(firstResult, secondResult);

    List<String> expectedBlobs = List.of(firstBlob, secondBlob);

    assertTrue(expectedBlobs.contains(firstResult));
    assertTrue(expectedBlobs.contains(secondResult));

    assertNull(secondPage.getContinuationToken());
  }

  @Test
  @DisplayName("Get blob status with invalid container - KO")
  void getBlobStatus_invalidContainer_ko() {

    givenRequest()
        .param("container", "invalid-container")
        .when()
        .get(URL)
        .then()
        .statusCode(400);
  }

  @Test
  @DisplayName("Get blob status without container - KO")
  void getBlobStatus_missingContainer_ko() {

    givenRequest()
        .when()
        .get(URL)
        .then()
        .statusCode(400);
  }

  @Test
  @DisplayName("Get blob status with invalid processing status - KO")
  void getBlobStatus_invalidStatus_ko() {

    givenRequest()
        .param("container", FDR3_CONTAINER)
        .param("status", "INVALID")
        .when()
        .get(URL)
        .then()
        .statusCode(400);
  }

  @Test
  @DisplayName("Get blob status with malformed date - KO")
  void getBlobStatus_invalidDateFormat_ko() {

    givenRequest()
        .param("container", FDR3_CONTAINER)
        .param("dateFrom", "10-11-2026")
        .when()
        .get(URL)
        .then()
        .statusCode(400);
  }

  @Test
  @DisplayName("Get blob status with reversed date range - KO")
  void getBlobStatus_invalidDateRange_ko() {

    givenRequest()
        .param("container", FDR3_CONTAINER)
        .param("dateFrom", DATE_TO)
        .param("dateTo", DATE_FROM)
        .when()
        .get(URL)
        .then()
        .statusCode(400);
  }

  @Test
  @DisplayName("Get blob status with page size below minimum - KO")
  void getBlobStatus_pageSizeBelowMin_ko() {

    givenRequest()
        .param("container", FDR3_CONTAINER)
        .param("pageSize", 0)
        .when()
        .get(URL)
        .then()
        .statusCode(400);
  }

  @Test
  @DisplayName("Get blob status with page size above maximum - KO")
  void getBlobStatus_pageSizeAboveMax_ko() {

    givenRequest()
        .param("container", FDR3_CONTAINER)
        .param("pageSize", 1001)
        .when()
        .get(URL)
        .then()
        .statusCode(400);
  }

  // ---------------- helpers ----------------

  private String uploadBlob(
      BlobContainerClient container,
      String extension,
      Map<String, String> tags) {

    String blobName = "test-" + UUID.randomUUID() + extension;

    var blobClient = container.getBlobClient(blobName);

    blobClient.upload(BinaryData.fromString("test-content"), true);

    cleanupActions.add(() -> blobClient.deleteIfExists());

    if (!tags.isEmpty()) {
      blobClient.setTags(tags);
    }

    return blobName;
  }

  private BlobStatusItem findItem(
      BlobStatusResponse response,
      String blobName) {

    assertNotNull(response);
    assertNotNull(response.getItems());

    assertEquals(
        response.getItems().size(),
        response.getCount());

    return response.getItems().stream()
        .filter(item -> blobName.equals(item.getBlobName()))
        .findFirst()
        .orElseThrow(() ->
            new AssertionError("Blob not found: " + blobName));
  }

  private RequestSpecification givenRequest() {

    return given()
        .config(
            RestAssuredConfig.config()
                .objectMapperConfig(
                    ObjectMapperConfig.objectMapperConfig()
                        .jackson2ObjectMapperFactory(
                            (type, charset) -> new ObjectMapper())));
  }
}