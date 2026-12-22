package it.gov.pagopa.pu.send.service;

import com.mongodb.client.result.UpdateResult;
import it.gov.pagopa.pu.common.pii.citizen.service.DataCipherService;
import it.gov.pagopa.pu.organization.dto.generated.OrgSubUnit;
import it.gov.pagopa.pu.organization.dto.generated.Organization;
import it.gov.pagopa.pu.organization.dto.generated.OrganizationApiKeyType;
import it.gov.pagopa.pu.send.connector.organization.service.OrgSubUnitService;
import it.gov.pagopa.pu.send.connector.organization.service.OrganizationService;
import it.gov.pagopa.pu.send.connector.pagopa.send.SendService;
import it.gov.pagopa.pu.send.connector.workflow.service.WorkflowService;
import it.gov.pagopa.pu.send.dto.DocumentDTO;
import it.gov.pagopa.pu.send.dto.PuPayment;
import it.gov.pagopa.pu.send.dto.SendNotification;
import it.gov.pagopa.pu.send.dto.SendNotificationRowFiltersDTO;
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
import it.gov.pagopa.pu.send.utils.AESUtils;
import it.gov.pagopa.pu.send.utils.ErrorCodeConstants;
import it.gov.pagopa.pu.send.utils.FileUtils;
import it.gov.pagopa.pu.send.utils.NotificationUtils;
import it.gov.pagopa.pu.workflowhub.dto.generated.WorkflowCreatedDTO;
import it.gov.pagopa.send.dto.generated.LegalFactCategoryDTO;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static it.gov.pagopa.pu.send.utils.Constants.ZONEID;

@Service
public class SendNotificationServiceImpl implements SendNotificationService {

  private final SendNotificationPIIRepository sendNotificationPIIRepository;
  private final SendNotificationNoPIIRepository sendNotificationNoPIIRepository;
  private final WorkflowService workflowService;
  private final CreateNotificationRequest2SendNotificationMapper mapper;
  private final String fileShareBaseUrl;
  private final FileStorerService fileStorerService;
  private final SendNotification2SendNotificationDTOMapper sendNotificationDTOMapper;
  private final TaxonomyValidatorService taxonomyValidatorService;
  private final OrganizationService organizationService;
  private final OrgSubUnitService orgSubUnitService;
  private final SendNotificationStatusHandlerService sendNotificationStatusHandlerService;
  private final SendNotificationPaidService sendNotificationPaidService;
  private final DataCipherService dataCipherService;
  private final PagedSendNotificationAndCampaignViewDTOMapper pagedSendNotificationAndCampaignViewDTOMapper;
  private final CampaignRepository campaignRepository;
  private final SendService sendService;

  public SendNotificationServiceImpl(
    @Value("${fileshare-public-base-url}") String fileShareBaseUrl,
    SendNotificationPIIRepository sendNotificationPIIRepository,
    SendNotificationNoPIIRepository sendNotificationNoPIIRepository,
    CreateNotificationRequest2SendNotificationMapper mapper,
    WorkflowService workflowService,
    FileStorerService fileStorerService,
    SendNotification2SendNotificationDTOMapper sendNotificationDTOMapper,
    TaxonomyValidatorService taxonomyValidatorService,
    OrganizationService organizationService,
    OrgSubUnitService orgSubUnitService,
    SendNotificationStatusHandlerService sendNotificationStatusHandlerService,
    SendNotificationPaidService sendNotificationPaidService,
    DataCipherService dataCipherService,
    PagedSendNotificationAndCampaignViewDTOMapper pagedSendNotificationAndCampaignViewDTOMapper,
    CampaignRepository campaignRepository, SendService sendService
  ) {
    this.fileShareBaseUrl = fileShareBaseUrl;
    this.sendNotificationPIIRepository = sendNotificationPIIRepository;
    this.sendNotificationNoPIIRepository = sendNotificationNoPIIRepository;
    this.mapper = mapper;
    this.workflowService = workflowService;
    this.fileStorerService = fileStorerService;
    this.sendNotificationDTOMapper = sendNotificationDTOMapper;
    this.taxonomyValidatorService = taxonomyValidatorService;
    this.organizationService = organizationService;
    this.orgSubUnitService = orgSubUnitService;
    this.sendNotificationStatusHandlerService = sendNotificationStatusHandlerService;
    this.sendNotificationPaidService = sendNotificationPaidService;
    this.dataCipherService = dataCipherService;
    this.pagedSendNotificationAndCampaignViewDTOMapper = pagedSendNotificationAndCampaignViewDTOMapper;
    this.campaignRepository = campaignRepository;
    this.sendService = sendService;
  }

