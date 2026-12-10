package it.gov.pagopa.fdrtechsupport.repository.storage;

import static org.junit.jupiter.api.Assertions.*;

import com.azure.core.util.BinaryData;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobHttpHeaders;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import it.gov.pagopa.fdrtechsupport.controller.model.blob.response.BlobStatusItem;
import it.gov.pagopa.fdrtechsupport.controller.model.blob.response.BlobStatusResponse;
import it.gov.pagopa.fdrtechsupport.util.ContainersTestResource;
import it.gov.pagopa.fdrtechsupport.util.error.enums.AppErrorCodeMessageEnum;
import it.gov.pagopa.fdrtechsupport.util.error.exception.AppException;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@QuarkusTest
@QuarkusTestResource(ContainersTestResource.class)
class BlobStatusRepositoryTest {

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

  @Inject
  BlobStatusRepository blobStatusRepository;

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
  @DisplayName("Find FDR1 blobs with PENDING status")
  void findByTags_fdr1Pending_ok() {

    String blobName = uploadBlob(
        fdr1Container,
        ".xml.zip",
        Map.of(
            "processingStatus", "PENDING",
            "processingAttempt", "0",
            "processingUpdatedAt", UPDATED_AT
        )
    );

    BlobStatusResponse response =
        blobStatusRepository.findByTags(
            FDR1_CONTAINER,
            "PENDING",
            DATE_FROM,
            DATE_TO,
            100,
            null
        );

    BlobStatusItem item = findItem(response, blobName);

    assertEquals(fdr1ContainerName, item.getContainer());
    assertEquals(blobName, item.getBlobName());
    assertEquals("PENDING", item.getProcessingStatus());
    assertEquals(0, item.getProcessingAttempt());
    assertEquals(UPDATED_AT, item.getProcessingUpdatedAt());
  }

  @Test
  @DisplayName("Find FDR3 blobs with ERROR status")
  void findByTags_fdr3Error_ok() {

    String blobName = uploadBlob(
        fdr3Container,
        ".json.zip",
        Map.of(
            "processingStatus", "ERROR",
            "processingAttempt", "2",
            "processingUpdatedAt", UPDATED_AT
        )
    );

    BlobStatusResponse response =
        blobStatusRepository.findByTags(
            FDR3_CONTAINER,
            "ERROR",
            DATE_FROM,
            DATE_TO,
            100,
            null
        );

    BlobStatusItem item = findItem(response, blobName);

    assertEquals(fdr3ContainerName, item.getContainer());
    assertEquals("ERROR", item.getProcessingStatus());
    assertEquals(2, item.getProcessingAttempt());
    assertEquals(UPDATED_AT, item.getProcessingUpdatedAt());
  }

  @Test
  @DisplayName("Find FDR3 blobs with PROCESSING status")
  void findByTags_fdr3Processing_ok() {

    String blobName = uploadBlob(
        fdr3Container,
        ".json.zip",
        Map.of(
            "processingStatus", "PROCESSING",
            "processingAttempt", "1",
            "processingUpdatedAt", UPDATED_AT
        )
    );

    BlobStatusResponse response =
        blobStatusRepository.findByTags(
            FDR3_CONTAINER,
            "PROCESSING",
            DATE_FROM,
            DATE_TO,
            100,
            null
        );

    BlobStatusItem item = findItem(response, blobName);

    assertEquals("PROCESSING", item.getProcessingStatus());
    assertEquals(1, item.getProcessingAttempt());
  }

