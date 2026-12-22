package it.gov.pagopa.pu.send.repository;

import com.mongodb.client.result.UpdateResult;
import it.gov.pagopa.pu.debtpositions.dto.generated.InstallmentStatus;
import it.gov.pagopa.pu.send.dto.CampaignCountersAggregationResult;
import it.gov.pagopa.pu.send.dto.SendNotificationFiltersDTO;
import it.gov.pagopa.pu.send.dto.SendNotificationRowFiltersDTO;
import it.gov.pagopa.pu.send.dto.generated.LegalFactDTO;
import it.gov.pagopa.pu.send.dto.generated.StreamEventSummaryDTO;
import it.gov.pagopa.pu.send.enums.FileStatus;
import it.gov.pagopa.pu.send.enums.NotificationStatus;
import it.gov.pagopa.pu.send.model.SendNotificationNoPII;
import it.gov.pagopa.send.dto.generated.NotificationRequestRefusedProblemErrorDTO;
import it.gov.pagopa.send.dto.generated.PreLoadResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface SendNotificationNoPIIRepositoryExt {
  UpdateResult updateFilePreloadInformation(String sendNotificationId, PreLoadResponseDTO preLoad);
  UpdateResult updateNotificationStatus(String notificationRequestId, NotificationStatus newStatus);
  UpdateResult updateNotificationStatusById(String sendNotificationId, NotificationStatus newStatus, List<NotificationRequestRefusedProblemErrorDTO> errors);
  UpdateResult updateNotificationRequestId(String sendNotificationId, String notificationRequestId);
  UpdateResult updateFileStatus(String sendNotificationId, String fileName, FileStatus newStatus);
  UpdateResult updateFileStatusAndUploadDate(String sendNotificationId, String fileName, FileStatus newStatus, OffsetDateTime uploadDate);
  UpdateResult updateFileVersionId(String sendNotificationId, String fileName, String versionId);
  UpdateResult updateNotificationIun(String sendNotificationId, String iun);
  UpdateResult updateNotificationDate(String sendNotificationId, OffsetDateTime notificationDate, String nav);
  Optional<SendNotificationNoPII> findByIdAndOrganizationId(String notificationId, Long organizationId);
  Optional<SendNotificationNoPII> findByOrganizationIdAndNav(Long organizationId, String nav);
  Optional<SendNotificationNoPII> findByNotificationRequestId(String notificationRequestId);
  UpdateResult addLegalFact(String sendNotificationId, LegalFactDTO legalFact);
  UpdateResult updateLegalFactStatus(String sendNotificationId, String fileName, FileStatus status);
  CampaignCountersAggregationResult calculateCampaignCounters(String campaignId);
  SendNotificationNoPII pushStreamEventsHistory(String sendNotificationId, List<StreamEventSummaryDTO> streamEvents);
  Page<SendNotificationNoPII> findSendNotificationsByFilters(SendNotificationFiltersDTO sendNotificationFiltersDTO, Pageable pageable);
  List<String> findIdsOfUpdatedCampaignsByNotificationUpdateDate(OffsetDateTime latestRecalculationDate);
  Optional<SendNotificationNoPII> updatePaymentStatusByOrganizationIdAndNav(Long organizationId, String nav, InstallmentStatus status);
  Page<SendNotificationNoPII> findOrganizationSendNotificationsByFilters(SendNotificationRowFiltersDTO sendNotificationRowFiltersDTO, Pageable pageable);
  UpdateResult updateNotificationIunAndStatus(String sendNotificationId, String iun, NotificationStatus newStatus);
}