  @Transactional
  @Override
  public CreateNotificationResponse createSendNotification(CreateNotificationRequest createNotificationRequest, String accessToken) {
    Long organizationId = createNotificationRequest.getOrganizationId();

    Organization org = organizationService.getOrganization(organizationId, accessToken);
    if (org == null) {
      throw new NotFoundException(ErrorCodeConstants.ERROR_CODE_ORGANIZATION_NOT_FOUND,
        String.format("Organization having orgId %s not found", organizationId));
    }

    taxonomyValidatorService.validateTaxonomyCode(org, createNotificationRequest.getTaxonomyCode(), accessToken);

    String subUnitCode = createNotificationRequest.getSubUnitCode();
    if (subUnitCode != null) {
      OrgSubUnit orgSubUnit = orgSubUnitService.getOrgSubUnitById(organizationId, subUnitCode, accessToken);
      if (orgSubUnit == null) {
        throw new NotFoundException(ErrorCodeConstants.ERROR_CODE_ORG_SUB_UNIT_NOT_FOUND,
          String.format("Organization SubUnit having subUnitCode %s not found", subUnitCode)
        );
      }
    }
    validateSendApiKey(organizationId, subUnitCode, accessToken);

    Campaign campaign = sendNotificationStatusHandlerService.handleNewSendNotification(createNotificationRequest);
    SendNotification sendNotification = sendNotificationPIIRepository.save(
      mapper.mapToModel(createNotificationRequest, campaign.getCampaignId(), accessToken)
    );

    sendNotificationPaidService.handlePaidNotification(sendNotification.getNoPII());

    return CreateNotificationResponse
      .builder()
      .sendNotificationId(sendNotification.getSendNotificationId())
      .status(sendNotification.getStatus().name())
      .preloadUrl(fileShareBaseUrl + "/organization/" + sendNotification.getOrganizationId() + "/send-files/" + sendNotification.getSendNotificationId())
      .build();
  }

  @Transactional
  @Override
  public StartNotificationResponse startSendNotification(String sendNotificationId, LoadFileRequest loadFileRequest, String accessToken) {
    SendNotificationNoPII notification = findSendNotification(sendNotificationId);
    NotificationUtils.validateStatus(NotificationStatus.WAITING_FILE, notification.getStatus());

    notification.getDocuments().stream()
      .filter(doc -> doc.getFileName().equals(loadFileRequest.getFileName()))
      .findFirst().ifPresentOrElse(
        doc -> updateFileStatusAndDownloadDate(sendNotificationId, doc, loadFileRequest, notification.getOrganizationId()),
        () -> {
          throw new SendNotificationFileNotFoundException("File not found with id: " + loadFileRequest.getFileName());
        }
      );

    SendNotificationNoPII updatedNotification = findSendNotification(sendNotificationId);
    boolean allFilesReady = updatedNotification.getDocuments().stream()
      .allMatch(doc -> doc.getStatus().equals(FileStatus.READY));

    if (allFilesReady) {
      sendNotificationNoPIIRepository.updateNotificationStatusById(sendNotificationId, NotificationStatus.SENDING, null);
      WorkflowCreatedDTO workflow = workflowService.sendNotificationProcess(sendNotificationId, accessToken);
      return StartNotificationResponse.builder()
        .workflowId(workflow.getWorkflowId())
        .runId(workflow.getRunId())
        .build();
    }
    return null;
  }

  @Transactional
  @Override
  public void deleteSendNotification(String sendNotificationId) {
    SendNotificationNoPII notification = findSendNotification(sendNotificationId);
    if (notification.getStatus().compareTo(NotificationStatus.IN_VALIDATION) < 0) {
      deleteSendNotificationFiles(notification);
      sendNotificationPIIRepository.delete(notification);
      sendNotificationStatusHandlerService.handleDeletedSendNotification(notification);
    } else
      throw new InvalidStatusException(ErrorCodeConstants.ERROR_CODE_INVALID_NOTIFICATION_STATUS, "Cannot delete notification with status %s".formatted(notification.getStatus()));
  }