  @Test
  @DisplayName("Find blobs in any processing state when status is not specified")
  void findByTags_nullStatus_ok() {

    String pendingBlob = uploadBlob(
        fdr3Container,
        ".json.zip",
        Map.of(
            "processingStatus", "PENDING",
            "processingAttempt", "0",
            "processingUpdatedAt", UPDATED_AT
        )
    );

    String errorBlob = uploadBlob(
        fdr3Container,
        ".json.zip",
        Map.of(
            "processingStatus", "ERROR",
            "processingAttempt", "2",
            "processingUpdatedAt", UPDATED_AT
        )
    );

    String processingBlob = uploadBlob(
        fdr3Container,
        ".json.zip",
        Map.of(
            "processingStatus", "PROCESSING",
            "processingAttempt", "1",
            "processingUpdatedAt", UPDATED_AT
        )
    );

    BlobStatusResponse response =
        blobStatusRepository.findByTags(
            FDR3_CONTAINER,
            null,
            DATE_FROM,
            DATE_TO,
            100,
            null
        );

    assertEquals("PENDING",
        findItem(response, pendingBlob).getProcessingStatus());

    assertEquals("ERROR",
        findItem(response, errorBlob).getProcessingStatus());

    assertEquals("PROCESSING",
        findItem(response, processingBlob).getProcessingStatus());
  }

  @Test
  @DisplayName("Exclude blobs without processing tags")
  void findByTags_withoutProcessingTags_excluded() {

    String blobName = uploadBlob(
        fdr3Container,
        ".json.zip",
        Map.of()
    );

    BlobStatusResponse response =
        blobStatusRepository.findByTags(
            FDR3_CONTAINER,
            null,
            null,
            null,
            100,
            null
        );

    assertFalse(response.getItems().stream()
        .anyMatch(item -> blobName.equals(item.getBlobName())));
  }

  @Test
  @DisplayName("Filter blobs by processing update date range")
  void findByTags_dateRange_ok() {

    String matchingBlob = uploadBlob(
        fdr3Container,
        ".json.zip",
        Map.of(
            "processingStatus", "ERROR",
            "processingAttempt", "2",
            "processingUpdatedAt", UPDATED_AT
        )
    );

    String excludedBlob = uploadBlob(
        fdr3Container,
        ".json.zip",
        Map.of(
            "processingStatus", "ERROR",
            "processingAttempt", "2",
            "processingUpdatedAt", "2026-11-09T14:00:00Z"
        )
    );

    BlobStatusResponse response =
        blobStatusRepository.findByTags(
            FDR3_CONTAINER,
            "ERROR",
            DATE_FROM,
            DATE_TO,
            100,
            null
        );

    assertNotNull(findItem(response, matchingBlob));

    assertFalse(response.getItems().stream()
        .anyMatch(item -> excludedBlob.equals(item.getBlobName())));
  }

  @Test
  @DisplayName("Return empty response when no blobs match")
  void findByTags_emptyResponse_ok() {

    BlobStatusResponse response =
        blobStatusRepository.findByTags(
            FDR3_CONTAINER,
            "ERROR",
            "2000-01-01T00:00:00Z",
            "2000-01-01T23:59:59Z",
            100,
            null
        );

    assertNotNull(response);
    assertTrue(response.getItems().isEmpty());
    assertEquals(0, response.getCount());
    assertNull(response.getContinuationToken());
  }

  @Test
  @DisplayName("Exclude blobs without processing attempt tag")
  void findByTags_missingAttempt_excluded() {

    String blobName = uploadBlob(
        fdr3Container,
        ".json.zip",
        Map.of(
            "processingStatus", "ERROR",
            "processingUpdatedAt", UPDATED_AT
        )
    );

    BlobStatusResponse response =
        blobStatusRepository.findByTags(
            FDR3_CONTAINER,
            "ERROR",
            DATE_FROM,
            DATE_TO,
            100,
            null
        );

    assertFalse(response.getItems().stream()
        .anyMatch(item -> blobName.equals(item.getBlobName())));
  }

  @Test
  @DisplayName("Exclude blobs without processing updated at tag")
  void findByTags_missingUpdatedAt_excluded() {

    String blobName = uploadBlob(
        fdr3Container,
        ".json.zip",
        Map.of(
            "processingStatus", "ERROR",
            "processingAttempt", "2"
        )
    );

    BlobStatusResponse response =
        blobStatusRepository.findByTags(
            FDR3_CONTAINER,
            "ERROR",
            null,
            null,
            100,
            null
        );

    assertFalse(response.getItems().stream()
        .anyMatch(item -> blobName.equals(item.getBlobName())));
  }


