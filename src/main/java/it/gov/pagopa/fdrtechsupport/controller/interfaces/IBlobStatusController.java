package it.gov.pagopa.fdrtechsupport.controller.interfaces;

import it.gov.pagopa.fdrtechsupport.controller.model.blob.response.BlobStatusResponse;
import it.gov.pagopa.fdrtechsupport.openapi.APITableMetadata;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.RestQuery;

@Path("/fdr/blobs")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(
    name = "FDR Blob Status",
    description = "APIs for inspecting FDR blob processing status")
public interface IBlobStatusController {

  @GET
  @Path("/status")
  @Operation(
      operationId = "IBlobStatusController_getBlobStatus",
      summary = "Retrieve FDR blob processing status",
      description =
          "Retrieves FDR1 and FDR3 blobs based on their processing tags.")
  @APIResponses(
      value = {
          @APIResponse(
              responseCode = "200",
              description = "Success",
              content =
              @Content(
                  mediaType = MediaType.APPLICATION_JSON,
                  schema = @Schema(implementation = BlobStatusResponse.class))),
          @APIResponse(ref = "#/components/responses/ErrorResponse400"),
          @APIResponse(ref = "#/components/responses/ErrorResponse500")
      })
  @APITableMetadata(
      synchronism = APITableMetadata.APISynchronism.SYNC,
      authorization = APITableMetadata.APISecurityMode.NONE,
      authentication = APITableMetadata.APISecurityMode.APIKEY,
      readWriteIntense = APITableMetadata.ReadWrite.READ,
      cacheable = false)
  BlobStatusResponse getBlobStatus(
      @RestQuery
      @Parameter(
          required = true,
          description = "The blob container used as a search filter",
          example = "fdr3-flows")
      String container,
      @RestQuery
      @Parameter(
          description = "The current processing status of the blob",
          example = "ERROR")
      String status,
      @RestQuery
      @Parameter(
          description = "The starting date of the last processing update",
          example = "2026-11-10T00:00:00Z",
          schema = @Schema(type = SchemaType.STRING, format = "date-time"))
      String dateFrom,
      @RestQuery
      @Parameter(
          description = "The ending date of the last processing update",
          example = "2026-11-10T23:59:59Z",
          schema = @Schema(type = SchemaType.STRING, format = "date-time"))
      String dateTo,
      @RestQuery
      @DefaultValue("100")
      @Min(1)
      @Max(1000)
      @Parameter(
          description = "The maximum number of blobs returned per page",
          example = "100")
      Integer pageSize,
      @RestQuery
      @Parameter(
          description = "The continuation token used to retrieve the next page")
      String continuationToken);
}