  @Override
  public SendNotificationDTO findSendNotificationDTO(String sendNotificationId) {
    return sendNotificationDTOMapper.mapToSendNotificationDTO(findSendNotification(sendNotificationId));
  }

  @Override
  public SendNotificationDTO findSendNotificationDTOByNotificationRequestId(String notificationRequestId) {
    return sendNotificationDTOMapper.mapToSendNotificationDTO(findSendNotificationByNotificationRequestId(notificationRequestId));
  }

  @Override
  public SendNotificationNoPII findSendNotificationByNotificationRequestId(String notificationRequestId) {
    return sendNotificationNoPIIRepository.findByNotificationRequestId(notificationRequestId)
      .orElseThrow(() -> new SendNotificationNotFoundException("Notification not found with notificationRequestId: " + notificationRequestId));
  }

  @Override
  public SendNotificationDTO findSendNotificationByOrgIdAndNav(Long organizationId, String nav) {
    return sendNotificationDTOMapper.mapToSendNotificationDTO(sendNotificationNoPIIRepository.findByOrganizationIdAndNav(organizationId, nav)
      .orElseThrow(() -> new SendNotificationNotFoundException("Notification not found with orgId " + organizationId + " and nav " + nav)));
  }

  @Override
  public UpdateResult updateNotificationStatus(String notificationRequestId, NotificationStatus newStatus) {
    return sendNotificationNoPIIRepository.updateNotificationStatus(notificationRequestId, newStatus);
  }

  @Override
  public void downloadSendLegalFact(SendNotificationNoPII notification, LegalFactCategoryDTO category, String fileName, String accessToken) {
    if (notification.getLegalFacts() != null && notification.getLegalFacts().stream().anyMatch(fact -> fact.getFileName().equals(fileName)))
      throw new FileAlreadyExistsException(ErrorCodeConstants.ERROR_CODE_LEGAL_FACT_ALREADY_EXISTS, "Legal-fact having " + fileName + " fileName already exists");

    byte[] bytes = sendService.downloadLegalFact(
      notification.getIun(),
      fileName,
      notification.getOrganizationId(),
      notification.getOrgSubUnitCode(),
      accessToken);

    String url = fileStorerService.saveToSharedFolder(notification.getOrganizationId(), notification.getSendNotificationId(), bytes, fileName);

    sendNotificationNoPIIRepository.addLegalFact(notification.getSendNotificationId(), LegalFactDTO.builder()
      .fileName(fileName)
      .url(url)
      .category(category)
      .downloadDate(OffsetDateTime.now(ZONEID))
      .build());
  }

  @Override
  public List<LegalFactDTO> getLegalFacts(String sendNotificationId) {
    return findSendNotification(sendNotificationId).getLegalFacts();
  }

  public SendNotificationNoPII findSendNotification(String sendNotificationId) {
    return sendNotificationNoPIIRepository.findById(sendNotificationId)
      .orElseThrow(() -> new SendNotificationNotFoundException("Notification not found with id: " + sendNotificationId));
  }

  @Override
  public PagedSendNotificationAndCampaignViewDTO getSendNotifications(SendNotificationRowFiltersDTO filters, String fiscalCode, Pageable pageable) {
    if (StringUtils.isNotBlank(fiscalCode)) {
      filters.setFiscalCodeHash(dataCipherService.hash(fiscalCode));
    }
    Page<SendNotificationNoPII> sendNotificationsPage = sendNotificationNoPIIRepository.findOrganizationSendNotificationsByFilters(filters, pageable);

    Set<String> campaignIds = sendNotificationsPage.getContent().stream()
      .map(SendNotificationNoPII::getCampaignId)
      .filter(Objects::nonNull)
      .collect(Collectors.toSet());
    Map<String, Campaign> campaignMap = CollectionUtils.isEmpty(campaignIds) ? Map.of() : campaignRepository.findAllById(campaignIds).stream()
      .collect(Collectors.toMap(Campaign::getCampaignId, Function.identity()));

    return pagedSendNotificationAndCampaignViewDTOMapper.map(sendNotificationsPage, campaignMap);
  }

