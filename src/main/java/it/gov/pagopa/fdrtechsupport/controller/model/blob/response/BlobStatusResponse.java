package it.gov.pagopa.fdrtechsupport.controller.model.blob.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.util.List;
import lombok.*;
import lombok.extern.jackson.Jacksonized;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Getter
@Builder
@Jacksonized
@JsonPropertyOrder({"items", "count", "continuationToken"})
public class BlobStatusResponse {

  @Schema(description = "The list of blobs matching the search filters")
  private List<BlobStatusItem> items;

  @Schema(
      description = "The number of blobs returned in the current page, example = \"100\"")
  private Integer count;

  @Schema(
      description =
          "The opaque continuation token used to retrieve the next page. "
          + "Null if no further pages are available")
  private String continuationToken;
}