  @Test
  @DisplayName("Return null when processing attempt is not numeric")
  void findByTags_invalidAttempt_ok() {

    String blobName = uploadBlob(
        fdr3Container,
        ".json.zip",
        Map.of(
            "processingStatus", "ERROR",
            "processingAttempt", "invalid",
            "processingUpdatedAt", UPDATED_AT
        )
    );

    BlobStatusResponse response =
        blobStatusRepository.findByTags(
            FDR3_CONTAINER,
            "ERROR",
            DATE_FROM,
            DATE_TO,
            100,
            null
        );

    assertNull(findItem(response, blobName).getProcessingAttempt());
  }

  @Test
  @DisplayName("Reject invalid blob container")
  void findByTags_invalidContainer_ko() {

    AppException ex = assertThrows(
        AppException.class,
        () -> blobStatusRepository.findByTags(
            "invalid-container",
            "ERROR",
            null,
            null,
            100,
            null
        )
    );

    assertEquals(
        AppErrorCodeMessageEnum.INVALID_BLOB_CONTAINER,
        ex.getCodeMessage()
    );
  }

  @Test
  @DisplayName("Reject null blob container")
  void findByTags_nullContainer_ko() {

    AppException ex = assertThrows(
        AppException.class,
        () -> blobStatusRepository.findByTags(
            null,
            "ERROR",
            null,
            null,
            100,
            null
        )
    );

    assertEquals(
        AppErrorCodeMessageEnum.INVALID_BLOB_CONTAINER,
        ex.getCodeMessage()
    );
  }

  @Test
  @DisplayName("Find blobs by tags with pagination - OK")
  void findByTags_pagination_ok() {

    String dateFrom = "2026-11-15T00:00:00Z";
    String dateTo = "2026-11-15T23:59:59Z";
    String updatedAt = "2026-11-15T14:00:00Z";

    Map<String, String> tags = Map.of(
        "processingStatus", "ERROR",
        "processingAttempt", "2",
        "processingUpdatedAt", updatedAt);

    isolateContainer(fdr3Container);
    isolateContainer(fdr1Container);

    String firstBlob =
        uploadBlobWithName(fdr3Container, "test-pagination-a.json.zip", tags);

    String secondBlob =
        uploadBlobWithName(fdr3Container, "test-pagination-b.json.zip", tags);

    BlobStatusResponse allResults =
        blobStatusRepository.findByTags(
            FDR3_CONTAINER,
            "ERROR",
            dateFrom,
            dateTo,
            100,
            null);

    assertEquals(2, allResults.getCount());
    findItem(allResults, firstBlob);
    findItem(allResults, secondBlob);

    BlobStatusResponse firstPage =
        blobStatusRepository.findByTags(
            FDR3_CONTAINER,
            "ERROR",
            dateFrom,
            dateTo,
            1,
            null);

    assertNotNull(firstPage);
    assertEquals(1, firstPage.getCount());
    assertEquals(1, firstPage.getItems().size());
    assertNotNull(firstPage.getContinuationToken());
    assertFalse(firstPage.getContinuationToken().isBlank());

    BlobStatusResponse secondPage =
        blobStatusRepository.findByTags(
            FDR3_CONTAINER,
            "ERROR",
            dateFrom,
            dateTo,
            1,
            firstPage.getContinuationToken());

    assertNotNull(secondPage);
    assertEquals(1, secondPage.getCount());
    assertEquals(1, secondPage.getItems().size());

    String firstResult =
        firstPage.getItems().get(0).getBlobName();

    String secondResult =
        secondPage.getItems().get(0).getBlobName();

    assertNotEquals(firstResult, secondResult);

    List<String> expectedBlobs =
        List.of(firstBlob, secondBlob);

    assertTrue(expectedBlobs.contains(firstResult));
    assertTrue(expectedBlobs.contains(secondResult));

    assertNull(secondPage.getContinuationToken());
  }