  private void updateFileStatusAndDownloadDate(String sendNotificationId, DocumentDTO doc, LoadFileRequest loadFileRequest, Long organizationId) {
    NotificationUtils.validateStatus(FileStatus.WAITING, doc.getStatus());
    try {
      String fileName = sendNotificationId + "_" + doc.getFileName();
      InputStream file = fileStorerService.retrieveFile(organizationId, sendNotificationId, fileName);
      if (!FileUtils.calculateFileHash(file).equals(loadFileRequest.getDigest()))
        throw new InvalidSignatureException("File " + doc.getFileName() + " has not a valid signature");
    } catch (Exception e) {
      throw new InvalidSignatureException(e.getMessage());
    }
    sendNotificationNoPIIRepository.updateFileStatusAndUploadDate(sendNotificationId, doc.getFileName(), FileStatus.READY, OffsetDateTime.now(ZONEID));
  }

  /**
   * This method expects two paths whose concatenation does not resolve into an outer folder.
   * The normalized path still starts with the first path.
   */
  public static Path concatenatePaths(String firstPath, String secondPath) {
    Path concatenatedPath = Paths.get(firstPath, secondPath).normalize();
    if (!concatenatedPath.startsWith(firstPath)) {
      throw new UploadFileException(ErrorCodeConstants.ERROR_CODE_INVALID_FILE_PATH, "Invalid file path");
    }
    return concatenatedPath;
  }

  private void deleteSendNotificationFiles(SendNotificationNoPII sendNotification) {
    Path relativePath = fileStorerService.buildRelativeSendPath(
      sendNotification.getOrganizationId(),
      sendNotification.getSendNotificationId()
    );

    // Delete documents
    sendNotification.getDocuments().forEach(documentDTO ->
      deleteFile(relativePath, documentDTO.getFileName(), sendNotification.getSendNotificationId()));

    // Delete attachments
    sendNotification.getRecipients().forEach(recipient -> {
      List<PuPayment> puPayments = recipient.getPuPayments();
      if (puPayments != null) {
        recipient.getPuPayments().forEach(puPayment -> {
          Optional.ofNullable(puPayment.getPayment().getPagoPa())
            .map(PagoPa::getAttachment)
            .ifPresent(attachment ->
              deleteFile(relativePath, attachment.getFileName(),
                sendNotification.getSendNotificationId())
            );

          Optional.ofNullable(puPayment.getPayment().getF24())
            .map(F24Payment::getMetadataAttachment)
            .ifPresent(attachment ->
              deleteFile(relativePath, attachment.getFileName(),
                sendNotification.getSendNotificationId())
            );
        });
      }
    });

    // Delete root directory if empty
    try {
      Files.deleteIfExists(relativePath);
    } catch (IOException e) {
      throw new DeleteFileException(String.format("Error while deleting root directory for sendNotificationId %s.", sendNotification.getSendNotificationId()));
    }

  }

  private void deleteFile(Path basePath, String fileName, String sendNotificationId) {
    Path filePath = basePath.resolve(sendNotificationId + "_" + fileName + AESUtils.CIPHER_EXTENSION);
    try {
      Files.deleteIfExists(filePath);
    } catch (IOException e) {
      throw new DeleteFileException(String.format(
        "Error while deleting file %s for sendNotificationId %s.", filePath.getFileName(), sendNotificationId
      ));
    }
  }

  private void validateSendApiKey(Long organizationId, String subUnitCode, String accessToken) {
    boolean hasSendApiKey = organizationService.getOrganizationApiKeys(organizationId, subUnitCode, accessToken)
      .stream()
      .anyMatch(apiKey -> OrganizationApiKeyType.SEND.equals(apiKey.getKeyType()));
    if (hasSendApiKey) {
      return;
    }
    throw new NotFoundException(ErrorCodeConstants.ERROR_CODE_SEND_API_KEY_NOT_FOUND,
      String.format("SEND api key not found for organizationId %s and subUnitCode %s", organizationId, subUnitCode));
  }
}
