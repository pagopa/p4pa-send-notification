package it.gov.pagopa.pu.send.mapper;

import it.gov.pagopa.pu.send.dto.PuPayment;
import it.gov.pagopa.pu.send.dto.generated.PagoPa;
import it.gov.pagopa.pu.send.dto.generated.Payment;
import it.gov.pagopa.pu.send.dto.generated.SendNotificationDTO;
import it.gov.pagopa.pu.send.dto.generated.SendNotificationPaymentsDTO;
import it.gov.pagopa.pu.send.model.SendNotificationNoPII;
import it.gov.pagopa.pu.send.service.CampaignService;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class SendNotification2SendNotificationDTOMapper {

  private final CampaignService campaignService;

  public SendNotification2SendNotificationDTOMapper(CampaignService campaignService) {
    this.campaignService = campaignService;
  }

  public SendNotificationDTO mapToSendNotificationDTO (SendNotificationNoPII sendNotificationNoPII) {
    SendNotificationDTO notificationDTO = new SendNotificationDTO();

    notificationDTO.setSendNotificationId(sendNotificationNoPII.getSendNotificationId());
    notificationDTO.setCampaignId(sendNotificationNoPII.getCampaignId());
    notificationDTO.setExternalCampaignId(campaignService.getCampaignById(sendNotificationNoPII.getCampaignId()).getExternalId());
    notificationDTO.setOrganizationId(sendNotificationNoPII.getOrganizationId());
    notificationDTO.setOrgSubUnitCode(sendNotificationNoPII.getOrgSubUnitCode());
    notificationDTO.setIun(sendNotificationNoPII.getIun());
    notificationDTO.setStatus(sendNotificationNoPII.getStatus());
    notificationDTO.setPayments(buildPayments(sendNotificationNoPII));
    notificationDTO.setSubject(sendNotificationNoPII.getSubject());
    notificationDTO.setHistory(sendNotificationNoPII.getHistory());
    notificationDTO.setNotificationRequestId(sendNotificationNoPII.getNotificationRequestId());
    notificationDTO.setTaxonomyCode(sendNotificationNoPII.getTaxonomyCode());
    notificationDTO.setRecipientsCount(CollectionUtils.isEmpty(sendNotificationNoPII.getRecipients())? 0: sendNotificationNoPII.getRecipients().size());

    return notificationDTO;
  }

  private static List<SendNotificationPaymentsDTO> buildPayments(SendNotificationNoPII sendNotificationNoPII) {
    return sendNotificationNoPII.getRecipients().stream()
      .flatMap(recipient -> recipient.getPuPayments().stream())
      .filter(Objects::nonNull)
      .collect(Collectors.groupingBy(p -> Optional.ofNullable(p.getDebtPositionId())))
      .entrySet().stream()
      .map(entry -> new SendNotificationPaymentsDTO(
        entry.getKey().orElse(null),
        entry.getValue().stream()
          .map(p -> Optional.ofNullable(p.getPayment())
            .map(Payment::getPagoPa)
            .map(PagoPa::getNoticeCode)
            .orElse(null))
          .filter(Objects::nonNull)
          .toList(),
        entry.getValue().stream()
          .map(PuPayment::getNotificationDate)
          .filter(Objects::nonNull)
          .findFirst()
          .orElse(null)
      ))
      .toList();
  }
}
