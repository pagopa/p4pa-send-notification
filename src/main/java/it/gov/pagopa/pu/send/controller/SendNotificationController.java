package it.gov.pagopa.pu.send.controller;

import it.gov.pagopa.pu.send.controller.generated.NotificationApi;
import it.gov.pagopa.pu.send.dto.SendNotification;
import it.gov.pagopa.pu.send.dto.SendNotificationRowFiltersDTO;
import it.gov.pagopa.pu.send.dto.generated.*;
import it.gov.pagopa.pu.send.enums.NotificationStatus;
import it.gov.pagopa.pu.send.mapper.pii.SendNotificationPIIMapper;
import it.gov.pagopa.pu.send.service.FileExpirationService;
import it.gov.pagopa.pu.send.service.SendNotificationService;
import it.gov.pagopa.pu.send.utils.SecurityUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Slf4j
@RestController
public class SendNotificationController implements NotificationApi {

  private final SendNotificationService sendNotificationService;
  private final FileExpirationService fileExpirationService;
  private final SendNotificationPIIMapper notificatioMapper;

  public SendNotificationController(
    SendNotificationService sendNotificationService, FileExpirationService fileExpirationService, SendNotificationPIIMapper notificatioMapper) {
    this.sendNotificationService = sendNotificationService;
    this.fileExpirationService = fileExpirationService;
    this.notificatioMapper = notificatioMapper;
  }

  @Override
  public ResponseEntity<CreateNotificationResponse> createSendNotification(CreateNotificationRequest createNotificationRequest) {
    log.info("New notification request - organizationId={} - payments={}",
      createNotificationRequest.getOrganizationId(),
      Optional.ofNullable(createNotificationRequest.getRecipients())
        .map(recipients -> recipients.stream()
          .flatMap(r -> r.getPayments().stream())
          .map(p -> {
            List<String> details = new ArrayList<>();
            if (p.getPagoPa() != null) {
              details.add("PagoPa[noticeCode=" + p.getPagoPa().getNoticeCode() + "]");
            }
            if (p.getF24() != null) {
              details.add("F24[title=" + p.getF24().getTitle() + "]");
            }
            return String.join(" ", details);
          })
          .filter(s -> !s.isEmpty())
          .toList()
        )
        .orElse(List.of())
    );
    String accessToken = SecurityUtils.getAccessToken();
    return new ResponseEntity<>(sendNotificationService.createSendNotification(createNotificationRequest, accessToken), HttpStatus.OK);
  }

  @Override
  public ResponseEntity<Void> deleteSendNotification(String sendNotificationId) {
    log.info("delete notification request for sendNotificationId {}", sendNotificationId);
    sendNotificationService.deleteSendNotification(sendNotificationId);
    return new ResponseEntity<>(HttpStatus.OK);
  }

  @Override
  public ResponseEntity<SendNotificationDTO> findSendNotificationByOrgIdAndNav(Long organizationId, String nav) {
    log.info("Retrieving sendNotification  having organizationId {} and nav {}" , organizationId, nav);
    return ResponseEntity.ok(sendNotificationService.findSendNotificationByOrgIdAndNav(organizationId, nav));
  }

  @Override
  public ResponseEntity<List<LegalFactDTO>> getLegalFacts(String sendNotificationId) {
    log.info("Retrieving legal-facts having sendNotificationId {}" , sendNotificationId);
    return ResponseEntity.ok(sendNotificationService.getLegalFacts(sendNotificationId));
  }

  @Override
  public ResponseEntity<StartNotificationResponse> startNotification(String sendNotificationId, LoadFileRequest loadFileRequest) {
    log.info("start notification request for sendNotificationId {}", sendNotificationId);
    String accessToken = SecurityUtils.getAccessToken();
    StartNotificationResponse response = sendNotificationService.startSendNotification(sendNotificationId, loadFileRequest, accessToken);
    if (response != null)
      return new ResponseEntity<>(response, HttpStatus.OK);
    else
      return new ResponseEntity<>(HttpStatus.ACCEPTED);
  }

  @Override
  public ResponseEntity<SendNotificationDTO> getSendNotification(String sendNotificationId) {
    log.info("Retrieving sendNotificationId {}", sendNotificationId);
    return ResponseEntity.ok(sendNotificationService.findSendNotificationDTO(sendNotificationId));
  }

  @Override
  public ResponseEntity<SendNotificationDTO> getSendNotificationByNotificationRequestId(String notificationRequestId) {
    log.info("Retrieving send notification by notificationRequestId {}", notificationRequestId);
    return ResponseEntity.ok(sendNotificationService.findSendNotificationDTOByNotificationRequestId(notificationRequestId));
  }

  @Override
  public ResponseEntity<SendNotification> getSendNotificationDetails(String sendNotificationId) {
    log.info("Retrieving notification details by sendNotificationId {}", sendNotificationId);
    return ResponseEntity.ok(notificatioMapper.map(sendNotificationService.findSendNotification(sendNotificationId)));
  }

  @Override
  public ResponseEntity<Void> updateNotificationStatus(String notificationRequestId, NotificationStatus newStatus) {
    log.info("Updating status to {} for notification having notificationRequestId {}", newStatus, notificationRequestId);
    sendNotificationService.updateNotificationStatus(notificationRequestId, newStatus);
    return ResponseEntity.ok().build();
  }

  @Override
  public ResponseEntity<FileExpirationResponseDTO> deleteExpiredLegalFacts(String sendNotificationId) {
    log.info("Deleting expired legal facts for send notification having sendNotificationId {}", sendNotificationId);
    return ResponseEntity.ok(fileExpirationService.deleteExpiredLegalFacts(sendNotificationId, SecurityUtils.getAccessToken()));
  }

  @Override
  public ResponseEntity<FileExpirationResponseDTO> deleteExpiredDocuments(String sendNotificationId) {
    log.info("Deleting expired documents for send notification having sendNotificationId {}", sendNotificationId);
    return ResponseEntity.ok(fileExpirationService.deleteExpiredDocuments(sendNotificationId, SecurityUtils.getAccessToken()));
  }

  @Override
  public ResponseEntity<PagedSendNotificationAndCampaignViewDTO> getSendNotifications(Long organizationId, List<String> orgSubUnitCodes, Boolean fetchAll, String iun, String fiscalCode, LocalDate dateFrom, LocalDate dateTo, List<NotificationStatus> statuses, Pageable pageable) {
    log.info("Retrieving send notifications having organizationId {}", organizationId);
    return ResponseEntity.ok(sendNotificationService.getSendNotifications(
      SendNotificationRowFiltersDTO.builder()
        .organizationId(organizationId)
        .orgSubUnitCodes(orgSubUnitCodes)
        .fetchAll(fetchAll)
        .iun(iun)
        .dateFrom(dateFrom)
        .dateTo(dateTo)
        .statuses(statuses)
        .build(),
      fiscalCode, pageable));
  }
}
