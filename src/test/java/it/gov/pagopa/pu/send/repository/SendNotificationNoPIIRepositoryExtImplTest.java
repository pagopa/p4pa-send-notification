package it.gov.pagopa.pu.send.repository;

import com.mongodb.client.result.UpdateResult;
import it.gov.pagopa.pu.send.dto.CampaignCountersAggregationResult;
import it.gov.pagopa.pu.send.dto.SendNotificationFiltersDTO;
import it.gov.pagopa.pu.send.dto.SendNotificationRowFiltersDTO;
import it.gov.pagopa.pu.send.dto.generated.LegalFactDTO;
import it.gov.pagopa.pu.send.dto.generated.StreamEventSummaryDTO;
import it.gov.pagopa.pu.send.enums.FileStatus;
import it.gov.pagopa.pu.send.enums.NotificationStatus;
import it.gov.pagopa.pu.send.model.SendNotificationNoPII;
import it.gov.pagopa.pu.send.utils.Constants;
import it.gov.pagopa.pu.send.utils.TestUtils;
import it.gov.pagopa.send.dto.generated.NotificationRequestRefusedProblemErrorDTO;
import it.gov.pagopa.send.dto.generated.PreLoadResponseDTO;
import it.gov.pagopa.send.dto.generated.PreLoadResponseDTO.HttpMethodEnum;
import org.bson.Document;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import uk.co.jemos.podam.api.PodamFactory;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SendNotificationNoPIIRepositoryExtImplTest extends BaseMongoRepositoryTest {
  private final PodamFactory podamFactory = TestUtils.getPodamFactory();

  @Mock
  private UpdateResult updateResult;

  @InjectMocks
  private SendNotificationNoPIIRepositoryExtImpl repository;


  @Test
  void givenUpdateFilePreloadInformationThenVerify() {
    String sendNotificationId = "SENDNOTIFICATIONID";
    PreLoadResponseDTO preloadResponse = new PreLoadResponseDTO();
    preloadResponse.setPreloadIdx("TEST");
    preloadResponse.setKey("fileKey");
    preloadResponse.setSecret("fileSecret");
    preloadResponse.setHttpMethod(HttpMethodEnum.PUT);
    preloadResponse.setUrl("http://localhost");

    when(mongoTemplateMock.updateFirst(Mockito.any(Query.class), Mockito.any(Update.class), Mockito.eq(
        SendNotificationNoPII.class)))
      .thenReturn(updateResult);
    when(updateResult.getModifiedCount()).thenReturn(1L);

    UpdateResult result = repository.updateFilePreloadInformation(sendNotificationId, preloadResponse);

    assertEquals(1L, result.getModifiedCount());
  }

  @Test
  void givenUpdateNotificationStatusThenVerify() {
    String requestNotificationId = "requestId";
    NotificationStatus newStatus = NotificationStatus.SENDING;

    when(mongoTemplateMock.updateFirst(
      Mockito.any(Query.class), Mockito.any(Update.class), Mockito.eq(
          SendNotificationNoPII.class)))
      .thenReturn(updateResult);
    when(updateResult.getModifiedCount()).thenReturn(1L);

    UpdateResult result = repository.updateNotificationStatus(requestNotificationId, newStatus);

    assertEquals(1L, result.getModifiedCount());
  }

  @Test
  void givenErrorListWhenUpdateNotificationStatusByIdThenVerify() {
    String sendNotificationId = "SENDNOTIFICATIONID";
    NotificationStatus newStatus = NotificationStatus.SENDING;

    List<NotificationRequestRefusedProblemErrorDTO> errors = List.of(new NotificationRequestRefusedProblemErrorDTO());

    when(mongoTemplateMock.updateFirst(
        Mockito.any(Query.class), Mockito.any(Update.class), Mockito.eq(
          SendNotificationNoPII.class)))
      .thenReturn(updateResult);
    when(updateResult.getModifiedCount()).thenReturn(1L);

    UpdateResult result = repository.updateNotificationStatusById(sendNotificationId, newStatus, errors);

    assertEquals(1L, result.getModifiedCount());
  }

  @Test
  void givenNullErrorListWhenUpdateNotificationStatusByIdThenVerify() {
    String sendNotificationId = "SENDNOTIFICATIONID";
    NotificationStatus newStatus = NotificationStatus.SENDING;

    when(mongoTemplateMock.updateFirst(
      Mockito.any(Query.class), Mockito.any(Update.class), Mockito.eq(
        SendNotificationNoPII.class)))
      .thenReturn(updateResult);
    when(updateResult.getModifiedCount()).thenReturn(1L);

    UpdateResult result = repository.updateNotificationStatusById(sendNotificationId, newStatus, null);

    assertEquals(1L, result.getModifiedCount());
  }

  @Test
  void givenUpdateFileStatusThenVerify() {
    String sendNotificationId = "SENDNOTIFICATIONID";
    String fileName = "FILENAME";
    FileStatus newStatus = FileStatus.UPLOADED;

    when(mongoTemplateMock.updateFirst(Mockito.any(Query.class), Mockito.any(Update.class), Mockito.eq(
      SendNotificationNoPII.class))).thenReturn(updateResult);
    when(updateResult.getModifiedCount()).thenReturn(1L);

    UpdateResult result = repository.updateFileStatus(sendNotificationId, fileName, newStatus);

    assertEquals(1L, result.getModifiedCount());
  }

  @Test
  void givenUpdateFileVersionIdThenVerify() {
    String sendNotificationId = "SENDNOTIFICATIONID";
    String fileName = "FILENAME";
    String versionId = "VERSIONID";

    when(mongoTemplateMock.updateFirst(Mockito.any(Query.class), Mockito.any(Update.class), Mockito.eq(
      SendNotificationNoPII.class))).thenReturn(updateResult);
    when(updateResult.getModifiedCount()).thenReturn(1L);

    UpdateResult result = repository.updateFileVersionId(sendNotificationId, fileName, versionId);

    assertEquals(1L, result.getModifiedCount());
  }

  @Test
  void givenUpdateNotificationRequestIdThenVerify() {
    String sendNotificationId = "SENDNOTIFICATIONID";
    String notificationRequestId = "VERSIONID";

    when(mongoTemplateMock.updateFirst(Mockito.any(Query.class), Mockito.any(Update.class), Mockito.eq(
      SendNotificationNoPII.class))).thenReturn(updateResult);
    when(updateResult.getModifiedCount()).thenReturn(1L);

    UpdateResult result = repository.updateNotificationRequestId(sendNotificationId,notificationRequestId);

    assertEquals(1L, result.getModifiedCount());
  }

  @Test
  void givenUpdateNotificationIunThenVerify() {
    String sendNotificationId = "SENDNOTIFICATIONID";
    String iun = "IUN";

    when(mongoTemplateMock.updateFirst(Mockito.any(Query.class), Mockito.any(Update.class), Mockito.eq(
      SendNotificationNoPII.class))).thenReturn(updateResult);
    when(updateResult.getModifiedCount()).thenReturn(1L);

    UpdateResult result = repository.updateNotificationIun(sendNotificationId,iun);

    assertEquals(1L, result.getModifiedCount());
  }

  @Test
  void givenUpdateNotificationDateThenVerify() {
    String sendNotificationId = "SENDNOTIFICATIONID";
    OffsetDateTime now = OffsetDateTime.of(2026,7,1,12,0,0,0,ZoneOffset.UTC);

    when(mongoTemplateMock.updateFirst(Mockito.any(Query.class), Mockito.any(Update.class), Mockito.eq(
      SendNotificationNoPII.class))).thenReturn(updateResult);
    when(updateResult.getModifiedCount()).thenReturn(1L);

    UpdateResult result = repository.updateNotificationDate(sendNotificationId,now,"nav");

    assertEquals(1L, result.getModifiedCount());
  }

  @Test
  void givenIdAndOrganizationIdThenVerify() {
    String sendNotificationId = "SENDNOTIFICATIONID";
    Long organizationId = 1L;

    SendNotificationNoPII mockNotification = new SendNotificationNoPII();
    mockNotification.setSendNotificationId(sendNotificationId);
    mockNotification.setOrganizationId(organizationId);

    when(mongoTemplateMock.findOne(Mockito.any(Query.class), Mockito.eq(
      SendNotificationNoPII.class))).thenReturn(mockNotification);

    Optional<SendNotificationNoPII> result = repository.findByIdAndOrganizationId(sendNotificationId, organizationId);

    assertTrue(result.isPresent());
    assertEquals(sendNotificationId, result.get().getSendNotificationId());
    assertEquals(organizationId, result.get().getOrganizationId());
  }

  @Test
  void givenIdAndOrganizationIdThenReturnEmpty() {
    String sendNotificationId = "SENDNOTIFICATIONID";
    Long organizationId = 1L;

    when(mongoTemplateMock.findOne(Mockito.any(Query.class), Mockito.eq(
      SendNotificationNoPII.class))).thenReturn(null);

    Optional<SendNotificationNoPII> result = repository.findByIdAndOrganizationId(sendNotificationId, organizationId);

    assertFalse(result.isPresent());
  }

  @Test
  void givenNotificationRequestIdWhenFindByNotificationRequestIdThenOk() {
    String notificationRequestId = "NOTIFICATION_REQUEST_ID";
    SendNotificationNoPII expectedResult = new SendNotificationNoPII();

    when(mongoTemplateMock.findOne(Mockito.any(Query.class), Mockito.eq(
      SendNotificationNoPII.class))).thenReturn(expectedResult);

    Optional<SendNotificationNoPII> actualResult = repository.findByNotificationRequestId(notificationRequestId);

    assertTrue(actualResult.isPresent());
    assertEquals(expectedResult, actualResult.get());
  }

  @Test
  void givenAddNotificationLegalFactThenVerify() {
    String sendNotificationId = "SENDNOTIFICATIONID";
    LegalFactDTO fact = LegalFactDTO.builder().fileName("fileName").build();

    when(mongoTemplateMock.updateFirst(Mockito.any(Query.class), Mockito.any(Update.class), Mockito.eq(
      SendNotificationNoPII.class))).thenReturn(updateResult);
    when(updateResult.getModifiedCount()).thenReturn(1L);

    UpdateResult result = repository.addLegalFact(sendNotificationId, fact);

    assertEquals(1L, result.getModifiedCount());
  }

  @Test
  void givenUpdateLegalFactStatusThenVerify() {
    String sendNotificationId = "SENDNOTIFICATIONID";
    String filename = "fileName";
    FileStatus status = FileStatus.EXPIRED;

    when(mongoTemplateMock.updateFirst(Mockito.any(Query.class), Mockito.any(Update.class), Mockito.eq(
      SendNotificationNoPII.class))).thenReturn(updateResult);
    when(updateResult.getModifiedCount()).thenReturn(1L);

    UpdateResult result = repository.updateLegalFactStatus(sendNotificationId, filename, status);

    assertEquals(1L, result.getModifiedCount());
  }

  @Test
  void whenUpdateFileStatusAndDownloadDateThenOk() {
    String sendNotificationId = "SENDNOTIFICATIONID";
    String fileName = "FILENAME";
    OffsetDateTime now = OffsetDateTime.of(2026,7,1,12,0,0,0,ZoneOffset.UTC);
    FileStatus status = FileStatus.EXPIRED;

    when(mongoTemplateMock.updateFirst(Mockito.any(Query.class), Mockito.any(Update.class), Mockito.eq(
      SendNotificationNoPII.class))).thenReturn(updateResult);
    when(updateResult.getModifiedCount()).thenReturn(1L);

    UpdateResult result = repository.updateFileStatusAndUploadDate(sendNotificationId, fileName, status, now);

    assertEquals(1L, result.getModifiedCount());
  }

  @Test
  void givenCampaignIdWhenCalculateCampaignCountersThenReturnExpectedCounters() {
    String campaignId = "campaignId";
    CampaignCountersAggregationResult exRes = podamFactory.manufacturePojo(CampaignCountersAggregationResult.class);

    AggregationResults<CampaignCountersAggregationResult> aggregationResults = new AggregationResults<>(
      List.of(exRes),
      new Document()
    );

    when(mongoTemplateMock.aggregate(
      Mockito.any(Aggregation.class),
      Mockito.eq(SendNotificationNoPII.class),
      Mockito.eq(CampaignCountersAggregationResult.class)
    )).thenReturn(aggregationResults);

    CampaignCountersAggregationResult res = repository.calculateCampaignCounters(campaignId);

    assertEquals(exRes, res);
  }

  @Test
  void givenCampaignIdWithNoResultsWhenCalculateCampaignCountersThenReturnCountersWithZeroValues() {
    String campaignId = "campaignId";

    AggregationResults<CampaignCountersAggregationResult> aggregationResults =
      new AggregationResults<>(Collections.emptyList(), new Document());

    when(mongoTemplateMock.aggregate(
      Mockito.any(Aggregation.class),
      Mockito.eq(SendNotificationNoPII.class),
      Mockito.eq(CampaignCountersAggregationResult.class)
    )).thenReturn(aggregationResults);

    CampaignCountersAggregationResult res = repository.calculateCampaignCounters(campaignId);

    assertNotNull(res);
    assertEquals(0L, res.getTotal());
    assertEquals(0L, res.getAccepted());
    assertEquals(0L, res.getDelivered());
  }
  @Test
  void givenStreamEventsWhenPushStreamEventsHistoryThenOk() {
    String sendNotificationId = "sendNotificationId";
    StreamEventSummaryDTO streamEvent = new StreamEventSummaryDTO();
    List<StreamEventSummaryDTO> streamEvents = List.of(streamEvent);

    SendNotificationNoPII updatedSendNotification = new SendNotificationNoPII();
    updatedSendNotification.setHistory(streamEvents);

    when(mongoTemplateMock.findAndModify(
      Mockito.any(Query.class),
      Mockito.any(Update.class),
      Mockito.any(FindAndModifyOptions.class),
      Mockito.eq(SendNotificationNoPII.class))
    ).thenReturn(updatedSendNotification);

    SendNotificationNoPII result = repository.pushStreamEventsHistory(sendNotificationId, streamEvents);

    assertSame(updatedSendNotification, result);
  }

  @Test
  void whenFindCampaignsByFiltersThenOk() {
    SendNotificationFiltersDTO filters = podamFactory.manufacturePojo(SendNotificationFiltersDTO.class);

    List<SendNotificationNoPII> notifications = podamFactory.manufacturePojo(List.class, SendNotificationNoPII.class);
    Pageable pageable = PageRequest.of(0, notifications.size());
    int totalElements = notifications.size() + 1;

    when(mongoTemplateMock.count(Mockito.any(Query.class), Mockito.eq(SendNotificationNoPII.class))).thenReturn(Long.valueOf(totalElements));
    when(mongoTemplateMock.find(Mockito.any(Query.class), Mockito.eq(SendNotificationNoPII.class))).thenReturn(notifications);

    Page<SendNotificationNoPII> result = repository.findSendNotificationsByFilters(filters, pageable);

    assertEquals(totalElements, result.getTotalElements());
    assertEquals(notifications, result.getContent());
    assertEquals(pageable.getOffset(), result.getNumber());
    assertEquals(pageable.getPageSize(), result.getSize());
  }

  @Test
  void givenDocumentWithCampaignIdListKeyWhenFindIdsOfUpdatedCampaignsByNotificationUpdateDateThenOk() {
    //GIVEN
    OffsetDateTime latestFullRecalculationDate = OffsetDateTime.now(Constants.ZONEID);
    List<String> expectedCampaignIdList = List.of("id1", "id2", "id3");
    String campaignIdListAlias = SendNotificationNoPII.Fields.campaignId + "List";

    AggregationResults<Document> aggregationResults = new AggregationResults<>(
      List.of(new Document(campaignIdListAlias, expectedCampaignIdList)),
      new Document()
    );

    when(mongoTemplateMock.aggregate(
      Mockito.any(Aggregation.class),
      Mockito.eq(SendNotificationNoPII.class),
      Mockito.eq(Document.class)
    )).thenReturn(aggregationResults);

    //WHEN
    List<String> actualCampaignIdList = repository.findIdsOfUpdatedCampaignsByNotificationUpdateDate(latestFullRecalculationDate);

    //THEN
    Assertions.assertNotNull(actualCampaignIdList);
    Assertions.assertEquals(expectedCampaignIdList, actualCampaignIdList);
  }

  @Test
  void givenDocumentWithoutCampaignIdListKeyWhenFindIdsOfUpdatedCampaignsByNotificationUpdateDateThenEmptyList() {
    //GIVEN
    OffsetDateTime latestFullRecalculationDate = OffsetDateTime.now(Constants.ZONEID);

    AggregationResults<Document> aggregationResults = new AggregationResults<>(
      List.of(new Document()),
      new Document()
    );

    when(mongoTemplateMock.aggregate(
      Mockito.any(Aggregation.class),
      Mockito.eq(SendNotificationNoPII.class),
      Mockito.eq(Document.class)
    )).thenReturn(aggregationResults);

    //WHEN
    List<String> actualCampaignIdList = repository.findIdsOfUpdatedCampaignsByNotificationUpdateDate(latestFullRecalculationDate);

    //THEN
    Assertions.assertNotNull(actualCampaignIdList);
    Assertions.assertEquals(0, actualCampaignIdList.size());
  }

  @Test
  void givenNoDocumentWhenFindIdsOfUpdatedCampaignsByNotificationUpdateDateThenEmptyList() {
    //GIVEN
    OffsetDateTime latestFullRecalculationDate = OffsetDateTime.now(Constants.ZONEID);

    AggregationResults<Document> aggregationResults = new AggregationResults<>(
      List.of(),
      new Document()
    );

    when(mongoTemplateMock.aggregate(
      Mockito.any(Aggregation.class),
      Mockito.eq(SendNotificationNoPII.class),
      Mockito.eq(Document.class)
    )).thenReturn(aggregationResults);

    //WHEN
    List<String> actualCampaignIdList = repository.findIdsOfUpdatedCampaignsByNotificationUpdateDate(latestFullRecalculationDate);

    //THEN
    Assertions.assertNotNull(actualCampaignIdList);
    Assertions.assertEquals(0, actualCampaignIdList.size());
  }

  @Test
  void whenFindOrganizationSendNotificationsByFiltersThenOk() {
    // Given
    SendNotificationRowFiltersDTO filters = podamFactory.manufacturePojo(SendNotificationRowFiltersDTO.class);
    filters.setFetchAll(true);
    Document expectedQuery = new Document(SendNotificationNoPII.Fields.organizationId, filters.getOrganizationId())
      .append("$or", Arrays.asList(
        new Document(SendNotificationNoPII.Fields.orgSubUnitCode, new Document("$in", filters.getOrgSubUnitCodes())),
        new Document(SendNotificationNoPII.Fields.orgSubUnitCode, null)))
      .append(SendNotificationNoPII.Fields.iun, filters.getIun())
      .append("creationDate", new Document("$gte", filters.getDateFrom().atStartOfDay()).append("$lt", LocalDateTime.of(filters.getDateTo(), LocalTime.MAX.truncatedTo(ChronoUnit.MILLIS))))
      .append(SendNotificationNoPII.Fields.status, new Document("$in", filters.getStatuses()))
      .append(SendNotificationNoPIIRepositoryExtImpl.FIELD_RECIPIENT_FISCAL_CODE_HASH, filters.getFiscalCodeHash());
    List<SendNotificationNoPII> notifications = podamFactory.manufacturePojo(List.class, SendNotificationNoPII.class);
    Pageable pageable = PageRequest.of(0, notifications.size());

    when(mongoTemplateMock.count(Mockito.argThat(q -> expectedQuery.equals(q.getQueryObject())), Mockito.eq(SendNotificationNoPII.class))).thenReturn(10L);
    when(mongoTemplateMock.find(Mockito.argThat(q ->
      expectedQuery.equals(q.getQueryObject())
        && q.getLimit() == pageable.getPageSize()), Mockito.eq(SendNotificationNoPII.class)))
      .thenReturn(notifications);

    // When
    Page<SendNotificationNoPII> result = repository.findOrganizationSendNotificationsByFilters(filters, pageable);

    // Then
    assertEquals(10L, result.getTotalElements());
    assertEquals(notifications, result.getContent());
  }

  @Test
  void givenOnlyDateFromWhenFindOrganizationSendNotificationsByFiltersThenNoDateCriteria() {
    // Given
    LocalDate dateFrom = LocalDate.of(2026, Month.JANUARY, 1);
    SendNotificationRowFiltersDTO filters = SendNotificationRowFiltersDTO.builder()
      .organizationId(1L)
      .dateFrom(dateFrom)
      .build();
    Document expectedQuery = new Document(SendNotificationNoPII.Fields.organizationId, 1L)
      .append(SendNotificationNoPII.Fields.orgSubUnitCode, null);
    Pageable pageable = PageRequest.of(0, 10);

    when(mongoTemplateMock.count(Mockito.argThat(q -> expectedQuery.equals(q.getQueryObject())), Mockito.eq(SendNotificationNoPII.class))).thenReturn(0L);
    when(mongoTemplateMock.find(Mockito.argThat(q -> expectedQuery.equals(q.getQueryObject())), Mockito.eq(SendNotificationNoPII.class))).thenReturn(List.of());

    // When
    Page<SendNotificationNoPII> result = repository.findOrganizationSendNotificationsByFilters(filters, pageable);

    // Then
    assertEquals(0L, result.getTotalElements());
    assertTrue(result.getContent().isEmpty());
  }

  @Test
  void givenOnlyDateToWhenFindOrganizationSendNotificationsByFiltersThenNoDateCriteria() {
    // Given
    LocalDate dateTo = LocalDate.of(2026, Month.JANUARY, 31);
    SendNotificationRowFiltersDTO filters = SendNotificationRowFiltersDTO.builder()
      .organizationId(1L)
      .dateTo(dateTo)
      .build();
    Document expectedQuery = new Document(SendNotificationNoPII.Fields.organizationId, 1L)
      .append(SendNotificationNoPII.Fields.orgSubUnitCode, null);
    Pageable pageable = PageRequest.of(0, 10);

    when(mongoTemplateMock.count(Mockito.argThat(q -> expectedQuery.equals(q.getQueryObject())), Mockito.eq(SendNotificationNoPII.class))).thenReturn(0L);
    when(mongoTemplateMock.find(Mockito.argThat(q -> expectedQuery.equals(q.getQueryObject())), Mockito.eq(SendNotificationNoPII.class))).thenReturn(List.of());

    // When
    Page<SendNotificationNoPII> result = repository.findOrganizationSendNotificationsByFilters(filters, pageable);

    // Then
    assertEquals(0L, result.getTotalElements());
    assertTrue(result.getContent().isEmpty());
  }

  @Test
  void whenUpdateNotificationIunAndStatusThenOk() {
    String sendNotificationId = "SENDNOTIFICATIONID";
    String iun = "IUN";
    NotificationStatus status = NotificationStatus.SENDING;

    when(mongoTemplateMock.updateFirst(Mockito.any(Query.class), Mockito.any(Update.class), Mockito.eq(
      SendNotificationNoPII.class))).thenReturn(updateResult);
    when(updateResult.getModifiedCount()).thenReturn(1L);

    UpdateResult result = repository.updateNotificationIunAndStatus(sendNotificationId,iun, status);

    assertEquals(1L, result.getModifiedCount());
  }
}
