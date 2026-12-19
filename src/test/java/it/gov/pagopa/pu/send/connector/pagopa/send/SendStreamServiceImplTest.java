package it.gov.pagopa.pu.send.connector.pagopa.send;

import it.gov.pagopa.pu.organization.dto.generated.Organization;
import it.gov.pagopa.pu.organization.dto.generated.OrganizationApiKeys;
import it.gov.pagopa.pu.send.connector.organization.service.OrganizationService;
import it.gov.pagopa.pu.send.connector.pagopa.send.client.SendClient;
import it.gov.pagopa.pu.send.connector.pdndservices.PdndService;
import it.gov.pagopa.pu.send.exception.common.NotFoundException;
import it.gov.pagopa.pu.send.utils.ErrorCodeConstants;
import it.gov.pagopa.send.dto.generated.ProgressResponseElementV28DTO;
import it.gov.pagopa.send.dto.generated.StreamCreationRequestV28DTO;
import it.gov.pagopa.send.dto.generated.StreamListElementDTO;
import it.gov.pagopa.send.dto.generated.StreamMetadataResponseV28DTO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SendStreamServiceImplTest {

  @Mock
  private SendClient clientMock;
  @Mock
  private PdndService pdndServiceMock;
  @Mock
  private OrganizationService organizationServiceMock;

  private SendStreamService service;

  private final String accessToken = "ACCESSTOKEN";
  private final String voucherToken = "VOUCHERTOKEN";
  private final String subUnitCode = "subUnitCode";

  @BeforeEach
  void init() {
    service = new SendStreamServiceImpl(clientMock, organizationServiceMock, pdndServiceMock);
  }

  @AfterEach
  void verifyNoMoreInteractions() {
    Mockito.verifyNoMoreInteractions(clientMock, organizationServiceMock, pdndServiceMock);
  }

  @Test
  void whenCreateStreamThenInvokeClient() {
    // Given
    long organizationId = 123L;
    OrganizationApiKeys organizationApiKeys = new OrganizationApiKeys();
    organizationApiKeys.setApiKey("apiKey");

    Organization organization = new Organization();
    organization.setOrganizationId(organizationId);

    StreamCreationRequestV28DTO request = new StreamCreationRequestV28DTO();
    StreamMetadataResponseV28DTO expectedResult = new StreamMetadataResponseV28DTO();

    when(organizationServiceMock.getOrganizationApiKey(organizationId, subUnitCode, accessToken))
      .thenReturn(organizationApiKeys);
    when(pdndServiceMock.resolvePdndAccessToken(organizationId, subUnitCode, accessToken)).thenReturn(voucherToken);
    when(clientMock.createStream(request, organizationApiKeys.getApiKey(), voucherToken)).thenReturn(expectedResult);

    //When
    StreamMetadataResponseV28DTO result = service.createStream(request, organizationId, subUnitCode, accessToken);

    //Then
    assertSame(expectedResult, result);
  }

  @Test
  void whenGetStreamsThenInvokeClient() {
    // Given
    long organizationId = 123L;
    OrganizationApiKeys organizationApiKeys = new OrganizationApiKeys();
    organizationApiKeys.setApiKey("apiKey");

    List<StreamListElementDTO> expectedResult = List.of();

    when(organizationServiceMock.getOrganizationApiKey(organizationId, subUnitCode, accessToken))
      .thenReturn(organizationApiKeys);
    when(pdndServiceMock.resolvePdndAccessToken(organizationId, subUnitCode, accessToken)).thenReturn(voucherToken);
    when(clientMock.getStreams(organizationApiKeys.getApiKey(), voucherToken)).thenReturn(expectedResult);

    //When
    List<StreamListElementDTO> result = service.getStreams(organizationId, subUnitCode, accessToken);

    //Then
    assertSame(expectedResult, result);
  }

  @Test
  void whenGetStreamEventsThenInvokeClient() {
    // Given
    long organizationId = 123L;
    OrganizationApiKeys organizationApiKeys = new OrganizationApiKeys();
    organizationApiKeys.setApiKey("apiKey");

    String streamId = "streamId";

    List<ProgressResponseElementV28DTO> expectedResult = List.of();

    when(organizationServiceMock.getOrganizationApiKey(organizationId, subUnitCode, accessToken))
      .thenReturn(organizationApiKeys);
    when(pdndServiceMock.resolvePdndAccessToken(organizationId, subUnitCode, accessToken)).thenReturn(voucherToken);
    when(clientMock.getStreamEvents(streamId, null, organizationApiKeys.getApiKey(), voucherToken))
      .thenReturn(expectedResult);

    //When
    List<ProgressResponseElementV28DTO> result = service.getStreamEvents(streamId, null,organizationId, subUnitCode, accessToken);

    //Then
    assertSame(expectedResult, result);
  }

  @Test
  void givenMissingApiKeyWhenGetStreamsThenThrowNotFoundException() {
    // Given
    long organizationId = 123L;

    when(organizationServiceMock.getOrganizationApiKey(organizationId, subUnitCode, accessToken))
      .thenReturn(null);

    // When
    NotFoundException result = assertThrows(NotFoundException.class,
      () -> service.getStreams(organizationId, subUnitCode, accessToken));

    // Then
    assertEquals(ErrorCodeConstants.ERROR_CODE_SEND_API_KEY_NOT_FOUND, result.getCode());
  }

}
