package it.gov.pagopa.pu.send.mapper;

import it.gov.pagopa.pu.debtpositions.dto.generated.DebtPositionDTO;
import it.gov.pagopa.pu.debtpositions.dto.generated.InstallmentDTO;
import it.gov.pagopa.pu.debtpositions.dto.generated.InstallmentStatus;
import it.gov.pagopa.pu.organization.dto.generated.Organization;
import it.gov.pagopa.pu.organization.dto.generated.OrganizationStationDTO;
import it.gov.pagopa.pu.organization.dto.generated.PagoPaInteractionModel;
import it.gov.pagopa.pu.send.connector.debtpositions.service.DebtPositionService;
import it.gov.pagopa.pu.send.connector.organization.service.OrganizationService;
import it.gov.pagopa.pu.send.dto.DocumentDTO;
import it.gov.pagopa.pu.send.dto.PuPayment;
import it.gov.pagopa.pu.send.dto.PuRecipient;
import it.gov.pagopa.pu.send.dto.SendNotification;
import it.gov.pagopa.pu.send.dto.generated.CreateNotificationRequest;
import it.gov.pagopa.pu.send.dto.generated.Payment;
import it.gov.pagopa.pu.send.dto.generated.Recipient;
import it.gov.pagopa.pu.send.enums.FileStatus;
import it.gov.pagopa.pu.send.enums.NotificationStatus;
import it.gov.pagopa.pu.send.exception.UnknownDebtPositionException;
import it.gov.pagopa.pu.send.exception.common.NotFoundException;
import it.gov.pagopa.pu.send.utils.DebtPositionUtils;
import it.gov.pagopa.pu.send.utils.ErrorCodeConstants;
import it.gov.pagopa.send.dto.generated.SentNotificationV25DTO;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class CreateNotificationRequest2SendNotificationMapper {

  private final DebtPositionService debtPositionService;
  private final OrganizationService organizationService;

  public CreateNotificationRequest2SendNotificationMapper(
    DebtPositionService debtPositionService,
    OrganizationService organizationService
  ) {
    this.debtPositionService = debtPositionService;
    this.organizationService = organizationService;
  }

  public SendNotification mapToModel(CreateNotificationRequest request, String campaignId, String accessToken) {
    Long organizationId = request.getOrganizationId();

    SendNotification sendNotification = new SendNotification();

    sendNotification.setPaProtocolNumber(request.getPaProtocolNumber());

    if (request.getDocuments().isEmpty()) {
      sendNotification.setStatus(NotificationStatus.SENDING);
    } else {
      sendNotification.setStatus(NotificationStatus.WAITING_FILE);
    }

    sendNotification.setPuRecipients(setPuRecipients(request, accessToken));
    sendNotification.setDocuments(setDocuments(request));

    sendNotification.setOrganizationId(organizationId);
    sendNotification.setNotificationFeePolicy(request.getNotificationFeePolicy());
    sendNotification.setPhysicalCommunicationType(SentNotificationV25DTO.PhysicalCommunicationTypeEnum.valueOf(request.getPhysicalCommunicationType().getValue()));
    sendNotification.setSubject(request.getSubject());
    sendNotification.setSenderDenomination(request.getSenderDenomination());
    sendNotification.setSenderTaxId(request.getSenderTaxId());
    sendNotification.setTaxonomyCode(request.getTaxonomyCode());
    if (request.getAmountCents() != null) {
      sendNotification.setAmountCents(request.getAmountCents());
    }
    if (request.getPaFeeCents() != null) {
      sendNotification.setPaFeeCents(request.getPaFeeCents());
    }
    if (request.getVat() != null) {
      sendNotification.setVat(request.getVat());
    }
    if (request.getPaymentExpirationDate() != null) {
      sendNotification.setPaymentExpirationDate(request.getPaymentExpirationDate().toString());
    }

    sendNotification.setPagoPaIntMode(resolvePagoPaIntMode(request, sendNotification.getPuRecipients(), accessToken));

    sendNotification.setOrgSubUnitCode(request.getSubUnitCode());
    sendNotification.setCampaignId(campaignId);
    sendNotification.setExternalCampaignId(request.getExternalCampaignId());

    return sendNotification;
  }

  private List<PuRecipient> setPuRecipients(CreateNotificationRequest request, String accessToken) {
    return request.getRecipients().stream()
      .map(r -> {
        List<PuPayment> puPayments = r.getPayments().stream()
          .map(p -> getPuPayment(accessToken, p)).toList();
        Recipient recipient = Recipient.builder()
          .recipientType(r.getRecipientType())
          .taxId(r.getTaxId())
          .denomination(r.getDenomination())
          .physicalAddress(r.getPhysicalAddress())
          .digitalDomicile(r.getDigitalDomicile())
          .build();
        return new PuRecipient(recipient, puPayments);
      }).toList();
  }

  private PuPayment getPuPayment(String accessToken, Payment p) {
    if (p.getPagoPa() != null) {
      String orgFiscalCode = p.getPagoPa().getCreditorTaxId();
      String nav = p.getPagoPa().getNoticeCode();
      String segregationCode = DebtPositionUtils.extractSegregationCodeFromNav(nav);
      Optional<Organization> optionalOrganizationManagedByPU =
        organizationService.findByOrgFiscalCodeAndSegregationCode(orgFiscalCode, segregationCode, accessToken);
      return optionalOrganizationManagedByPU
        .map(Organization::getOrganizationId)
        .map(organizationId -> getPuPaymentWithDebtPositionId(p, nav, organizationId, accessToken))
        .orElseGet(() -> new PuPayment(null, p, null, null));
    }
    if (p.getF24() != null) {
      return new PuPayment(null, p, null, null);
    }
    return null;
  }

  private PuPayment getPuPaymentWithDebtPositionId(Payment p, String nav, Long organizationId, String accessToken) {
    DebtPositionDTO debtPosition = debtPositionService.findDebtPositionByInstallment(organizationId, nav, accessToken);
    if (debtPosition == null) {
      throw new UnknownDebtPositionException("Cannot find debtPosition related to organizationId " + organizationId + " and having an Installment with NAV " + nav);
    } else {
      InstallmentStatus status = debtPosition.getPaymentOptions().stream()
        .flatMap(paymentOption -> paymentOption.getInstallments().stream())
        .filter(installment -> installment.getNav().equals(nav))
        .findFirst()
        .map(InstallmentDTO::getStatus)
        .orElse(null);

      return new PuPayment(debtPosition.getDebtPositionId(), p, null, status);
    }
  }

  private List<DocumentDTO> setDocuments(CreateNotificationRequest request) {
    List<DocumentDTO> documents = new ArrayList<>();

    documents.addAll(request.getRecipients().stream()
      .flatMap(r -> r.getPayments().stream())
      .flatMap(p -> Stream.of(
        p.getPagoPa() != null ? p.getPagoPa().getAttachment() : null,
        p.getF24() != null ? p.getF24().getMetadataAttachment() : null
      ))
      .filter(Objects::nonNull)
      .map(attachment -> DocumentDTO.builder()
        .fileName(attachment.getFileName())
        .contentType(attachment.getContentType())
        .digest(attachment.getDigest())
        .status(FileStatus.WAITING)
        .build())
      .toList());

    documents.addAll(request.getDocuments().stream()
      .map(document -> DocumentDTO.builder()
        .fileName(document.getFileName())
        .contentType(document.getContentType())
        .digest(document.getDigest())
        .status(FileStatus.WAITING)
        .build())
      .toList());

    return documents;
  }

  private String resolvePagoPaIntMode(CreateNotificationRequest request, List<PuRecipient> puRecipients, String accessToken) {
    // External intMode wins only if at least one notice is not managed by PU, otherwise resolve from pu station
    if (request.getPagoPaIntMode() != null && isAnyPaymentExternalToPu(puRecipients)) {
      return request.getPagoPaIntMode().getValue();
    }
    return retrievePagoPaIntModeFromStation(request.getOrganizationId(), accessToken);
  }

  private boolean isAnyPaymentExternalToPu(List<PuRecipient> puRecipients) {
    return puRecipients.stream()
      .flatMap(r -> r.getPuPayments().stream())
      .filter(p -> p != null && p.getPayment().getPagoPa() != null)
      .anyMatch(p -> p.getDebtPositionId() == null);
  }

  private String retrievePagoPaIntModeFromStation(Long organizationId, String accessToken) {
    PagoPaInteractionModel pagoPaInteractionModel = organizationService
      .findOrganizationStation(organizationId, null, accessToken)
      .map(OrganizationStationDTO::getPagoPaInteractionModel)
      .orElseThrow(() -> new NotFoundException(ErrorCodeConstants.ERROR_CODE_STATION_NOT_FOUND,
        String.format("Cannot find a Station for organizationId %s", organizationId)));

    return pagoPaInteractionModel.getValue().contains("ASYNC")
      ? "ASYNC"
      : "SYNC";
  }
}
