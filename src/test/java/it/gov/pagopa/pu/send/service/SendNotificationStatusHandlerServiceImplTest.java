package it.gov.pagopa.pu.send.service;

import it.gov.pagopa.pu.send.dto.Counters;
import it.gov.pagopa.pu.send.dto.NotificationStatusChangeDTO;
import it.gov.pagopa.pu.send.dto.generated.CreateNotificationRequest;
import it.gov.pagopa.pu.send.dto.generated.StreamEventSummaryDTO;
import it.gov.pagopa.pu.send.model.Campaign;
import it.gov.pagopa.pu.send.model.SendNotificationNoPII;
import it.gov.pagopa.pu.send.repository.SendNotificationNoPIIRepository;
import it.gov.pagopa.pu.send.utils.Constants;
import it.gov.pagopa.pu.send.utils.TestUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.*;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SendNotificationStatusHandlerServiceImplTest {
  public static final uk.co.jemos.podam.api.PodamFactory podamFactory = TestUtils.getPodamFactory();

  @Mock
  private SendNotificationNoPIIRepository sendNotificationNoPIIRepositoryMock;
  @Mock
  private CampaignService campaignServiceMock;
  @Mock
  private CampaignCountersService campaignCountersServiceMock;

  @InjectMocks
  private SendNotificationStatusHandlerServiceImpl sendNotificationStatusHandlerService;

  @AfterEach
  void verifyNoMoreInteractions() {
    Mockito.verifyNoMoreInteractions(
      sendNotificationNoPIIRepositoryMock,
      campaignServiceMock,
      campaignCountersServiceMock
    );
  }

  @Test
  void whenHandleNewSendNotificationThenOk() {
    CreateNotificationRequest createNotificationRequest = podamFactory.manufacturePojo(CreateNotificationRequest.class);
    LocalDate creationDate = LocalDate.of(2026, Month.JUNE, 30);
    Campaign campaign = podamFactory.manufacturePojo(Campaign.class);
    try(MockedStatic<LocalDate> localDateMockedStatic = Mockito.mockStatic(LocalDate.class)) {
      localDateMockedStatic.when(() -> LocalDate.now(Constants.ZONEID)).thenReturn(creationDate);
      when(campaignServiceMock.createIfNotExists(
        createNotificationRequest.getExternalCampaignId(),
        createNotificationRequest.getCampaignName(),
        createNotificationRequest,
        creationDate
      )).thenReturn(campaign);
      doNothing().when(campaignServiceMock).incrementTotalAndUpdateEndDate(campaign.getCampaignId(),creationDate);

      Campaign result = sendNotificationStatusHandlerService.handleNewSendNotification(createNotificationRequest);

      Assertions.assertNotNull(result);
      Assertions.assertEquals(campaign,result);
    }
  }

  @Test
  void whenHandleSendNotificationStatusUpdateThenIncrFieldsPopulated() {
    String sendNotificationId = "sendNotificationId";
    String campaignId = "campaignId";

    List<StreamEventSummaryDTO> oldHistory = Collections.emptyList();
    List<StreamEventSummaryDTO> eventToPush = List.of(new StreamEventSummaryDTO());
    List<StreamEventSummaryDTO> newHistory = List.of(new StreamEventSummaryDTO());
    SendNotificationNoPII notification = SendNotificationNoPII.builder()
      .sendNotificationId(sendNotificationId).campaignId(campaignId).history(oldHistory).build();
    SendNotificationNoPII updatedNotification = SendNotificationNoPII.builder()
      .sendNotificationId(sendNotificationId).campaignId(campaignId).history(newHistory).build();

    Set<String> oldCounters = Set.of(Counters.Fields.accepted);
    Set<String> newCounters = Set.of(Counters.Fields.accepted, Counters.Fields.delivered);

    NotificationStatusChangeDTO notificationStatusChangeDTO = NotificationStatusChangeDTO.builder()
      .incrFields(Set.of(Counters.Fields.delivered))
      .decrFields(Set.of())
      .build();

    when(sendNotificationNoPIIRepositoryMock.pushStreamEventsHistory(sendNotificationId, eventToPush))
      .thenReturn(updatedNotification);
    when(campaignCountersServiceMock.calculateActiveCounters(notification)).thenReturn(oldCounters);
    when(campaignCountersServiceMock.calculateActiveCounters(updatedNotification)).thenReturn(newCounters);
    doNothing().when(campaignServiceMock).handleStatusChange(campaignId, notificationStatusChangeDTO);

    Assertions.assertDoesNotThrow(() -> sendNotificationStatusHandlerService.handleSendNotificationStatusUpdate(
      notification, eventToPush));
  }

  @Test
  void givenStatusDowngradeWhenHandleSendNotificationStatusUpdateThenDecrFieldsPopulated() {
    String sendNotificationId = "sendNotificationId";
    String campaignId = "campaignId";

    List<StreamEventSummaryDTO> oldHistory = List.of(podamFactory.manufacturePojo(StreamEventSummaryDTO.class));
    List<StreamEventSummaryDTO> eventToPush = List.of(podamFactory.manufacturePojo(StreamEventSummaryDTO.class));
    List<StreamEventSummaryDTO> newHistory = List.of(podamFactory.manufacturePojo(StreamEventSummaryDTO.class));
    SendNotificationNoPII notification = SendNotificationNoPII.builder()
      .sendNotificationId(sendNotificationId).campaignId(campaignId).history(oldHistory).build();
    SendNotificationNoPII updatedNotification = SendNotificationNoPII.builder()
      .sendNotificationId(sendNotificationId).campaignId(campaignId).history(newHistory).build();

    Set<String> oldCounters = Set.of(Counters.Fields.delivered, Counters.Fields.analogicCompletion);
    Set<String> newCounters = Set.of();

    NotificationStatusChangeDTO notificationStatusChangeDTO = NotificationStatusChangeDTO.builder()
      .incrFields(Set.of())
      .decrFields(Set.of(Counters.Fields.delivered, Counters.Fields.analogicCompletion))
      .build();

    when(sendNotificationNoPIIRepositoryMock.pushStreamEventsHistory(sendNotificationId, eventToPush)).thenReturn(updatedNotification);
    when(campaignCountersServiceMock.calculateActiveCounters(notification)).thenReturn(oldCounters);
    when(campaignCountersServiceMock.calculateActiveCounters(updatedNotification)).thenReturn(newCounters);
    doNothing().when(campaignServiceMock).handleStatusChange(campaignId, notificationStatusChangeDTO);

    Assertions.assertDoesNotThrow(() -> sendNotificationStatusHandlerService.handleSendNotificationStatusUpdate(
      notification, eventToPush));
  }

  @Test
  void givenSameStatusWhenHandleSendNotificationStatusUpdateThenNoUpdate() {
    String sendNotificationId = "sendNotificationId";
    String campaignId = "campaignId";

    List<StreamEventSummaryDTO> oldHistory = List.of(podamFactory.manufacturePojo(StreamEventSummaryDTO.class));
    List<StreamEventSummaryDTO> eventToPush = List.of(podamFactory.manufacturePojo(StreamEventSummaryDTO.class));
    List<StreamEventSummaryDTO> newHistory = List.of(podamFactory.manufacturePojo(StreamEventSummaryDTO.class));
    SendNotificationNoPII notification = SendNotificationNoPII.builder()
      .sendNotificationId(sendNotificationId).campaignId(campaignId).history(oldHistory).build();
    SendNotificationNoPII updatedNotification = SendNotificationNoPII.builder()
      .sendNotificationId(sendNotificationId).campaignId(campaignId).history(newHistory).build();

    Set<String> oldCounters = Set.of(Counters.Fields.analogicCompletion);
    Set<String> newCounters = Set.of(Counters.Fields.analogicCompletion);

    NotificationStatusChangeDTO notificationStatusChangeDTO = NotificationStatusChangeDTO.builder()
      .incrFields(Set.of())
      .decrFields(Set.of())
      .build();

    when(sendNotificationNoPIIRepositoryMock.pushStreamEventsHistory(sendNotificationId, eventToPush)).thenReturn(updatedNotification);
    when(campaignCountersServiceMock.calculateActiveCounters(notification)).thenReturn(oldCounters);
    when(campaignCountersServiceMock.calculateActiveCounters(updatedNotification)).thenReturn(newCounters);
    doNothing().when(campaignServiceMock).handleStatusChange(campaignId, notificationStatusChangeDTO);

    Assertions.assertDoesNotThrow(() -> sendNotificationStatusHandlerService.handleSendNotificationStatusUpdate(
      notification, eventToPush));
  }

  @Test
  void givenLastNotificationWhenHandleDeletedSendNotificationThenDeleteCampaign() {
    String campaignId = "campaignId";
    LocalDate notificationCreationDate = LocalDate.of(2026, Month.JUNE, 30);
    List<StreamEventSummaryDTO> history = new ArrayList<>();
    SendNotificationNoPII notification = SendNotificationNoPII.builder()
      .campaignId(campaignId).creationDate(notificationCreationDate.atStartOfDay()).history(history).build();

    Counters counters = new Counters();
    counters.setTotal(1L);
    Campaign campaign = podamFactory.manufacturePojo(Campaign.class);
    campaign.setCounters(counters);

    when(campaignServiceMock.getCampaignById(campaignId)).thenReturn(campaign);
    doNothing().when(campaignServiceMock).deleteCampaignById(campaignId);

    Assertions.assertDoesNotThrow(() -> sendNotificationStatusHandlerService.handleDeletedSendNotification(notification));
  }

  @Test
  void givenStartDateEqualsNotificationCreationDateWhenHandleDeletedSendNotificationThenUpdateStartDate() {
    String campaignId = "campaignId";
    LocalDate notificationCreationDate = LocalDate.of(2026, Month.JUNE, 30);
    LocalDate endDate = LocalDate.of(2026, Month.JULY, 5);
    List<StreamEventSummaryDTO> history = new ArrayList<>();
    SendNotificationNoPII notification = SendNotificationNoPII.builder()
      .campaignId(campaignId).creationDate(notificationCreationDate.atStartOfDay()).history(history).build();

    Counters counters = new Counters();
    counters.setTotal(2L);
    Campaign campaign = podamFactory.manufacturePojo(Campaign.class);
    campaign.setCounters(counters);
    campaign.setStartDate(notificationCreationDate);
    campaign.setEndDate(endDate);

    Set<String> calculatedCounters = new HashSet<>(Set.of(Counters.Fields.accepted, Counters.Fields.delivered, Counters.Fields.analogicCompletion));
    when(campaignCountersServiceMock.calculateActiveCounters(notification)).thenReturn(calculatedCounters);

    NotificationStatusChangeDTO notificationStatusChangeDTO = NotificationStatusChangeDTO.builder()
      .decrFields(Set.of(Counters.Fields.accepted, Counters.Fields.delivered, Counters.Fields.analogicCompletion, Counters.Fields.total))
      .build();

    SendNotificationNoPII sendNotification = podamFactory.manufacturePojo(SendNotificationNoPII.class);
    LocalDateTime newStartCreationDate = LocalDateTime.of(2026, Month.JULY, 3, 0, 0);
    sendNotification.setCreationDate(newStartCreationDate);

    when(campaignServiceMock.getCampaignById(campaignId)).thenReturn(campaign);
    doNothing().when(campaignServiceMock).handleStatusChange(campaignId, notificationStatusChangeDTO);
    when(sendNotificationNoPIIRepositoryMock.findTopByCampaignIdOrderByCreationDateAsc(campaignId))
      .thenReturn(sendNotification);
    doNothing().when(campaignServiceMock).updateStartDate(campaignId, newStartCreationDate.toLocalDate());

    Assertions.assertDoesNotThrow(() -> sendNotificationStatusHandlerService.handleDeletedSendNotification(notification));
  }

  @Test
  void givenEndDateEqualsNotificationCreationDateWhenHandleDeletedSendNotificationThenUpdateEndDate() {
    String campaignId = "campaignId";
    LocalDate notificationCreationDate = LocalDate.of(2026, Month.JUNE, 30);
    LocalDate startDate = LocalDate.of(2026, Month.JUNE, 1);
    List<StreamEventSummaryDTO> history = new ArrayList<>();
    SendNotificationNoPII notification = SendNotificationNoPII.builder()
      .campaignId(campaignId).creationDate(notificationCreationDate.atStartOfDay()).history(history).build();

    Counters counters = new Counters();
    counters.setTotal(2L);
    Campaign campaign = podamFactory.manufacturePojo(Campaign.class);
    campaign.setCounters(counters);
    campaign.setStartDate(startDate);
    campaign.setEndDate(notificationCreationDate);

    Set<String> calculatedCounters = new HashSet<>(Set.of(Counters.Fields.accepted, Counters.Fields.delivered, Counters.Fields.digitalCompletionCourtesyMessage));
    when(campaignCountersServiceMock.calculateActiveCounters(notification)).thenReturn(calculatedCounters);

    NotificationStatusChangeDTO notificationStatusChangeDTO = NotificationStatusChangeDTO.builder()
      .decrFields(Set.of(Counters.Fields.accepted, Counters.Fields.delivered, Counters.Fields.digitalCompletionCourtesyMessage, Counters.Fields.total))
      .build();

    SendNotificationNoPII sendNotification = podamFactory.manufacturePojo(SendNotificationNoPII.class);
    LocalDateTime newEndCreationDate = LocalDateTime.of(2026, Month.JUNE, 29, 0, 0);
    sendNotification.setCreationDate(newEndCreationDate);

    when(campaignServiceMock.getCampaignById(campaignId)).thenReturn(campaign);
    doNothing().when(campaignServiceMock).handleStatusChange(campaignId, notificationStatusChangeDTO);
    when(sendNotificationNoPIIRepositoryMock.findTopByCampaignIdOrderByCreationDateDesc(campaignId))
      .thenReturn(sendNotification);
    doNothing().when(campaignServiceMock).updateEndDate(campaignId, newEndCreationDate.toLocalDate());

    Assertions.assertDoesNotThrow(() -> sendNotificationStatusHandlerService.handleDeletedSendNotification(notification));
  }

  @Test
  void givenNeitherStartNorEndDateEqualsWhenHandleDeletedSendNotificationThenOnlyHandleStatusChange() {
    String campaignId = "campaignId";
    LocalDate notificationCreationDate = LocalDate.of(2026, Month.JUNE, 15);
    LocalDate startDate = LocalDate.of(2026, Month.JUNE, 1);
    LocalDate endDate = LocalDate.of(2026, Month.JUNE, 30);
    List<StreamEventSummaryDTO> history = new ArrayList<>();
    SendNotificationNoPII notification = SendNotificationNoPII.builder()
      .campaignId(campaignId).creationDate(notificationCreationDate.atStartOfDay()).history(history).build();

    Counters counters = new Counters();
    counters.setTotal(2L);
    Campaign campaign = podamFactory.manufacturePojo(Campaign.class);
    campaign.setCounters(counters);
    campaign.setStartDate(startDate);
    campaign.setEndDate(endDate);

    Set<String> calculatedCounters = Set.of(Counters.Fields.accepted);
    when(campaignCountersServiceMock.calculateActiveCounters(notification)).thenReturn(calculatedCounters);

    NotificationStatusChangeDTO notificationStatusChangeDTO = NotificationStatusChangeDTO.builder()
      .decrFields(Set.of(Counters.Fields.accepted, Counters.Fields.total))
      .build();

    when(campaignServiceMock.getCampaignById(campaignId)).thenReturn(campaign);
    doNothing().when(campaignServiceMock).handleStatusChange(campaignId, notificationStatusChangeDTO);

    Assertions.assertDoesNotThrow(() -> sendNotificationStatusHandlerService.handleDeletedSendNotification(notification));
  }

  @Test
  void givenNoHistoryWhenHandleDeletedSendNotificationThenOnlyTotalDecremented() {
    String campaignId = "campaignId";
    LocalDate notificationCreationDate = LocalDate.of(2026, Month.JUNE, 15);
    LocalDate startDate = LocalDate.of(2026, Month.JUNE, 1);
    LocalDate endDate = LocalDate.of(2026, Month.JUNE, 30);
    List<StreamEventSummaryDTO> history = null;
    SendNotificationNoPII notification = SendNotificationNoPII.builder()
      .campaignId(campaignId).creationDate(notificationCreationDate.atStartOfDay()).history(history).build();

    Counters counters = new Counters();
    counters.setTotal(2L);
    Campaign campaign = podamFactory.manufacturePojo(Campaign.class);
    campaign.setCounters(counters);
    campaign.setStartDate(startDate);
    campaign.setEndDate(endDate);

    NotificationStatusChangeDTO notificationStatusChangeDTO = NotificationStatusChangeDTO.builder()
      .decrFields(Set.of(Counters.Fields.total))
      .build();

    when(campaignServiceMock.getCampaignById(campaignId)).thenReturn(campaign);
    when(campaignCountersServiceMock.calculateActiveCounters(notification)).thenReturn(Set.of());
    doNothing().when(campaignServiceMock).handleStatusChange(campaignId, notificationStatusChangeDTO);

    Assertions.assertDoesNotThrow(() -> sendNotificationStatusHandlerService.handleDeletedSendNotification(notification));
  }
}
