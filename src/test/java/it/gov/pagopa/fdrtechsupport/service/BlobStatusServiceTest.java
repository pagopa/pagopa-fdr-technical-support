package it.gov.pagopa.fdrtechsupport.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import it.gov.pagopa.fdrtechsupport.controller.model.blob.response.BlobStatusResponse;
import it.gov.pagopa.fdrtechsupport.repository.storage.BlobStatusRepository;
import it.gov.pagopa.fdrtechsupport.util.error.enums.AppErrorCodeMessageEnum;
import it.gov.pagopa.fdrtechsupport.util.error.exception.AppException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BlobStatusServiceTest {

  private BlobStatusRepository blobStatusRepository;
  private BlobStatusService blobStatusService;

  @BeforeEach
  void setup() {
    blobStatusRepository = mock(BlobStatusRepository.class);
    blobStatusService = new BlobStatusService(blobStatusRepository);
  }

  @Test
  @DisplayName("getBlobStatus - FDR1 container - OK")
  void getBlobStatus_fdr1_ok() {

    BlobStatusResponse response = emptyResponse();

    when(blobStatusRepository.findByTags(
        "fdr1-flows", "PENDING", null, null, 100, null))
        .thenReturn(response);

    BlobStatusResponse result = blobStatusService.getBlobStatus(
        "fdr1-flows", "PENDING", null, null, 100, null);

    assertSame(response, result);

    verify(blobStatusRepository).findByTags(
        "fdr1-flows", "PENDING", null, null, 100, null);
  }

  @Test
  @DisplayName("getBlobStatus - FDR3 container - OK")
  void getBlobStatus_fdr3_ok() {

    BlobStatusResponse response = emptyResponse();

    when(blobStatusRepository.findByTags(
        "fdr3-flows", "ERROR", null, null, 100, null))
        .thenReturn(response);

    BlobStatusResponse result = blobStatusService.getBlobStatus(
        "fdr3-flows", "ERROR", null, null, 100, null);

    assertSame(response, result);

    verify(blobStatusRepository).findByTags(
        "fdr3-flows", "ERROR", null, null, 100, null);
  }

  @Test
  @DisplayName("getBlobStatus - PROCESSING status - OK")
  void getBlobStatus_processing_ok() {

    when(blobStatusRepository.findByTags(
        "fdr3-flows", "PROCESSING", null, null, 100, null))
        .thenReturn(emptyResponse());

    BlobStatusResponse result = blobStatusService.getBlobStatus(
        "fdr3-flows", "PROCESSING", null, null, 100, null);

    assertNotNull(result);

    verify(blobStatusRepository).findByTags(
        "fdr3-flows", "PROCESSING", null, null, 100, null);
  }

  @Test
  @DisplayName("getBlobStatus - missing container - KO")
  void getBlobStatus_nullContainer_ko() {

    AppException ex = assertThrows(
        AppException.class,
        () -> blobStatusService.getBlobStatus(
            null, "ERROR", null, null, 100, null));

    assertEquals(
        AppErrorCodeMessageEnum.INVALID_BLOB_CONTAINER,
        ex.getCodeMessage());

    verifyNoInteractions(blobStatusRepository);
  }

  @Test
  @DisplayName("getBlobStatus - invalid container - KO")
  void getBlobStatus_invalidContainer_ko() {

    AppException ex = assertThrows(
        AppException.class,
        () -> blobStatusService.getBlobStatus(
            "invalid-container", "ERROR", null, null, 100, null));

    assertEquals(
        AppErrorCodeMessageEnum.INVALID_BLOB_CONTAINER,
        ex.getCodeMessage());

    verifyNoInteractions(blobStatusRepository);
  }

  @Test
  @DisplayName("getBlobStatus - missing status - OK")
  void getBlobStatus_nullStatus_ok() {

    when(blobStatusRepository.findByTags(
        "fdr3-flows", null, null, null, 100, null))
        .thenReturn(emptyResponse());

    BlobStatusResponse result = blobStatusService.getBlobStatus(
        "fdr3-flows", null, null, null, 100, null);

    assertNotNull(result);

    verify(blobStatusRepository).findByTags(
        "fdr3-flows", null, null, null, 100, null);
  }

  @Test
  @DisplayName("getBlobStatus - invalid status - KO")
  void getBlobStatus_invalidStatus_ko() {

    AppException ex = assertThrows(
        AppException.class,
        () -> blobStatusService.getBlobStatus(
            "fdr3-flows", "COMPLETED", null, null, 100, null));

    assertEquals(
        AppErrorCodeMessageEnum.INVALID_PROCESSING_STATUS,
        ex.getCodeMessage());

    verifyNoInteractions(blobStatusRepository);
  }

  @Test
  @DisplayName("getBlobStatus - valid date range - OK")
  void getBlobStatus_validDateRange_ok() {

    String dateFrom = "2026-12-01T00:00:00Z";
    String dateTo = "2026-12-04T23:59:59Z";

    when(blobStatusRepository.findByTags(
        "fdr3-flows", "ERROR", dateFrom, dateTo, 100, null))
        .thenReturn(emptyResponse());

    BlobStatusResponse result = blobStatusService.getBlobStatus(
        "fdr3-flows", "ERROR", dateFrom, dateTo, 100, null);

    assertNotNull(result);

    verify(blobStatusRepository).findByTags(
        "fdr3-flows", "ERROR", dateFrom, dateTo, 100, null);
  }

  @Test
  @DisplayName("getBlobStatus - only dateFrom - OK")
  void getBlobStatus_onlyDateFrom_ok() {

    String dateFrom = "2026-12-01T00:00:00Z";

    when(blobStatusRepository.findByTags(
        "fdr3-flows", "ERROR", dateFrom, null, 100, null))
        .thenReturn(emptyResponse());

    assertNotNull(blobStatusService.getBlobStatus(
        "fdr3-flows", "ERROR", dateFrom, null, 100, null));

    verify(blobStatusRepository).findByTags(
        "fdr3-flows", "ERROR", dateFrom, null, 100, null);
  }

  @Test
  @DisplayName("getBlobStatus - only dateTo - OK")
  void getBlobStatus_onlyDateTo_ok() {

    String dateTo = "2026-12-04T23:59:59Z";

    when(blobStatusRepository.findByTags(
        "fdr3-flows", "ERROR", null, dateTo, 100, null))
        .thenReturn(emptyResponse());

    assertNotNull(blobStatusService.getBlobStatus(
        "fdr3-flows", "ERROR", null, dateTo, 100, null));

    verify(blobStatusRepository).findByTags(
        "fdr3-flows", "ERROR", null, dateTo, 100, null);
  }

  @Test
  @DisplayName("getBlobStatus - invalid date format - KO")
  void getBlobStatus_invalidDateFormat_ko() {

    AppException ex = assertThrows(
        AppException.class,
        () -> blobStatusService.getBlobStatus(
            "fdr3-flows", "ERROR",
            "2026-12-01", null, 100, null));

    assertEquals(
        AppErrorCodeMessageEnum.DATE_BAD_REQUEST,
        ex.getCodeMessage());

    verifyNoInteractions(blobStatusRepository);
  }

  @Test
  @DisplayName("getBlobStatus - dates with milliseconds - OK")
  void getBlobStatus_dateWithMilliseconds_ok() {

    String dateFrom = "2026-12-01T00:00:00.123Z";
    String dateTo = "2026-12-04T23:59:59.999Z";

    String normalizedFrom = "2026-12-01T00:00:01Z";
    String normalizedTo = "2026-12-04T23:59:59Z";

    when(blobStatusRepository.findByTags(
        "fdr3-flows", "ERROR",
        normalizedFrom, normalizedTo, 100, null))
        .thenReturn(emptyResponse());

    BlobStatusResponse result = blobStatusService.getBlobStatus(
        "fdr3-flows", "ERROR",
        dateFrom, dateTo, 100, null);

    assertNotNull(result);

    verify(blobStatusRepository).findByTags(
        "fdr3-flows", "ERROR",
        normalizedFrom, normalizedTo, 100, null);
  }

  @Test
  @DisplayName("getBlobStatus - dates with timezone offset - OK")
  void getBlobStatus_dateWithOffset_ok() {

    String dateFrom = "2026-12-01T01:00:00+01:00";
    String dateTo = "2026-12-04T18:59:59-05:00";

    String normalizedFrom = "2026-12-01T00:00:00Z";
    String normalizedTo = "2026-12-04T23:59:59Z";

    when(blobStatusRepository.findByTags(
        "fdr3-flows", "ERROR",
        normalizedFrom, normalizedTo, 100, null))
        .thenReturn(emptyResponse());

    BlobStatusResponse result = blobStatusService.getBlobStatus(
        "fdr3-flows", "ERROR",
        dateFrom, dateTo, 100, null);

    assertNotNull(result);

    verify(blobStatusRepository).findByTags(
        "fdr3-flows", "ERROR",
        normalizedFrom, normalizedTo, 100, null);
  }

  @Test
  @DisplayName("getBlobStatus - dateFrom after dateTo - KO")
  void getBlobStatus_invalidDateRange_ko() {

    AppException ex = assertThrows(
        AppException.class,
        () -> blobStatusService.getBlobStatus(
            "fdr3-flows", "ERROR",
            "2026-12-04T00:00:00Z",
            "2026-12-01T00:00:00Z",
            100, null));

    assertEquals(
        AppErrorCodeMessageEnum.DATE_BAD_REQUEST,
        ex.getCodeMessage());

    verifyNoInteractions(blobStatusRepository);
  }

  @Test
  @DisplayName("getBlobStatus - equal dates - OK")
  void getBlobStatus_equalDates_ok() {

    String date = "2026-12-04T12:00:00Z";

    when(blobStatusRepository.findByTags(
        "fdr3-flows", "ERROR", date, date, 100, null))
        .thenReturn(emptyResponse());

    assertNotNull(blobStatusService.getBlobStatus(
        "fdr3-flows", "ERROR", date, date, 100, null));

    verify(blobStatusRepository).findByTags(
        "fdr3-flows", "ERROR", date, date, 100, null);
  }

  @Test
  @DisplayName("getBlobStatus - dates with offset and milliseconds - OK")
  void getBlobStatus_dateWithOffsetAndMilliseconds_ok() {

    String dateFrom = "2026-12-01T01:00:00.123+01:00";
    String dateTo = "2026-12-04T18:59:59.999-05:00";

    String normalizedFrom = "2026-12-01T00:00:01Z";
    String normalizedTo = "2026-12-04T23:59:59Z";

    when(blobStatusRepository.findByTags(
        "fdr3-flows", "ERROR",
        normalizedFrom, normalizedTo, 100, null))
        .thenReturn(emptyResponse());

    BlobStatusResponse result = blobStatusService.getBlobStatus(
        "fdr3-flows", "ERROR",
        dateFrom, dateTo, 100, null);

    assertNotNull(result);

    verify(blobStatusRepository).findByTags(
        "fdr3-flows", "ERROR",
        normalizedFrom, normalizedTo, 100, null);
  }

  @Test
  @DisplayName("getBlobStatus - empty normalized date range - OK")
  void getBlobStatus_emptyNormalizedDateRange_ok() {

    BlobStatusResponse result = blobStatusService.getBlobStatus(
        "fdr3-flows", "ERROR",
        "2026-12-01T00:00:00.100Z",
        "2026-12-01T00:00:00.900Z",
        100, null);

    assertNotNull(result);
    assertTrue(result.getItems().isEmpty());
    assertEquals(0, result.getCount());
    assertNull(result.getContinuationToken());

    verifyNoInteractions(blobStatusRepository);
  }

  @Test
  @DisplayName("getBlobStatus - invalid date range with offset - KO")
  void getBlobStatus_invalidDateRangeWithOffset_ko() {

    AppException ex = assertThrows(
        AppException.class,
        () -> blobStatusService.getBlobStatus(
            "fdr3-flows", "ERROR",
            "2026-12-01T10:00:00Z",
            "2026-12-01T11:00:00+02:00",
            100, null));

    assertEquals(
        AppErrorCodeMessageEnum.DATE_BAD_REQUEST,
        ex.getCodeMessage());

    verifyNoInteractions(blobStatusRepository);
  }

  @Test
  @DisplayName("getBlobStatus - default page size - OK")
  void getBlobStatus_defaultPageSize_ok() {

    when(blobStatusRepository.findByTags(
        "fdr3-flows", null, null, null, 100, null))
        .thenReturn(emptyResponse());

    assertNotNull(blobStatusService.getBlobStatus(
        "fdr3-flows", null, null, null, null, null));

    verify(blobStatusRepository).findByTags(
        "fdr3-flows", null, null, null, 100, null);
  }

  @Test
  @DisplayName("getBlobStatus - minimum page size - OK")
  void getBlobStatus_minPageSize_ok() {

    when(blobStatusRepository.findByTags(
        "fdr3-flows", null, null, null, 1, null))
        .thenReturn(emptyResponse());

    assertNotNull(blobStatusService.getBlobStatus(
        "fdr3-flows", null, null, null, 1, null));

    verify(blobStatusRepository).findByTags(
        "fdr3-flows", null, null, null, 1, null);
  }

  @Test
  @DisplayName("getBlobStatus - maximum page size - OK")
  void getBlobStatus_maxPageSize_ok() {

    when(blobStatusRepository.findByTags(
        "fdr3-flows", null, null, null, 1000, null))
        .thenReturn(emptyResponse());

    assertNotNull(blobStatusService.getBlobStatus(
        "fdr3-flows", null, null, null, 1000, null));

    verify(blobStatusRepository).findByTags(
        "fdr3-flows", null, null, null, 1000, null);
  }

  @Test
  @DisplayName("getBlobStatus - page size below minimum - KO")
  void getBlobStatus_pageSizeBelowMin_ko() {

    AppException ex = assertThrows(
        AppException.class,
        () -> blobStatusService.getBlobStatus(
            "fdr3-flows", null, null, null, 0, null));

    assertEquals(
        AppErrorCodeMessageEnum.INVALID_PAGE_SIZE,
        ex.getCodeMessage());

    verifyNoInteractions(blobStatusRepository);
  }

  @Test
  @DisplayName("getBlobStatus - page size above maximum - KO")
  void getBlobStatus_pageSizeAboveMax_ko() {

    AppException ex = assertThrows(
        AppException.class,
        () -> blobStatusService.getBlobStatus(
            "fdr3-flows", null, null, null, 1001, null));

    assertEquals(
        AppErrorCodeMessageEnum.INVALID_PAGE_SIZE,
        ex.getCodeMessage());

    verifyNoInteractions(blobStatusRepository);
  }

  @Test
  @DisplayName("getBlobStatus - continuation token - OK")
  void getBlobStatus_continuationToken_ok() {

    String token = "current-page-token";
    String nextToken = "next-page-token";

    BlobStatusResponse response = BlobStatusResponse.builder()
        .items(List.of())
        .count(0)
        .continuationToken(nextToken)
        .build();

    when(blobStatusRepository.findByTags(
        "fdr3-flows", "ERROR", null, null, 50, token))
        .thenReturn(response);

    BlobStatusResponse result = blobStatusService.getBlobStatus(
        "fdr3-flows", "ERROR", null, null, 50, token);

    assertEquals(nextToken, result.getContinuationToken());

    verify(blobStatusRepository).findByTags(
        "fdr3-flows", "ERROR", null, null, 50, token);
  }

  @Test
  @DisplayName("getBlobStatus - no matching blobs - OK")
  void getBlobStatus_emptyResponse_ok() {

    when(blobStatusRepository.findByTags(
        "fdr3-flows", "ERROR", null, null, 100, null))
        .thenReturn(emptyResponse());

    BlobStatusResponse result = blobStatusService.getBlobStatus(
        "fdr3-flows", "ERROR", null, null, 100, null);

    assertNotNull(result);
    assertTrue(result.getItems().isEmpty());
    assertEquals(0, result.getCount());
    assertNull(result.getContinuationToken());
  }

  @Test
  @DisplayName("getBlobStatus - repository exception - KO")
  void getBlobStatus_repositoryException_ko() {

    when(blobStatusRepository.findByTags(
        "fdr3-flows", "ERROR", null, null, 100, null))
        .thenThrow(new AppException(AppErrorCodeMessageEnum.ERROR));

    AppException ex = assertThrows(
        AppException.class,
        () -> blobStatusService.getBlobStatus(
            "fdr3-flows", "ERROR", null, null, 100, null));

    assertEquals(
        AppErrorCodeMessageEnum.ERROR,
        ex.getCodeMessage());
  }

  private static BlobStatusResponse emptyResponse() {

    return BlobStatusResponse.builder()
        .items(List.of())
        .count(0)
        .continuationToken(null)
        .build();
  }
}