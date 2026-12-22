package it.gov.pagopa.pu.send.utils.faker;

import it.gov.pagopa.pu.send.dto.SendNotification;
import it.gov.pagopa.pu.send.dto.generated.LegalFactDTO;
import it.gov.pagopa.pu.send.enums.NotificationStatus;
import it.gov.pagopa.send.dto.generated.LegalFactCategoryDTO;
import it.gov.pagopa.send.dto.generated.NotificationFeePolicyDTO;
import it.gov.pagopa.send.dto.generated.SentNotificationV25DTO;

import java.util.List;

import static it.gov.pagopa.pu.send.utils.faker.DocumentFaker.buildDocumentAttachment;
import static it.gov.pagopa.pu.send.utils.faker.DocumentFaker.buildDocumentDTO;
import static it.gov.pagopa.pu.send.utils.faker.PuRecipientFaker.buildPuRecipient;

public class SendNotificationFaker {

  public static SendNotification buildSendNotification() {
    return SendNotification.builder()
      .sendNotificationId("12345")
      .organizationId(2L)
      .status(NotificationStatus.WAITING_FILE)
      .notificationRequestId("REQ001")
      .iun("IUN123")
      .paProtocolNumber("Prot_001")
      .documents(List.of(buildDocumentAttachment(), buildDocumentDTO()))
      .notificationFeePolicy(NotificationFeePolicyDTO.DELIVERY_MODE)
      .physicalCommunicationType(SentNotificationV25DTO.PhysicalCommunicationTypeEnum.AR_REGISTERED_LETTER)
      .subject("Test Notifica Piattaforma Unitaria")
      .senderDenomination("Ente Intermediario 2")
      .senderTaxId("00000000018")
      .amountCents(100)
      .taxonomyCode("010101P")
      .paFeeCents(100)
      .vat(22)
      .paymentExpirationDate("2025-12-31")
      .puRecipients(List.of(buildPuRecipient()))
      .legalFacts(List.of(LegalFactDTO.builder()
        .fileName("fileName")
        .url("url")
        .category(LegalFactCategoryDTO.ANALOG_DELIVERY)
        .build()))
      .campaignId("CAMPAIGN_ID123")
      .externalCampaignId("EXTERNAL_CAMPAIGN_ID123")
      .orgSubUnitCode("sub01")
      .build();
  }
}
