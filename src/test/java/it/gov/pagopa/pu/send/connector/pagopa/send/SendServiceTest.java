package it.gov.pagopa.pu.send.connector.pagopa.send;

import it.gov.pagopa.pu.organization.dto.generated.OrganizationApiKeys;
import it.gov.pagopa.pu.send.connector.organization.service.OrganizationService;
import it.gov.pagopa.pu.send.connector.pagopa.send.client.SendClient;
import it.gov.pagopa.pu.send.connector.pagopa.send.client.SendLegalFactDownloadClient;
import it.gov.pagopa.pu.send.connector.pdndservices.PdndService;
import it.gov.pagopa.pu.send.exception.common.NotFoundException;
import it.gov.pagopa.pu.send.utils.ErrorCodeConstants;
import it.gov.pagopa.send.dto.generated.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SendServiceTest {

  @Mock
  private SendClient sendClientMock;
  @Mock
  private SendLegalFactDownloadClient sendLegalFactDownloadClientMock;
  @Mock
  private PdndService pdndServiceMock;
  @Mock
  private OrganizationService organizationServiceMock;

  private SendService service;

  private final String accessToken = "ACCESSTOKEN";
  private final String voucherToken = "VOUCHERTOKEN";
  private final String subUnitCode = "subUnitCode";

  @BeforeEach
  void init() {
    service = new SendServiceImpl(
      sendClientMock,
      sendLegalFactDownloadClientMock,
      organizationServiceMock,
      pdndServiceMock);
  }

  @AfterEach
  void verifyNoMoreInteractions() {
    Mockito.verifyNoMoreInteractions(
      sendClientMock,
      sendLegalFactDownloadClientMock,
      organizationServiceMock,
      pdndServiceMock);
  }

  @Test
  void whenPreloadFilesThenInvokeClient() {
    // Given
    long organizationId = 123L;
    OrganizationApiKeys organizationApiKeys = new OrganizationApiKeys();
    organizationApiKeys.setApiKey("apiKey");

    List<PreLoadRequestDTO> request = List.of();
    List<PreLoadResponseDTO> expectedResult = List.of();

    when(organizationServiceMock.getOrganizationApiKey(organizationId, subUnitCode, accessToken))
        .thenReturn(organizationApiKeys);
    when(pdndServiceMock.resolvePdndAccessToken(organizationId, subUnitCode, accessToken)).thenReturn(voucherToken);
    when(sendClientMock.preloadFiles(Mockito.same(request), Mockito.same(organizationApiKeys.getApiKey()), Mockito.same(voucherToken)))
      .thenReturn(expectedResult);

    // When
    List<PreLoadResponseDTO> result = service.preloadFiles(request, organizationId, subUnitCode, accessToken);

    // Then
    Assertions.assertSame(expectedResult, result);
  }

  @Test
  void whenDeliveryNotificationThenInvokeClient() {
    // Given
    long organizationId = 123L;
    OrganizationApiKeys organizationApiKeys = new OrganizationApiKeys();
    organizationApiKeys.setApiKey("apiKey");

    NewNotificationRequestV25DTO request = new NewNotificationRequestV25DTO();
    NewNotificationResponseDTO expectedResult = new NewNotificationResponseDTO();

    when(organizationServiceMock.getOrganizationApiKey(organizationId, subUnitCode, accessToken))
      .thenReturn(organizationApiKeys);
    when(pdndServiceMock.resolvePdndAccessToken(organizationId, subUnitCode, accessToken)).thenReturn(voucherToken);
    when(sendClientMock.deliveryNotification(Mockito.same(request), Mockito.same(organizationApiKeys.getApiKey()), Mockito.same(voucherToken)))
      .thenReturn(expectedResult);

    // When
    NewNotificationResponseDTO result = service.deliveryNotification(request, organizationId, subUnitCode, accessToken);

    // Then
    Assertions.assertSame(expectedResult, result);
  }

  @Test
  void whenNotificationStatusThenInvokeClient() {
    // Given
    long organizationId = 123L;
    OrganizationApiKeys organizationApiKeys = new OrganizationApiKeys();
    organizationApiKeys.setApiKey("apiKey");

    String notificationRequestId = "NOTIFICATION_ID";
    NewNotificationRequestStatusResponseV25DTO expectedResult = new NewNotificationRequestStatusResponseV25DTO();

    when(organizationServiceMock.getOrganizationApiKey(organizationId, subUnitCode, accessToken))
      .thenReturn(organizationApiKeys);
    when(pdndServiceMock.resolvePdndAccessToken(organizationId, subUnitCode, accessToken)).thenReturn(voucherToken);
    when(sendClientMock.notificationStatus(Mockito.same(notificationRequestId), Mockito.same(organizationApiKeys.getApiKey()), Mockito.same(voucherToken)))
      .thenReturn(expectedResult);

    // When
    NewNotificationRequestStatusResponseV25DTO result = service.notificationStatus(notificationRequestId, organizationId, subUnitCode, accessToken);

    // Then
    Assertions.assertSame(expectedResult, result);
  }

  @Test
  void whenRetrieveNotificationPriceThenInvokeClient() {
    // Given
    long organizationId = 123L;
    OrganizationApiKeys organizationApiKeys = new OrganizationApiKeys();
    organizationApiKeys.setApiKey("apiKey");

    String paTaxId = "PA_TAX_ID";
    String nav = "NAV";
    NotificationPriceResponseV23DTO expectedResult = new NotificationPriceResponseV23DTO();

    when(organizationServiceMock.getOrganizationApiKey(organizationId, subUnitCode, accessToken))
      .thenReturn(organizationApiKeys);
    when(pdndServiceMock.resolvePdndAccessToken(organizationId, subUnitCode, accessToken)).thenReturn(voucherToken);
    when(sendClientMock.retrieveNotificationPrice(Mockito.same(paTaxId), Mockito.same(nav), Mockito.same(organizationApiKeys.getApiKey()), Mockito.same(voucherToken)))
      .thenReturn(expectedResult);

    // When
    NotificationPriceResponseV23DTO result = service.retrieveNotificationPrice(paTaxId, nav, organizationId, subUnitCode, accessToken);

    // Then
    Assertions.assertSame(expectedResult, result);
  }

  @Test
  void whenGetLegalFactsThenInvokeClient() {
    // Given
    long organizationId = 123L;
    OrganizationApiKeys organizationApiKeys = new OrganizationApiKeys();
    organizationApiKeys.setApiKey("apiKey");

    String sendNotificationId = "SEND_NOTIFICATION_ID";
    List<LegalFactListElementV20DTO>  expectedResult = new ArrayList<>();

    when(organizationServiceMock.getOrganizationApiKey(organizationId, subUnitCode, accessToken))
      .thenReturn(organizationApiKeys);
    when(pdndServiceMock.resolvePdndAccessToken(organizationId, subUnitCode, accessToken)).thenReturn(voucherToken);
    when(sendClientMock.getLegalFacts(Mockito.same(sendNotificationId), Mockito.same(organizationApiKeys.getApiKey()), Mockito.same(voucherToken)))
      .thenReturn(expectedResult);

    // When
    List<LegalFactListElementV20DTO> result = service.getLegalFacts(sendNotificationId, organizationId, subUnitCode, accessToken);

    // Then
    Assertions.assertSame(expectedResult, result);
  }

  @Test
  void whenGetLegalFactDownloadMetadataThenInvokeClient() {
    // Given
    long organizationId = 123L;
    OrganizationApiKeys organizationApiKeys = new OrganizationApiKeys();
    organizationApiKeys.setApiKey("apiKey");

    String iun = "IUN";
    String legalFactId = "LEGAL_FACT_ID";
    LegalFactDownloadMetadataResponseDTO expectedResult = new LegalFactDownloadMetadataResponseDTO();

    when(organizationServiceMock.getOrganizationApiKey(organizationId, subUnitCode, accessToken))
      .thenReturn(organizationApiKeys);
    when(pdndServiceMock.resolvePdndAccessToken(organizationId, subUnitCode, accessToken)).thenReturn(voucherToken);
    when(sendClientMock.getLegalFactDownloadMetadata(Mockito.same(iun), Mockito.same(legalFactId), Mockito.same(organizationApiKeys.getApiKey()), Mockito.same(voucherToken)))
      .thenReturn(expectedResult);

    // When
    LegalFactDownloadMetadataResponseDTO actualResult = service.getLegalFactDownloadMetadata(iun, legalFactId, organizationId, subUnitCode, accessToken);

    // Then
    Assertions.assertSame(expectedResult, actualResult);
  }

  @Test
  void givenMissingApiKeyWhenPreloadFilesThenThrowNotFoundException() {
    // Given
    long organizationId = 123L;

    when(organizationServiceMock.getOrganizationApiKey(organizationId, subUnitCode, accessToken))
      .thenReturn(null);

    // When
    NotFoundException result = Assertions.assertThrows(NotFoundException.class,
      () -> service.preloadFiles(List.of(), organizationId, subUnitCode, accessToken));

    // Then
    Assertions.assertEquals(ErrorCodeConstants.ERROR_CODE_SEND_API_KEY_NOT_FOUND, result.getCode());
  }

  @Test
  void whenDownloadLegalFactThenInvokeClient() {
    // Given
    String iun = "IUN";
    String legalFactId = "LEGAL_FACT_ID";
    long organizationId = 123L;
    OrganizationApiKeys organizationApiKeys = new OrganizationApiKeys();
    organizationApiKeys.setApiKey("apiKey");

    LegalFactDownloadMetadataResponseDTO legalFactDownloadMetadataDTO = new LegalFactDownloadMetadataResponseDTO();
    legalFactDownloadMetadataDTO.setUrl("https://example.com/legalfact.pdf");
    byte[] expectedResult = new byte[]{1, 2, 3};

    when(organizationServiceMock.getOrganizationApiKey(organizationId, subUnitCode, accessToken))
      .thenReturn(organizationApiKeys);
    when(pdndServiceMock.resolvePdndAccessToken(organizationId, subUnitCode, accessToken)).thenReturn(voucherToken);
    when(sendClientMock.getLegalFactDownloadMetadata(Mockito.same(iun), Mockito.same(legalFactId), Mockito.same(organizationApiKeys.getApiKey()), Mockito.same(voucherToken)))
      .thenReturn(legalFactDownloadMetadataDTO);
    when(sendLegalFactDownloadClientMock.downloadLegalFact(Mockito.same(legalFactDownloadMetadataDTO)))
      .thenReturn(expectedResult);

    // When
    byte[] actualResult = service.downloadLegalFact(iun, legalFactId, organizationId, subUnitCode, accessToken);

    // Then
    Assertions.assertSame(expectedResult, actualResult);
  }

  @Test
  void givenNoMetadataUrlWhenDownloadLegalFactThenNotFoundException() {
    // Given
    String iun = "IUN";
    String legalFactId = "LEGAL_FACT_ID";
    long organizationId = 123L;
    OrganizationApiKeys organizationApiKeys = new OrganizationApiKeys();
    organizationApiKeys.setApiKey("apiKey");

    LegalFactDownloadMetadataResponseDTO legalFactDownloadMetadataDTO = new LegalFactDownloadMetadataResponseDTO();

    when(organizationServiceMock.getOrganizationApiKey(organizationId, subUnitCode, accessToken))
      .thenReturn(organizationApiKeys);
    when(pdndServiceMock.resolvePdndAccessToken(organizationId, subUnitCode, accessToken)).thenReturn(voucherToken);
    when(sendClientMock.getLegalFactDownloadMetadata(Mockito.same(iun), Mockito.same(legalFactId), Mockito.same(organizationApiKeys.getApiKey()), Mockito.same(voucherToken)))
      .thenReturn(legalFactDownloadMetadataDTO);

    // When
    NotFoundException notFoundException = Assertions.assertThrows(NotFoundException.class, () -> service.downloadLegalFact(iun, legalFactId, organizationId, subUnitCode, accessToken));

    // Then
    Assertions.assertEquals(ErrorCodeConstants.ERROR_CODE_LEGAL_FACT_URL_NOT_FOUND, notFoundException.getCode());
  }

}
