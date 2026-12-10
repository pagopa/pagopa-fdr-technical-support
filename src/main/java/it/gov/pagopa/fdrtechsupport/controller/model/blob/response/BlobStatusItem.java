package it.gov.pagopa.fdrtechsupport.controller.model.blob.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.*;
import lombok.extern.jackson.Jacksonized;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Getter
@Builder
@Jacksonized
@JsonPropertyOrder({
    "container",
    "blobName",
    "processingStatus",
    "processingAttempt",
    "processingUpdatedAt"
})
public class BlobStatusItem {

  @Schema(
      description = "The blob container name",
      examples = {"fdr1-flows", "fdr3-flows"})
  private String container;

  @Schema(
      description = "The blob name",
      examples = {
          "2026-11-10-123456789.xml.zip",
          "2026-11-10-123456789.json.zip"
      })
  private String blobName;

  @Schema(
      description = "The current processing status of the blob",
      enumeration = {"PENDING", "PROCESSING", "ERROR"},
      examples = {"ERROR"})
  private String processingStatus;

  @Schema(
      description = "The number of processing attempts",
      examples = {"2"})
  private Integer processingAttempt;

  @Schema(
      description = "The UTC timestamp of the last processing status update",
      format = "date-time",
      examples = {"2026-11-10T14:00:00Z"})
  private String processingUpdatedAt;
}