package it.gov.pagopa.fdrtechsupport.controller;

import it.gov.pagopa.fdrtechsupport.controller.interfaces.IBlobStatusController;
import it.gov.pagopa.fdrtechsupport.controller.model.blob.response.BlobStatusResponse;
import it.gov.pagopa.fdrtechsupport.service.BlobStatusService;

public class BlobStatusController implements IBlobStatusController {

  private final BlobStatusService blobStatusService;

  public BlobStatusController(BlobStatusService blobStatusService) {
    this.blobStatusService = blobStatusService;
  }

  @Override
  public BlobStatusResponse getBlobStatus(
      String container,
      String status,
      String dateFrom,
      String dateTo,
      Integer pageSize,
      String continuationToken) {

    return blobStatusService.getBlobStatus(
        container,
        status,
        dateFrom,
        dateTo,
        pageSize,
        continuationToken);
  }
}
