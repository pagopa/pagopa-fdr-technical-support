package it.gov.pagopa.fdrtechsupport.service;

import it.gov.pagopa.fdrtechsupport.controller.model.blob.response.BlobStatusResponse;
import it.gov.pagopa.fdrtechsupport.repository.storage.BlobStatusRepository;
import it.gov.pagopa.fdrtechsupport.util.error.enums.AppErrorCodeMessageEnum;
import it.gov.pagopa.fdrtechsupport.util.error.exception.AppException;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

@ApplicationScoped
@Slf4j
public class BlobStatusService {

  private static final Set<String> ALLOWED_CONTAINERS =
      Set.of("fdr1-flows", "fdr3-flows");

  private static final Set<String> ALLOWED_STATUSES =
      Set.of("PENDING", "PROCESSING", "ERROR");

  private static final int DEFAULT_PAGE_SIZE = 100;
  private static final int MAX_PAGE_SIZE = 1000;

  private final BlobStatusRepository blobStatusRepository;

  public BlobStatusService(BlobStatusRepository blobStatusRepository) {
    this.blobStatusRepository = blobStatusRepository;
  }

  public BlobStatusResponse getBlobStatus(
      String container,
      String status,
      String dateFrom,
      String dateTo,
      Integer pageSize,
      String continuationToken) {

    // validate search filters
    validateContainer(container);
    validateStatus(status);
    validateDateRange(dateFrom, dateTo);

    // extract page size default if not set
    int effectivePageSize =
        pageSize == null ? DEFAULT_PAGE_SIZE : pageSize;

    validatePageSize(effectivePageSize);

    log.debug(
        "Searching FDR blobs with container [{}], status [{}], "
        + "dateFrom [{}], dateTo [{}], pageSize [{}]",
        container,
        status,
        dateFrom,
        dateTo,
        effectivePageSize);

    // retrieve blobs matching the processing tags
    BlobStatusResponse response =
        blobStatusRepository.findByTags(
            container,
            status,
            dateFrom,
            dateTo,
            effectivePageSize,
            continuationToken);

    log.debug(
        "Found [{}] blobs matching the search filters",
        response.getCount());

    return response;
  }

  private void validateContainer(String container) {

    if (container == null || !ALLOWED_CONTAINERS.contains(container)) {
      throw new AppException(
          AppErrorCodeMessageEnum.INVALID_BLOB_CONTAINER);
    }
  }

  private void validateStatus(String status) {

    if (status != null && !ALLOWED_STATUSES.contains(status)) {
      throw new AppException(
          AppErrorCodeMessageEnum.INVALID_PROCESSING_STATUS);
    }
  }

  private void validateDateRange(String dateFrom, String dateTo) {

    Instant from = parseDate(dateFrom);
    Instant to = parseDate(dateTo);

    if (from != null && to != null && from.isAfter(to)) {
      throw new AppException(
          AppErrorCodeMessageEnum.DATE_BAD_REQUEST);
    }
  }

  private Instant parseDate(String date) {

    if (date == null) {
      return null;
    }

    try {
      Instant instant = Instant.parse(date);

      if (!instant.toString().equals(date)
          || instant.getNano() != 0) {
        throw new AppException(
            AppErrorCodeMessageEnum.DATE_BAD_REQUEST);
      }

      return instant;

    } catch (DateTimeParseException e) {
      throw new AppException(
          AppErrorCodeMessageEnum.DATE_BAD_REQUEST);
    }
  }

  private void validatePageSize(int pageSize) {

    if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
      throw new AppException(
          AppErrorCodeMessageEnum.INVALID_PAGE_SIZE);
    }
  }
}