  @Test
  @DisplayName("Find blobs by tags without date filters - OK")
  void findByTags_withoutDateFilters_ok() {

    String blobName = uploadBlob(
        fdr3Container,
        ".json.zip",
        Map.of(
            "processingStatus", "ERROR",
            "processingAttempt", "2",
            "processingUpdatedAt", UPDATED_AT));

    BlobStatusResponse response = blobStatusRepository.findByTags(
        FDR3_CONTAINER,
        "ERROR",
        null,
        null,
        100,
        null);

    BlobStatusItem item = findItem(response, blobName);

    assertEquals(fdr3ContainerName, item.getContainer());
    assertEquals(blobName, item.getBlobName());
    assertEquals("ERROR", item.getProcessingStatus());
    assertEquals(2, item.getProcessingAttempt());
    assertEquals(UPDATED_AT, item.getProcessingUpdatedAt());
  }

  @Test
  @DisplayName("Find blobs by container only - OK")
  void findByTags_containerOnly_ok() {

    String blobName = uploadBlob(
        fdr1Container,
        ".xml.zip",
        Map.of(
            "processingStatus", "PENDING",
            "processingAttempt", "0",
            "processingUpdatedAt", UPDATED_AT));

    BlobStatusResponse response = blobStatusRepository.findByTags(
        FDR1_CONTAINER,
        null,
        null,
        null,
        100,
        null);

    BlobStatusItem item = findItem(response, blobName);

    assertEquals(fdr1ContainerName, item.getContainer());
    assertEquals(blobName, item.getBlobName());
    assertEquals("PENDING", item.getProcessingStatus());
    assertEquals(0, item.getProcessingAttempt());
    assertEquals(UPDATED_AT, item.getProcessingUpdatedAt());
  }

  // ---------------- helpers ----------------

  private String uploadBlob(
      BlobContainerClient container,
      String extension,
      Map<String, String> tags) {

    return uploadBlobWithName(
        container, "test-" + UUID.randomUUID() + extension, tags);
  }

  private String uploadBlobWithName(
      BlobContainerClient container,
      String blobName,
      Map<String, String> tags) {

    var blobClient = container.getBlobClient(blobName);

    blobClient.upload(BinaryData.fromString("test-content"), true);

    cleanupActions.add(blobClient::deleteIfExists);

    if (!tags.isEmpty()) {
      blobClient.setTags(tags);
    }

    return blobName;
  }

  private void isolateContainer(BlobContainerClient container) {

    container.listBlobs().stream().toList().forEach(item -> {
      var client = container.getBlobClient(item.getName());
      var props = client.getProperties();

      byte[] content = client.downloadContent().toBytes();
      Map<String, String> tags = client.getTags();
      Map<String, String> metadata = props.getMetadata();
      String contentType = props.getContentType();

      client.delete();

      cleanupActions.add(() -> {
        var restored = container.getBlobClient(item.getName());
        restored.upload(BinaryData.fromBytes(content), true);
        restored.setHttpHeaders(
            new BlobHttpHeaders().setContentType(contentType));
        if (metadata != null && !metadata.isEmpty()) {
          restored.setMetadata(metadata);
        }
        if (!tags.isEmpty()) {
          restored.setTags(tags);
        }
      });
    });
  }

  private BlobStatusItem findItem(
      BlobStatusResponse response,
      String blobName) {

    assertNotNull(response);
    assertNotNull(response.getItems());

    assertEquals(
        response.getItems().size(),
        response.getCount()
    );

    return response.getItems().stream()
        .filter(item -> blobName.equals(item.getBlobName()))
        .findFirst()
        .orElseThrow(() ->
            new AssertionError("Blob not found: " + blobName));
  }
}