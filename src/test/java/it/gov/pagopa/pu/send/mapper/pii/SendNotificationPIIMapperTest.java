package it.gov.pagopa.pu.send.mapper.pii;

import it.gov.pagopa.pu.common.pii.citizen.service.DataCipherService;
import it.gov.pagopa.pu.common.pii.mapper.BasePIIMapperTest;
import it.gov.pagopa.pu.send.dto.PuRecipient;
import it.gov.pagopa.pu.send.dto.PuRecipientNoPIIDTO;
import it.gov.pagopa.pu.send.dto.SendNotification;
import it.gov.pagopa.pu.send.dto.generated.LegalFactDTO;
import it.gov.pagopa.pu.send.dto.pii.SendNotificationPIIDTO;
import it.gov.pagopa.pu.send.enums.NotificationStatus;
import it.gov.pagopa.pu.send.model.SendNotificationNoPII;
import it.gov.pagopa.pu.send.model.SendTaxonomy;
import it.gov.pagopa.pu.send.service.SendTaxonomyService;
import it.gov.pagopa.pu.send.utils.TestUtils;
import it.gov.pagopa.send.dto.generated.LegalFactCategoryDTO;
import it.gov.pagopa.send.dto.generated.NotificationFeePolicyDTO;
import it.gov.pagopa.send.dto.generated.SentNotificationV25DTO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static it.gov.pagopa.pu.send.utils.faker.DocumentFaker.buildDocumentDTO;
import static it.gov.pagopa.pu.send.utils.faker.PuPaymentFaker.buildPuPayment;
import static it.gov.pagopa.pu.send.utils.faker.PuRecipientFaker.buildPuRecipient;
import static it.gov.pagopa.pu.send.utils.faker.SendNotificationFaker.buildSendNotification;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SendNotificationPIIMapperTest extends BasePIIMapperTest<SendNotification, SendNotificationNoPII, SendNotificationPIIDTO> {

  @Mock
  private DataCipherService dataCipherServiceMock;
  @Mock
  private SendTaxonomyService sendTaxonomyServiceMock;

  private SendNotificationPIIMapper mapper;

  @BeforeEach
  void setUp() {
    mapper = new SendNotificationPIIMapper(personalDataServiceMock, dataCipherServiceMock, sendTaxonomyServiceMock);
  }

  @AfterEach
  void verifyNoMoreInteractions(){
    Mockito.verifyNoMoreInteractions(dataCipherServiceMock, sendTaxonomyServiceMock);
  }

  @Override
  public SendNotificationPIIMapper getMapper() {
    return mapper;
  }

  @Test
  void givenNoPIIWhenMapThenVerify() {
    // Given
    long personalDataId = 1L;
    SendNotificationNoPII noPii = getNoPII(personalDataId);

    SendNotificationPIIDTO piiDto = new SendNotificationPIIDTO();
    List<PuRecipient> puRecipients = List.of(buildPuRecipient());
    piiDto.setPuRecipients(puRecipients);
    SendTaxonomy sendTaxonomy = new SendTaxonomy();
    sendTaxonomy.setTaxonomyCode(noPii.getTaxonomyCode());
    sendTaxonomy.setServiceTypeDescription("TAXONOMY_DESCRIPTION");

    when(personalDataServiceMock.get(personalDataId, SendNotificationPIIDTO.class)).thenReturn(piiDto);
    when(sendTaxonomyServiceMock.findByTaxonomyCode(noPii.getTaxonomyCode())).thenReturn(sendTaxonomy);

    // When
    SendNotification result = mapper.map(noPii);

    // Then
    TestUtils.checkNotNullFields(result);
    assertNotNull(result);
    assertEquals(noPii.getSendNotificationId(), result.getSendNotificationId());
    assertEquals(noPii.getOrganizationId(), result.getOrganizationId());
    assertEquals(noPii.getPaProtocolNumber(), result.getPaProtocolNumber());
    assertEquals(piiDto.getPuRecipients(), result.getPuRecipients());
    assertEquals(noPii.getDocuments(), result.getDocuments());
    assertEquals(noPii.getStatus(), result.getStatus());
    assertEquals(noPii.getNotificationRequestId(), result.getNotificationRequestId());
    assertEquals(noPii.getIun(), result.getIun());
    assertEquals(noPii.getNotificationFeePolicy(), result.getNotificationFeePolicy());
    assertEquals(noPii.getPhysicalCommunicationType(), result.getPhysicalCommunicationType());
    assertEquals(noPii.getSubject(), result.getSubject());
    assertEquals(noPii.getSenderDenomination(), result.getSenderDenomination());
    assertEquals(noPii.getSenderTaxId(), result.getSenderTaxId());
    assertEquals(noPii.getAmountCents(), result.getAmountCents());
    assertEquals(noPii.getPaymentExpirationDate(), result.getPaymentExpirationDate());
    assertEquals(noPii.getTaxonomyCode(), result.getTaxonomyCode());
    assertEquals(noPii.getPaFeeCents(), result.getPaFeeCents());
    assertEquals(noPii.getVat(), result.getVat());
    assertEquals(noPii.getPagoPaIntMode(), result.getPagoPaIntMode());
    assertSame(noPii.getCampaignId(), result.getCampaignId());
    assertSame(noPii.getExternalCampaignId(), result.getExternalCampaignId());
    assertSame(noPii.getOrgSubUnitCode(), result.getOrgSubUnitCode());
    assertSame(noPii, result.getNoPII());
  }

  @Test
  void givenFullDTOWhenExtractNoPiiEntityThenVerify() {
    SendNotification sendNotification = getFullDTO();
    sendNotification.setPagoPaIntMode("SYNC");
    byte[] expectedHash = "BNRMHL75C06G702B".getBytes();

    when(dataCipherServiceMock.hash(Mockito.anyString()))
      .thenReturn(expectedHash);

    SendNotificationNoPII result = mapper.extractNoPiiEntity(sendNotification);

    TestUtils.checkNotNullFields(result, "personalDataId", "creationDate", "updateDate", "updateOperatorExternalId", "updateTraceId", "lastEventOfInterest", "history", "errors");
    assertNotNull(result);
    assertEquals(sendNotification.getSendNotificationId(), result.getSendNotificationId());
    assertEquals(sendNotification.getSubject(), result.getSubject());
    assertEquals(sendNotification.getExternalCampaignId(), result.getExternalCampaignId());
    assertEquals(expectedHash, result.getRecipients().getFirst().getFiscalCodeHash());
    assertEquals(sendNotification.getPuRecipients().getFirst().getPuPayments(), result.getRecipients().getFirst().getPuPayments());
  }

  @Test
  void givenFullDTOWhenExtractPiiEntityThenVerify() {
    SendNotification sendNotification = getFullDTO();

    SendNotificationPIIDTO result = mapper.extractPiiDto(sendNotification);

    TestUtils.checkNotNullFields(result);
    assertNotNull(result);
    Assertions.assertEquals(sendNotification.getPuRecipients(), result.getPuRecipients());
  }

  private static SendNotificationNoPII getNoPII(Long personalDataId) {
    SendNotificationNoPII noPii = new SendNotificationNoPII();
    noPii.setSendNotificationId("SNID001");
    noPii.setOrganizationId(2L);
    noPii.setPaProtocolNumber("PP001");
    noPii.setPersonalDataId(personalDataId);
    noPii.setCampaignId("CAMPAIGN_ID123");
    noPii.setExternalCampaignId("EXTERNAL_CAMPAIGN_ID123");
    noPii.setOrgSubUnitCode("sub01");

    PuRecipientNoPIIDTO recipient = new PuRecipientNoPIIDTO("HASHED_TAX_ID".getBytes(), List.of(buildPuPayment()));
    noPii.setRecipients(List.of(recipient));

    noPii.setDocuments(List.of(buildDocumentDTO()));
    noPii.setStatus(NotificationStatus.WAITING_FILE);
    noPii.setNotificationRequestId("REQ001");
    noPii.setIun("IUN123");
    noPii.setNotificationFeePolicy(NotificationFeePolicyDTO.DELIVERY_MODE);
    noPii.setPhysicalCommunicationType(SentNotificationV25DTO.PhysicalCommunicationTypeEnum.AR_REGISTERED_LETTER);
    noPii.setSubject("Test Notifica Piattaforma Unitaria");
    noPii.setSenderDenomination("Sender Org");
    noPii.setSenderTaxId("TAX001");
    noPii.setAmountCents(100);
    noPii.setPaymentExpirationDate("2026-01-01");
    noPii.setTaxonomyCode("CODE001");
    noPii.setPaFeeCents(0);
    noPii.setVat(22);
    noPii.setPagoPaIntMode("PA");
    noPii.setLegalFacts(List.of(LegalFactDTO.builder()
      .fileName("fileName")
      .url("url")
      .category(LegalFactCategoryDTO.ANALOG_DELIVERY)
      .build()));
    return noPii;
  }

  private static SendNotification getFullDTO() {
    SendNotification sendNotification = buildSendNotification();
    sendNotification.setNoPII(getNoPII(1L));
    return sendNotification;
  }

}
