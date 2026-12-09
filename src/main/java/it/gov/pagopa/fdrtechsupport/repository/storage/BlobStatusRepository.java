package it.gov.pagopa.fdrtechsupport.repository.storage;

import com.azure.core.http.rest.PagedIterable;
import com.azure.core.http.rest.PagedResponse;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobStorageException;
import com.azure.storage.blob.models.TaggedBlobItem;
import it.gov.pagopa.fdrtechsupport.controller.model.blob.response.BlobStatusItem;
import it.gov.pagopa.fdrtechsupport.controller.model.blob.response.BlobStatusResponse;
import it.gov.pagopa.fdrtechsupport.util.error.enums.AppErrorCodeMessageEnum;
import it.gov.pagopa.fdrtechsupport.util.error.exception.AppException;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
@Slf4j
public class BlobStatusRepository {

  private static final String PROCESSING_STATUS = "processingStatus";
  private static final String PROCESSING_ATTEMPT = "processingAttempt";
  private static final String PROCESSING_UPDATED_AT = "processingUpdatedAt";

  @ConfigProperty(name = "blob-storage.fdr.connection-string")
  String blobConnectionString;

  @ConfigProperty(name = "blob-storage.fdr1.container-name")
  String fdr1ContainerName;

  @ConfigProperty(name = "blob-storage.fdr3.container-name")
  String fdr3ContainerName;

  private BlobServiceClient blobServiceClient;

  private synchronized BlobServiceClient getBlobServiceClient() {

    if (this.blobServiceClient == null) {
      this.blobServiceClient =
          new BlobServiceClientBuilder()
              .connectionString(blobConnectionString)
              .buildClient();
    }

    return this.blobServiceClient;
  }

  public BlobStatusResponse findByTags(
      String container,
      String status,
      String dateFrom,
      String dateTo,
      int pageSize,
      String continuationToken) {

    String containerName = resolveContainerName(container);

    String query = buildQuery(containerName, status, dateFrom, dateTo);

    try {
      log.debug("Executing BLOB index tags query");

      PagedIterable<TaggedBlobItem> blobs =
          getBlobServiceClient().findBlobsByTags(query);

      Iterator<PagedResponse<TaggedBlobItem>> pages =
          blobs.iterableByPage(continuationToken, pageSize).iterator();

      if (!pages.hasNext()) {
        return BlobStatusResponse.builder()
            .items(List.of())
            .count(0)
            .continuationToken(null)
            .build();
      }

      try (PagedResponse<TaggedBlobItem> page = pages.next()) {

        List<BlobStatusItem> items =
            page.getValue().stream()
                .map(this::toBlobStatusItem)
                .toList();

        log.debug(
            "Found [{}] blobs matching the processing tags",
            items.size());

        return BlobStatusResponse.builder()
            .items(items)
            .count(items.size())
            .continuationToken(page.getContinuationToken())
            .build();
      }

    } catch (BlobStorageException e) {
      log.error("Error executing BLOB index tags query", e);

      throw new AppException(AppErrorCodeMessageEnum.ERROR);

    } catch (IOException e) {
      log.error("Error closing BLOB index tags page", e);

      throw new AppException(AppErrorCodeMessageEnum.ERROR);
    }
  }

  private String buildQuery(
      String container,
      String status,
      String dateFrom,
      String dateTo) {

    List<String> conditions = new ArrayList<>();

    conditions.add(
        String.format("@container = '%s'", container));

    if (status != null) {
      conditions.add(
          String.format("\"%s\" = '%s'", PROCESSING_STATUS, status));
    } else {
      // If no status is specified, retrieve blobs in any processing state.
      // Exclude successfully processed blobs, which no longer have processing tags.
      conditions.add(
          String.format("\"%s\" >= '0'", PROCESSING_STATUS));
    }

    if (dateFrom != null) {
      conditions.add(
          String.format(
              "\"%s\" >= '%s'", PROCESSING_UPDATED_AT, dateFrom));
    }

    if (dateTo != null) {
      conditions.add(
          String.format(
              "\"%s\" <= '%s'", PROCESSING_UPDATED_AT, dateTo));
    }

    return String.join(" AND ", conditions);
  }

  private String resolveContainerName(String container) {

    if ("fdr1-flows".equals(container)) {
      return fdr1ContainerName;
    }

    if ("fdr3-flows".equals(container)) {
      return fdr3ContainerName;
    }

    throw new AppException(
        AppErrorCodeMessageEnum.INVALID_BLOB_CONTAINER);
  }

  private BlobStatusItem toBlobStatusItem(TaggedBlobItem blob) {

    Map<String, String> tags = getBlobServiceClient()
        .getBlobContainerClient(blob.getContainerName())
        .getBlobClient(blob.getName())
        .getTags();

    return BlobStatusItem.builder()
        .container(blob.getContainerName())
        .blobName(blob.getName())
        .processingStatus(tags.get(PROCESSING_STATUS))
        .processingAttempt(parseAttempt(tags.get(PROCESSING_ATTEMPT)))
        .processingUpdatedAt(tags.get(PROCESSING_UPDATED_AT))
        .build();
  }

  private Integer parseAttempt(String attempt) {

    if (attempt == null) {
      return null;
    }

    try {
      return Integer.valueOf(attempt);

    } catch (NumberFormatException e) {
      log.warn("Invalid BLOB processing attempt [{}]", attempt);
      return null;
    }
  }
}