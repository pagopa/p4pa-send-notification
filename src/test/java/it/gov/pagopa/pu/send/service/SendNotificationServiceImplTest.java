package it.gov.pagopa.pu.send.service;

import com.mongodb.client.result.UpdateResult;
import it.gov.pagopa.pu.common.pii.citizen.model.PersonalData;
import it.gov.pagopa.pu.common.pii.citizen.service.DataCipherService;
import it.gov.pagopa.pu.organization.dto.generated.OrgSubUnit;
import it.gov.pagopa.pu.organization.dto.generated.Organization;
import it.gov.pagopa.pu.organization.dto.generated.OrganizationApiKey;
import it.gov.pagopa.pu.organization.dto.generated.OrganizationApiKeyType;
import it.gov.pagopa.pu.send.connector.organization.service.OrgSubUnitService;
import it.gov.pagopa.pu.send.connector.organization.service.OrganizationService;
import it.gov.pagopa.pu.send.connector.pagopa.send.SendService;
import it.gov.pagopa.pu.send.connector.workflow.service.WorkflowService;
import it.gov.pagopa.pu.send.dto.*;
import it.gov.pagopa.pu.send.dto.generated.*;
import it.gov.pagopa.pu.send.enums.FileStatus;
import it.gov.pagopa.pu.send.enums.NotificationStatus;
import it.gov.pagopa.pu.send.exception.*;
import it.gov.pagopa.pu.send.exception.common.NotFoundException;
import it.gov.pagopa.pu.send.mapper.CreateNotificationRequest2SendNotificationMapper;
import it.gov.pagopa.pu.send.mapper.PagedSendNotificationAndCampaignViewDTOMapper;
import it.gov.pagopa.pu.send.mapper.SendNotification2SendNotificationDTOMapper;
import it.gov.pagopa.pu.send.model.Campaign;
import it.gov.pagopa.pu.send.model.SendNotificationNoPII;
import it.gov.pagopa.pu.send.repository.CampaignRepository;
import it.gov.pagopa.pu.send.repository.SendNotificationNoPIIRepository;
import it.gov.pagopa.pu.send.repository.SendNotificationPIIRepository;
import it.gov.pagopa.pu.send.utils.Constants;
import it.gov.pagopa.pu.send.utils.ErrorCodeConstants;
import it.gov.pagopa.pu.send.utils.TestUtils;
import it.gov.pagopa.pu.workflowhub.dto.generated.WorkflowCreatedDTO;
import it.gov.pagopa.send.dto.generated.LegalFactCategoryDTO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import uk.co.jemos.podam.api.PodamFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.*;
import java.util.*;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SendNotificationServiceImplTest {
  public static final PodamFactory podamFactory = TestUtils.getPodamFactory();
  @Mock
  private SendNotificationNoPIIRepository sendNotificationNoPIIRepositoryMock;
  @Mock
  private SendNotificationPIIRepository sendNotificationPIIRepositoryMock;
  @Mock
  private CreateNotificationRequest2SendNotificationMapper mapperMock;
  @Mock
  private WorkflowService workflowServiceMock;
  @Mock
  private FileStorerService fileStorerServiceMock;
  @Mock
  private TaxonomyValidatorService taxonomyValidatorServiceMock;
  @Mock
  private SendNotification2SendNotificationDTOMapper sendNotificationDTOMapperMock;
  @Mock
  private OrganizationService organizationServiceMock;
  @Mock
  private OrgSubUnitService orgSubUnitServiceMock;
  @Mock
  private SendNotificationStatusHandlerService sendNotificationStatusHandlerServiceMock;
  @Mock
  private SendNotificationPaidService sendNotificationPaidServiceMock;
  @Mock
  private DataCipherService dataCipherServiceMock;
  @Mock
  private PagedSendNotificationAndCampaignViewDTOMapper pagedSendNotificationAndCampaignViewDTOMapperMock;
  @Mock
  private CampaignRepository campaignRepositoryMock;
  @Mock
  private SendService sendServiceMock;

  @InjectMocks
  private SendNotificationServiceImpl sendNotificationService;

  @AfterEach
  void verifyNoInteractions() {
    Mockito.verifyNoMoreInteractions(
      sendNotificationNoPIIRepositoryMock,
      sendNotificationPIIRepositoryMock,
      mapperMock,
      workflowServiceMock,
      fileStorerServiceMock,
      taxonomyValidatorServiceMock,
      sendNotificationDTOMapperMock,
      organizationServiceMock,
      orgSubUnitServiceMock,
      sendNotificationStatusHandlerServiceMock,
      sendNotificationPaidServiceMock,
      dataCipherServiceMock,
      pagedSendNotificationAndCampaignViewDTOMapperMock,
      campaignRepositoryMock,
      sendServiceMock
    );
  }

  @Test
  void givenCreateNotificationRequestWhenCreateSendNotificationThenReturnCreateNotificationResponse(){
    // Given
    CreateNotificationRequest request = new CreateNotificationRequest();
    request.setOrganizationId(1L);
    request.setTaxonomyCode("0101");
    request.setExternalCampaignId("externalCampaignId");

    SendNotification sendNotification = new SendNotification();
    sendNotification.setSendNotificationId("SENDNOTIFICATIONID");
    sendNotification.setStatus(NotificationStatus.WAITING_FILE);
    String accessToken = "accessToken";
    Organization org = new Organization();

    Campaign campaign = new Campaign();
    campaign.setCampaignId("campaignId");

    PersonalData personalData = new PersonalData();
    personalData.setId(1L);

    LocalDate expectedDate = LocalDate.of(2026, Month.JUNE, 21);

    when(mapperMock.mapToModel(request, campaign.getCampaignId(), accessToken)).thenReturn(sendNotification);
    when(sendNotificationPIIRepositoryMock.save(Mockito.any(SendNotification.class))).thenReturn(sendNotification);
    when(organizationServiceMock.getOrganization(request.getOrganizationId(), accessToken)).thenReturn(org);
    doNothing().when(taxonomyValidatorServiceMock).validateTaxonomyCode(org, request.getTaxonomyCode(), accessToken);
    when(organizationServiceMock.getOrganizationApiKeys(request.getOrganizationId(), null, accessToken))
      .thenReturn(List.of(new OrganizationApiKey(OrganizationApiKeyType.SEND, null)));
    when(sendNotificationStatusHandlerServiceMock.handleNewSendNotification(request)).thenReturn(campaign);
    when(sendNotificationPaidServiceMock.handlePaidNotification(sendNotification.getNoPII())).thenReturn(Optional.ofNullable(sendNotification.getNoPII()));

    try (MockedStatic<LocalDate> localDateMock = Mockito.mockStatic(LocalDate.class)) {
      localDateMock.when(() -> LocalDate.now(Constants.ZONEID)).thenReturn(expectedDate);

      CreateNotificationResponse response = sendNotificationService.createSendNotification(request, accessToken);

      verify(sendNotificationPIIRepositoryMock).save(sendNotification);
      Assertions.assertNotNull(response);
      Assertions.assertEquals("SENDNOTIFICATIONID", response.getSendNotificationId());
    }
  }

  @Test
  void givenNotExistingOrganizationWhenCreateSendNotificationThenThrowNotFoundException() {
    CreateNotificationRequest request = new CreateNotificationRequest();
    request.setOrganizationId(1L);
    String accessToken = "accessToken";

    when(organizationServiceMock.getOrganization(request.getOrganizationId(), accessToken))
      .thenReturn(null);

    NotFoundException exception = Assertions.assertThrows(NotFoundException.class, () ->
      sendNotificationService.createSendNotification(request, accessToken)
    );

    Assertions.assertEquals(ErrorCodeConstants.ERROR_CODE_ORGANIZATION_NOT_FOUND, exception.getCode());
  }

  @Test
  void givenNotExistingSubUnitWhenCreateSendNotificationThenThrowNotFoundException() {
    CreateNotificationRequest request = new CreateNotificationRequest();
    request.setOrganizationId(1L);
    request.setTaxonomyCode("0101");
    request.setSubUnitCode("SUB01");
    String accessToken = "accessToken";
    Organization org = new Organization();

    when(organizationServiceMock.getOrganization(request.getOrganizationId(), accessToken))
      .thenReturn(org);

    Mockito.doNothing().when(taxonomyValidatorServiceMock)
      .validateTaxonomyCode(org, request.getTaxonomyCode(), accessToken);

    when(orgSubUnitServiceMock.getOrgSubUnitById(request.getOrganizationId(), request.getSubUnitCode(), accessToken))
      .thenReturn(null);

    NotFoundException exception = Assertions.assertThrows(NotFoundException.class, () ->
      sendNotificationService.createSendNotification(request, accessToken)
    );

    Assertions.assertEquals(ErrorCodeConstants.ERROR_CODE_ORG_SUB_UNIT_NOT_FOUND, exception.getCode());
  }

  @Test
  void givenCreateNotificationRequestWithSubUnitWhenCreateSendNotificationThenReturnCreateNotificationResponse() {
    CreateNotificationRequest request = new CreateNotificationRequest();
    request.setOrganizationId(1L);
    request.setTaxonomyCode("0101");
    request.setSubUnitCode("SUB01");
    request.setExternalCampaignId("externalCampaignId");

    SendNotification sendNotification = new SendNotification();
    sendNotification.setSendNotificationId("SENDNOTIFICATIONID");
    sendNotification.setStatus(NotificationStatus.WAITING_FILE);
    String accessToken = "accessToken";
    Organization org = new Organization();
    OrgSubUnit subUnit = new OrgSubUnit();
    Campaign campaign = new Campaign();
    campaign.setCampaignId("campaignId");

    LocalDate expectedDate = LocalDate.of(2026, Month.JUNE, 21);

    when(organizationServiceMock.getOrganization(request.getOrganizationId(), accessToken))
      .thenReturn(org);
    Mockito.doNothing().when(taxonomyValidatorServiceMock)
      .validateTaxonomyCode(org, request.getTaxonomyCode(), accessToken);

    when(orgSubUnitServiceMock.getOrgSubUnitById(request.getOrganizationId(), request.getSubUnitCode(), accessToken))
      .thenReturn(subUnit);
    when(organizationServiceMock.getOrganizationApiKeys(request.getOrganizationId(), request.getSubUnitCode(), accessToken))
      .thenReturn(List.of(new OrganizationApiKey(OrganizationApiKeyType.SEND, null)));

    when(mapperMock.mapToModel(request, campaign.getCampaignId(), accessToken)).thenReturn(sendNotification);
    when(sendNotificationPIIRepositoryMock.save(Mockito.any(SendNotification.class)))
      .thenReturn(sendNotification);
    when(sendNotificationStatusHandlerServiceMock.handleNewSendNotification(request)).thenReturn(campaign);
    when(sendNotificationPaidServiceMock.handlePaidNotification(sendNotification.getNoPII())).thenReturn(Optional.ofNullable(sendNotification.getNoPII()));

    try (MockedStatic<LocalDate> localDateMock = Mockito.mockStatic(LocalDate.class)) {
      localDateMock.when(() -> LocalDate.now(Constants.ZONEID)).thenReturn(expectedDate);

      CreateNotificationResponse response = sendNotificationService.createSendNotification(request, accessToken);

      verify(sendNotificationPIIRepositoryMock).save(sendNotification);
      Assertions.assertNotNull(response);
      Assertions.assertEquals("SENDNOTIFICATIONID", response.getSendNotificationId());
    }
  }

  @Test
  void givenStartNotificationRequestWhenStartSendNotificationThenReturnVerifyAllFilesReady() {
    String sendNotificationId = "sendNotificationId";
    String fileName = "file.pdf";
    LoadFileRequest loadFileRequest = new LoadFileRequest("9e9LsYp4qQ4bjyGI4Mp/jmBN2jKehKTTaonMr1AJEPU=",fileName);
    SendNotificationNoPII notification = createMockNotification(sendNotificationId, fileName, FileStatus.WAITING);
    SendNotificationNoPII updatedNotification = createMockNotification(sendNotificationId, fileName, FileStatus.READY);
    WorkflowCreatedDTO workflow = new WorkflowCreatedDTO("workflowId", "runId");
    InputStream inputStream = new ByteArrayInputStream("TEST FILE HASH P4PA SEND".getBytes());
    OffsetDateTime now = OffsetDateTime.of(2026,7,1,12,0,0,0, ZoneOffset.UTC);

    when(sendNotificationNoPIIRepositoryMock.findById(sendNotificationId))
      .thenReturn(Optional.of(notification))
      .thenReturn(Optional.of(updatedNotification));
    when(fileStorerServiceMock.retrieveFile(notification.getOrganizationId(), sendNotificationId, sendNotificationId+"_"+fileName)).thenReturn(inputStream);
    when(workflowServiceMock.sendNotificationProcess(sendNotificationId, null))
        .thenReturn(workflow);

    try(MockedStatic<OffsetDateTime> offsetDateTimeMock = Mockito.mockStatic(OffsetDateTime.class)) {
      offsetDateTimeMock.when(()->OffsetDateTime.now(Constants.ZONEID)).thenReturn(now);
      when(sendNotificationNoPIIRepositoryMock.updateFileStatusAndUploadDate(sendNotificationId,fileName, FileStatus.READY, now)).thenReturn(null);

      StartNotificationResponse result = sendNotificationService.startSendNotification(sendNotificationId, loadFileRequest, null);

      Assertions.assertEquals(new StartNotificationResponse("workflowId", "runId"), result);

      verify(sendNotificationNoPIIRepositoryMock).updateNotificationStatusById(sendNotificationId, NotificationStatus.SENDING, null);
      verify(workflowServiceMock).sendNotificationProcess(sendNotificationId, null);
    }
  }

  @Test
  void givenStartNotificationRequestWhenStartSendNotificationThenExceptionFileNotFound() {
    String sendNotificationId = "sendNotificationId";
    LoadFileRequest loadFileRequest = new LoadFileRequest("DIGEST", "NOTEXISTS");
    SendNotificationNoPII notification = new SendNotificationNoPII();
    notification.setStatus(NotificationStatus.WAITING_FILE);
    notification.setDocuments(List.of());

    when(sendNotificationNoPIIRepositoryMock.findById(sendNotificationId)).thenReturn(
      Optional.of(notification));

    SendNotificationFileNotFoundException exception = Assertions.assertThrows(SendNotificationFileNotFoundException.class, () -> sendNotificationService.startSendNotification(sendNotificationId, loadFileRequest, null));

    Assertions.assertEquals("FILE_NOT_FOUND",exception.getCode());
    Assertions.assertEquals("File not found with id: NOTEXISTS", exception.getMessage());
  }


  @Test
  void givenStartNotificationRequestWhenStartSendNotificationThenExceptionInvalidSignature() {
    String sendNotificationId = "sendNotificationId";
    String fileName = "file.pdf";
    LoadFileRequest loadFileRequest = new LoadFileRequest("DIGEST", fileName);
    SendNotificationNoPII notification = createMockNotification(sendNotificationId, fileName, FileStatus.WAITING);
    InputStream inputStream = new ByteArrayInputStream("TEST FILE HASH P4PA SEND".getBytes());

    when(fileStorerServiceMock.retrieveFile(notification.getOrganizationId(), sendNotificationId,sendNotificationId+"_"+fileName)).thenReturn(inputStream);
    when(sendNotificationNoPIIRepositoryMock.findById(sendNotificationId)).thenReturn(
      Optional.of(notification));

    InvalidSignatureException exception = Assertions.assertThrows(InvalidSignatureException.class, () -> sendNotificationService.startSendNotification(sendNotificationId, loadFileRequest, null));

    Assertions.assertEquals("INVALID_SIGNATURE",exception.getCode());
    Assertions.assertEquals("File "+fileName+" has not a valid signature", exception.getMessage());
  }


  @ParameterizedTest
  @EnumSource(value = NotificationStatus.class, names = {
    "WAITING_FILE", "SENDING", "REGISTERED", "UPLOADED"
  })
  void givenNotificationWithStatusBeforeInValidationWhenDeleteSendNotificationThenVerify(
    NotificationStatus notificationStatus
  ) {
    //Given
    String sendNotificationId = "sendNotificationId";
    String fileName = "file.pdf";
    Path relativePath = Path.of("1/sendNotificationId");

    SendNotificationNoPII notification = createMockNotification(sendNotificationId, fileName, FileStatus.READY, notificationStatus);
    notification.setCreationDate(LocalDateTime.of(2026,Month.JUNE,30,12,0));
    PuPayment puPayment = new PuPayment();
    Payment payment = new Payment();
    PagoPa pagoPa = new PagoPa();
    Attachment attachment = new Attachment();
    attachment.setFileName("FILENAME");
    pagoPa.setAttachment(attachment);
    F24Payment f24 = new F24Payment();
    f24.setMetadataAttachment(attachment);
    payment.setF24(f24);
    payment.setPagoPa(pagoPa);
    puPayment.setPayment(payment);
    notification.getRecipients().getFirst().setPuPayments(List.of(puPayment));

    //When
    when(sendNotificationNoPIIRepositoryMock.findById(sendNotificationId)).thenReturn(
      Optional.of(notification));
    when(fileStorerServiceMock.buildRelativeSendPath(
      notification.getOrganizationId(), sendNotificationId)).thenReturn(relativePath);
    Mockito.doNothing().when(sendNotificationStatusHandlerServiceMock).handleDeletedSendNotification(notification);
    //Then
    sendNotificationService.deleteSendNotification(sendNotificationId);
    verify(sendNotificationPIIRepositoryMock).delete(notification);
  }

  @Test
  void givenDeleteNotificationRequestWhenDeleteSendNotificationThenDeleteFileException() {
    //Given
    String sendNotificationId = "sendNotificationId";
    String fileName = "file.pdf";
    Path relativePath = Path.of("1/sendNotificationId");

    SendNotificationNoPII notification = createMockNotification(sendNotificationId, fileName, FileStatus.READY);
    PuPayment puPayment = new PuPayment();
    Payment payment = new Payment();
    PagoPa pagoPa = new PagoPa();
    Attachment attachment = new Attachment();
    attachment.setFileName("FILENAME");
    pagoPa.setAttachment(attachment);
    F24Payment f24 = new F24Payment();
    f24.setMetadataAttachment(attachment);
    payment.setF24(f24);
    payment.setPagoPa(pagoPa);
    puPayment.setPayment(payment);
    notification.getRecipients().getFirst().setPuPayments(List.of(puPayment));

    //When
    when(sendNotificationNoPIIRepositoryMock.findById(sendNotificationId)).thenReturn(
      Optional.of(notification));
    when(fileStorerServiceMock.buildRelativeSendPath(
      notification.getOrganizationId(), sendNotificationId)).thenReturn(relativePath);
    try (MockedStatic<Files> mockedFiles = mockStatic(Files.class)) {
      mockedFiles.when(() -> Files.deleteIfExists(any(Path.class))).thenThrow(new IOException("DUMMY"));
      //Then
      Assertions.assertThrows(DeleteFileException.class, () -> sendNotificationService.deleteSendNotification(sendNotificationId));
    }
  }

  @ParameterizedTest
  @EnumSource(value = NotificationStatus.class, names = {
    "IN_VALIDATION", "ACCEPTED", "REFUSED", "DELIVERING", "DELIVERED", "VIEWED",
    "EFFECTIVE_DATE", "PAID", "UNREACHABLE", "CANCELLED", "RETURNED_TO_SENDER"
  })
  void givenNotificationWithStatusEqualsOrAfterInValidationWhenDeleteSendNotificationThenInvalidStatusException(
    NotificationStatus notificationStatus
  ) {
    //Given
    String sendNotificationId = "sendNotificationId";
    String fileName = "file.pdf";
    SendNotificationNoPII notification = createMockNotification(sendNotificationId, fileName, FileStatus.READY);
    notification.setStatus(notificationStatus);

    when(sendNotificationNoPIIRepositoryMock.findById(sendNotificationId)).thenReturn(
      Optional.of(notification));

    //When
    Exception exception = Assertions.assertThrows(InvalidStatusException.class, () -> sendNotificationService.deleteSendNotification(sendNotificationId));

    //Then
    Assertions.assertEquals("Cannot delete notification with status %s".formatted(notificationStatus), exception.getMessage());
  }

  private SendNotificationNoPII createMockNotification(String sendNotificationId, String fileName, FileStatus fileStatus) {
    return this.createMockNotification(sendNotificationId, fileName, fileStatus, NotificationStatus.WAITING_FILE);
  }

  private SendNotificationNoPII createMockNotification(String sendNotificationId, String fileName, FileStatus fileStatus, NotificationStatus notificationStatus) {
    SendNotificationNoPII notification = new SendNotificationNoPII();
    notification.setOrganizationId(1L);
    notification.setSendNotificationId(sendNotificationId);
    notification.setStatus(notificationStatus);
    PuRecipientNoPIIDTO recipient = new PuRecipientNoPIIDTO();
    notification.setRecipients(List.of(recipient));

    DocumentDTO documentDTO = DocumentDTO.builder()
      .fileName(fileName)
      .digest("9e9LsYp4qQ4bjyGI4Mp/jmBN2jKehKTTaonMr1AJEPU=")
      .contentType("application/pdf")
      .status(fileStatus)
      .build();

    notification.setDocuments(List.of(documentDTO));

    return notification;
  }

  @Test
  void givenExistentNotificationWhenFindSendNotificationDTOThenReturnIt(){
    // Given
    String sendNotificationId = "NOTIFICATIONID";
    SendNotificationNoPII notification = new SendNotificationNoPII();
    SendNotificationDTO expectedResult = new SendNotificationDTO();

    when(sendNotificationNoPIIRepositoryMock.findById(sendNotificationId))
        .thenReturn(Optional.of(notification));
    when(sendNotificationDTOMapperMock.mapToSendNotificationDTO(Mockito.same(notification)))
      .thenReturn(expectedResult);

    // When
    SendNotificationDTO result = sendNotificationService.findSendNotificationDTO(sendNotificationId);

    // Then
    Assertions.assertSame(expectedResult, result);
  }

  @Test
  void givenNotExistentNotificationWhenFindSendNotificationDTOThenThrowotFoundException(){
    // Given
    String sendNotificationId = "NOTIFICATIONID";

    when(sendNotificationNoPIIRepositoryMock.findById(sendNotificationId))
      .thenReturn(Optional.empty());

    // When, Then
    Assertions.assertThrows(SendNotificationNotFoundException.class, () -> sendNotificationService.findSendNotificationDTO(sendNotificationId));
  }

  @Test
  void givenExistentNotificationWhenFindSendNotificationDTOByNotificationRequestIdThenReturnIt(){
    // Given
    String notificationRequestId = "NOTIFICATION_REQUEST_ID";
    SendNotificationNoPII notification = new SendNotificationNoPII();
    SendNotificationDTO expectedResult = new SendNotificationDTO();

    when(sendNotificationNoPIIRepositoryMock.findByNotificationRequestId(notificationRequestId))
      .thenReturn(Optional.of(notification));
    when(sendNotificationDTOMapperMock.mapToSendNotificationDTO(Mockito.same(notification)))
      .thenReturn(expectedResult);

    // When
    SendNotificationDTO result = sendNotificationService.findSendNotificationDTOByNotificationRequestId(notificationRequestId);

    // Then
    Assertions.assertSame(expectedResult, result);
  }

  @Test
  void givenNotExistentNotificationWhenFindSendNotificationDTOThenThrowFoundException(){
    // Given
    String notificationRequestId = "NOTIFICATION_REQUEST_ID";

    when(sendNotificationNoPIIRepositoryMock.findByNotificationRequestId(notificationRequestId))
      .thenReturn(Optional.empty());

    // When, Then
    Assertions.assertThrows(SendNotificationNotFoundException.class, () -> sendNotificationService.findSendNotificationDTOByNotificationRequestId(notificationRequestId));
  }

  @Test
  void givenExistentNotificationWhenFindSendNotificationByNotificationRequestIdThenReturnIt(){
    // Given
    String notificationRequestId = "NOTIFICATION_REQUEST_ID";
    SendNotificationNoPII expectedResult = new SendNotificationNoPII();

    when(sendNotificationNoPIIRepositoryMock.findByNotificationRequestId(notificationRequestId))
      .thenReturn(Optional.of(expectedResult));

    // When
    SendNotificationNoPII result = sendNotificationService.findSendNotificationByNotificationRequestId(notificationRequestId);

    // Then
    Assertions.assertSame(expectedResult, result);
  }

  @Test
  void givenNotExistentNotificationWhenFindSendNotificationThenThrowFoundException(){
    // Given
    String notificationRequestId = "NOTIFICATION_REQUEST_ID";

    when(sendNotificationNoPIIRepositoryMock.findByNotificationRequestId(notificationRequestId))
      .thenReturn(Optional.empty());

    // When, Then
    Assertions.assertThrows(SendNotificationNotFoundException.class, () -> sendNotificationService.findSendNotificationByNotificationRequestId(notificationRequestId));
  }

  @Test
  void givenExistentNotificationWhenFindSendNotificationByOrgIdAndNavThenReturnIt(){
    // Given
    Long organizationId = 1L;
    String nav = "NAV";
    SendNotificationNoPII notification = new SendNotificationNoPII();
    SendNotificationDTO expectedResult = new SendNotificationDTO();

    when(sendNotificationNoPIIRepositoryMock.findByOrganizationIdAndNav(organizationId, nav))
      .thenReturn(Optional.of(notification));
    when(sendNotificationDTOMapperMock.mapToSendNotificationDTO(Mockito.same(notification)))
      .thenReturn(expectedResult);

    // When
    SendNotificationDTO result = sendNotificationService.findSendNotificationByOrgIdAndNav(organizationId, nav);

    // Then
    Assertions.assertSame(expectedResult, result);
  }

  @Test
  void givenNotExistentNotificationWhenFindSendNotificationByOrgIdAndNavThenThrowNotFoundException(){
    // Given
    Long organizationId = 1L;
    String nav = "NAV";

    when(sendNotificationNoPIIRepositoryMock.findByOrganizationIdAndNav(organizationId, nav))
      .thenReturn(Optional.empty());

    // When, Then
    Assertions.assertThrows(SendNotificationNotFoundException.class, () ->
      sendNotificationService.findSendNotificationByOrgIdAndNav(organizationId, nav));
  }

  @Test
  void whenUpdateNotificationStatus_thenInvokeRepositoryAndReturnResult() {
    // Given
    String requestId = "REQUESTID";
    NotificationStatus status = NotificationStatus.REFUSED;
    UpdateResult expectedResult = UpdateResult.acknowledged(1, 1L, null);

    when(sendNotificationNoPIIRepositoryMock.updateNotificationStatus(requestId, status))
      .thenReturn(expectedResult);

    // When
    UpdateResult result = sendNotificationService.updateNotificationStatus(requestId, status);

    // Then
    Assertions.assertNotNull(result);
    Assertions.assertTrue(result.wasAcknowledged());
    Assertions.assertEquals(1, result.getMatchedCount());
    Assertions.assertEquals(1, result.getModifiedCount());
    Assertions.assertSame(expectedResult, result);

    verify(sendNotificationNoPIIRepositoryMock).updateNotificationStatus(requestId, status);
  }

  @Test
  void givenNewFileWhenDownloadSendLegalFactThenSaveFileAndInvokeRepository() {
    // Given
    String notificationId = "123";
    LegalFactCategoryDTO category = LegalFactCategoryDTO.SENDER_ACK;
    String fileName = "test.pdf";
    String expectedUrl = "test.pdf";
    OffsetDateTime now = OffsetDateTime.of(2026,7,1,12,0,0,0,ZoneOffset.UTC);
    String accessToken = "accessToken";
    byte[] fileContent = "TEST FILE HASH P4PA SEND".getBytes();

    SendNotificationNoPII notification = new SendNotificationNoPII();
    notification.setSendNotificationId(notificationId);
    notification.setOrganizationId(1L);
    notification.setOrgSubUnitCode("SUB01");
    notification.setIun("IUN");
    notification.setLegalFacts(new ArrayList<>());

    try(MockedStatic<OffsetDateTime> offsetDateTimeMock = Mockito.mockStatic(OffsetDateTime.class)) {
      when(sendServiceMock.downloadLegalFact(notification.getIun(), fileName, notification.getOrganizationId(), notification.getOrgSubUnitCode(), accessToken))
        .thenReturn(fileContent);
      when(fileStorerServiceMock.saveToSharedFolder(1L, notificationId, fileContent, fileName))
        .thenReturn(expectedUrl);
      offsetDateTimeMock.when(()->OffsetDateTime.now(Constants.ZONEID)).thenReturn(now);

      // When
      Assertions.assertDoesNotThrow(() ->
        sendNotificationService.downloadSendLegalFact(notification, category, fileName, accessToken)
      );

      // Then
      verify(sendNotificationNoPIIRepositoryMock).addLegalFact(eq(notificationId), argThat(fact ->
        fact.getFileName().equals(fileName) &&
          fact.getUrl().equals(expectedUrl) &&
          fact.getCategory().equals(category)
      ));
    }
  }

  @Test
  void givenNewFileWhenDownloadSendLegalFactWithoutLegalFactThenSaveFileAndInvokeRepository() {
    // Given
    String notificationId = "123";
    LegalFactCategoryDTO category = LegalFactCategoryDTO.SENDER_ACK;
    String fileName = "test.pdf";
    String expectedUrl = "test.pdf";
    OffsetDateTime now = OffsetDateTime.of(2026,7,1,12,0,0,0,ZoneOffset.UTC);
    String accessToken = "accessToken";
    byte[] fileContent = "TEST FILE HASH P4PA SEND".getBytes();

    SendNotificationNoPII notification = new SendNotificationNoPII();
    notification.setSendNotificationId(notificationId);
    notification.setOrganizationId(1L);
    notification.setOrgSubUnitCode("SUB01");
    notification.setIun("IUN");

    try(MockedStatic<OffsetDateTime> offsetDateTimeMock = Mockito.mockStatic(OffsetDateTime.class)) {
      when(sendServiceMock.downloadLegalFact(notification.getIun(), fileName, notification.getOrganizationId(), notification.getOrgSubUnitCode(), accessToken))
        .thenReturn(fileContent);
      when(fileStorerServiceMock.saveToSharedFolder(1L, notificationId, fileContent, fileName))
        .thenReturn(expectedUrl);
      offsetDateTimeMock.when(()->OffsetDateTime.now(Constants.ZONEID)).thenReturn(now);

      // When
      Assertions.assertDoesNotThrow(() ->
        sendNotificationService.downloadSendLegalFact(notification, category, fileName, accessToken)
      );

      // Then
      verify(sendNotificationNoPIIRepositoryMock).addLegalFact(eq(notificationId), argThat(fact ->
        fact.getFileName().equals(fileName) &&
          fact.getUrl().equals(expectedUrl) &&
          fact.getCategory().equals(category) &&
          now.equals(fact.getDownloadDate())
      ));
    }
  }

  @Test
  void givenExistingCategoryFileWhenDownloadSendLegalFactThenThrowFileAlreadyExistsException() {
    // Given
    String fileName = "file.pdf";
    LegalFactCategoryDTO category = LegalFactCategoryDTO.SENDER_ACK;
    String accessToken = "accessToken";

    LegalFactDTO existingFact = LegalFactDTO.builder()
      .category(category)
      .fileName(fileName)
      .build();
    SendNotificationNoPII notification = new SendNotificationNoPII();
    notification.setLegalFacts(List.of(existingFact));

    // When & Then
    FileAlreadyExistsException exception = Assertions.assertThrows(FileAlreadyExistsException.class, () ->
      sendNotificationService.downloadSendLegalFact(notification, category, fileName, accessToken)
    );

    Assertions.assertEquals("LEGAL_FACT_ALREADY_EXISTS", exception.getCode());

    Mockito.verifyNoInteractions(fileStorerServiceMock);
    verify(sendNotificationNoPIIRepositoryMock, never()).addLegalFact(any(), any());
  }

  @Test
  void givenSendNotificationIdWhenGetLegalFactsThenOk() {
    // Given
    String notificationId = "123";

    SendNotificationNoPII notification = new SendNotificationNoPII();
    notification.setSendNotificationId(notificationId);
    notification.setOrganizationId(1L);
    notification.setLegalFacts(List.of(LegalFactDTO.builder()
      .fileName("FILENAME")
      .url("URL")
      .category(LegalFactCategoryDTO.SENDER_ACK)
      .build()));

    when(sendNotificationNoPIIRepositoryMock.findById(notificationId)).thenReturn(Optional.of(notification));

    List<LegalFactDTO> response = sendNotificationService.getLegalFacts(notificationId);

    // When
    Assertions.assertNotNull(response);
    Assertions.assertEquals(notification.getLegalFacts(), response);
  }

  @Test
  void givenNullLegalFactWhenGetLegalFactsThenDoNotThrow() {
    // Given
    String notificationId = "123";

    SendNotificationNoPII notification = new SendNotificationNoPII();
    notification.setSendNotificationId(notificationId);
    notification.setOrganizationId(1L);

    when(sendNotificationNoPIIRepositoryMock.findById(notificationId)).thenReturn(Optional.of(notification));

    // When
    Assertions.assertDoesNotThrow(() -> sendNotificationService.getLegalFacts(notificationId));
  }

  @Test
  void whenFindSendNotificationThenOk() {
    String sendNotificationId = "123";
    SendNotificationNoPII expectedResult = new SendNotificationNoPII();
    expectedResult.setSendNotificationId(sendNotificationId);

    when(sendNotificationNoPIIRepositoryMock.findById(sendNotificationId)).thenReturn(Optional.of(expectedResult));

    SendNotificationNoPII result = sendNotificationService.findSendNotification(sendNotificationId);

    Assertions.assertEquals(expectedResult, result);
  }

  @Test
  void givenNoNotificationWhenFindSendNotificationThen() {
    String sendNotificationId = "123";

    when(sendNotificationNoPIIRepositoryMock.findById(sendNotificationId)).thenReturn(Optional.empty());

    SendNotificationNotFoundException sendNotificationNotFoundException = Assertions.assertThrows(SendNotificationNotFoundException.class, () -> sendNotificationService.findSendNotification(sendNotificationId));

    Assertions.assertEquals(ErrorCodeConstants.ERROR_CODE_NOTIFICATION_NOT_FOUND, sendNotificationNotFoundException.getCode());
  }

  @Test
  void whenGetSendNotificationsThenOk() {
    // Given
    String fiscalCode = "fiscalCode";
    byte[] fiscalCodeHash = fiscalCode.getBytes();
    SendNotificationRowFiltersDTO filters = podamFactory.manufacturePojo(SendNotificationRowFiltersDTO.class);
    Pageable pageable = PageRequest.of(0, 10);
    Campaign campaign1 = podamFactory.manufacturePojo(Campaign.class);
    Campaign campaign2 = podamFactory.manufacturePojo(Campaign.class);
    Map<String,Campaign> campaignMap = Map.of(campaign1.getCampaignId(), campaign1, campaign2.getCampaignId(), campaign2);
    SendNotificationNoPII notification1 = podamFactory.manufacturePojo(SendNotificationNoPII.class);
    notification1.setCampaignId(campaign1.getCampaignId());
    SendNotificationNoPII notification2 = podamFactory.manufacturePojo(SendNotificationNoPII.class);
    notification2.setCampaignId(campaign1.getCampaignId());
    SendNotificationNoPII notification3 = podamFactory.manufacturePojo(SendNotificationNoPII.class);
    notification3.setCampaignId(campaign2.getCampaignId());
    Page<SendNotificationNoPII> notificationsPage = new PageImpl<>(List.of(notification1, notification2, notification3), pageable, 3L);
    PagedSendNotificationAndCampaignViewDTO expectedResult = podamFactory.manufacturePojo(PagedSendNotificationAndCampaignViewDTO.class);

    when(dataCipherServiceMock.hash(fiscalCode)).thenReturn(fiscalCodeHash);
    when(sendNotificationNoPIIRepositoryMock.findOrganizationSendNotificationsByFilters(filters, pageable)).thenReturn(notificationsPage);
    when(campaignRepositoryMock.findAllById(campaignMap.keySet())).thenReturn(List.of(campaign1, campaign2));
    when(pagedSendNotificationAndCampaignViewDTOMapperMock.map(notificationsPage, campaignMap)).thenReturn(expectedResult);

    // When
    PagedSendNotificationAndCampaignViewDTO result = sendNotificationService.getSendNotifications(filters, fiscalCode, pageable);

    // Then
    Assertions.assertSame(expectedResult, result);
    Assertions.assertArrayEquals(fiscalCodeHash, filters.getFiscalCodeHash());
  }

  @Test
  void givenMissingCampaignWhenGetSendNotificationsThenOk() {
    // Given
    SendNotificationRowFiltersDTO filters = podamFactory.manufacturePojo(SendNotificationRowFiltersDTO.class);
    filters.setFiscalCodeHash(null);
    Pageable pageable = PageRequest.of(0, 10);
    SendNotificationNoPII notification = podamFactory.manufacturePojo(SendNotificationNoPII.class);
    Page<SendNotificationNoPII> notificationsPage = new PageImpl<>(List.of(notification), pageable, 1L);
    PagedSendNotificationAndCampaignViewDTO expectedResult = podamFactory.manufacturePojo(PagedSendNotificationAndCampaignViewDTO.class);

    when(sendNotificationNoPIIRepositoryMock.findOrganizationSendNotificationsByFilters(filters, pageable)).thenReturn(notificationsPage);
    when(campaignRepositoryMock.findAllById(Set.of(notification.getCampaignId()))).thenReturn(List.of());
    when(pagedSendNotificationAndCampaignViewDTOMapperMock.map(notificationsPage, Map.of())).thenReturn(expectedResult);

    // When
    PagedSendNotificationAndCampaignViewDTO result = sendNotificationService.getSendNotifications(filters, null, pageable);

    // Then
    Assertions.assertSame(expectedResult, result);
    Assertions.assertNull(filters.getFiscalCodeHash());
  }

  @Test
  void givenEmptyPageWhenGetSendNotificationsThenNoCampaignSearch() {
    // Given
    SendNotificationRowFiltersDTO filters = podamFactory.manufacturePojo(SendNotificationRowFiltersDTO.class);
    filters.setFiscalCodeHash(null);
    Pageable pageable = PageRequest.of(0, 10);
    Page<SendNotificationNoPII> notificationsPage = new PageImpl<>(List.of(), pageable, 0L);
    PagedSendNotificationAndCampaignViewDTO expectedResult = podamFactory.manufacturePojo(PagedSendNotificationAndCampaignViewDTO.class);

    when(sendNotificationNoPIIRepositoryMock.findOrganizationSendNotificationsByFilters(filters, pageable)).thenReturn(notificationsPage);
    when(pagedSendNotificationAndCampaignViewDTOMapperMock.map(notificationsPage, Map.of())).thenReturn(expectedResult);

    // When
    PagedSendNotificationAndCampaignViewDTO result = sendNotificationService.getSendNotifications(filters, null, pageable);

    // Then
    Assertions.assertSame(expectedResult, result);
    Assertions.assertNull(filters.getFiscalCodeHash());
  }

  @Test
  void givenNoSendApiKeyWhenCreateSendNotificationThenThrowNotFoundException() {
    // Given
    CreateNotificationRequest request = new CreateNotificationRequest();
    request.setOrganizationId(1L);
    request.setTaxonomyCode("0101");
    request.setSubUnitCode("subUnitCode");
    String accessToken = "accessToken";
    Organization org = new Organization();
    OrgSubUnit subUnit = new OrgSubUnit();

    when(organizationServiceMock.getOrganization(request.getOrganizationId(), accessToken))
      .thenReturn(org);
    doNothing().when(taxonomyValidatorServiceMock)
      .validateTaxonomyCode(org, request.getTaxonomyCode(), accessToken);
    when(orgSubUnitServiceMock.getOrgSubUnitById(request.getOrganizationId(), request.getSubUnitCode(), accessToken))
      .thenReturn(subUnit);
    when(organizationServiceMock.getOrganizationApiKeys(request.getOrganizationId(), request.getSubUnitCode(), accessToken))
      .thenReturn(List.of(new OrganizationApiKey(OrganizationApiKeyType.IO, true)));

    // When
    NotFoundException exception = Assertions.assertThrows(NotFoundException.class, () ->
      sendNotificationService.createSendNotification(request, accessToken)
    );

    // Then
    Assertions.assertEquals(ErrorCodeConstants.ERROR_CODE_SEND_API_KEY_NOT_FOUND, exception.getCode());
  }
}
