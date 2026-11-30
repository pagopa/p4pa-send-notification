package it.gov.pagopa.pu.send.mapper.pii;

import it.gov.pagopa.pu.common.pii.citizen.service.DataCipherService;
import it.gov.pagopa.pu.common.pii.citizen.service.PersonalDataService;
import it.gov.pagopa.pu.common.pii.mapper.BaseEntityPIIMapper;
import it.gov.pagopa.pu.send.dto.PuRecipientNoPIIDTO;
import it.gov.pagopa.pu.send.dto.SendNotification;
import it.gov.pagopa.pu.send.dto.pii.SendNotificationPIIDTO;
import it.gov.pagopa.pu.send.model.SendNotificationNoPII;
import it.gov.pagopa.pu.send.model.SendTaxonomy;
import it.gov.pagopa.pu.send.service.SendTaxonomyService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class SendNotificationPIIMapper extends BaseEntityPIIMapper<SendNotification, SendNotificationNoPII, SendNotificationPIIDTO> {

  private final DataCipherService dataCipherService;
  private final SendTaxonomyService sendTaxonomyService;

  public SendNotificationPIIMapper(PersonalDataService personalDataService, DataCipherService dataCipherService, SendTaxonomyService sendTaxonomyService) {
    super(SendNotificationPIIDTO.class, personalDataService);
    this.dataCipherService = dataCipherService;
    this.sendTaxonomyService = sendTaxonomyService;
  }

  @Override
  protected SendNotificationNoPII extractNoPiiEntity(SendNotification fullDTO) {
    SendNotificationNoPII noPII = new SendNotificationNoPII();

    noPII.setSendNotificationId(fullDTO.getSendNotificationId());
    noPII.setOrganizationId(fullDTO.getOrganizationId());
    noPII.setPaProtocolNumber(fullDTO.getPaProtocolNumber());
    noPII.setDocuments(fullDTO.getDocuments());
    noPII.setStatus(fullDTO.getStatus());
    noPII.setNotificationRequestId(fullDTO.getNotificationRequestId());
    noPII.setIun(fullDTO.getIun());
    noPII.setNotificationFeePolicy(fullDTO.getNotificationFeePolicy());
    noPII.setPhysicalCommunicationType(fullDTO.getPhysicalCommunicationType());
    noPII.setSubject(fullDTO.getSubject());
    noPII.setSenderDenomination(fullDTO.getSenderDenomination());
    noPII.setSenderTaxId(fullDTO.getSenderTaxId());
    noPII.setAmountCents(fullDTO.getAmountCents());
    noPII.setPaymentExpirationDate(fullDTO.getPaymentExpirationDate());
    noPII.setTaxonomyCode(fullDTO.getTaxonomyCode());
    noPII.setPaFeeCents(fullDTO.getPaFeeCents());
    noPII.setVat(fullDTO.getVat());
    noPII.setPagoPaIntMode(fullDTO.getPagoPaIntMode());
    noPII.setLegalFacts(fullDTO.getLegalFacts());
    List<PuRecipientNoPIIDTO> recipients = fullDTO.getPuRecipients().stream().map(
      puRecipient -> new PuRecipientNoPIIDTO(dataCipherService.hash(puRecipient.getRecipient().getTaxId()), puRecipient.getPuPayments())).toList();
    noPII.setRecipients(recipients);
    noPII.setCampaignId(fullDTO.getCampaignId());
    noPII.setExternalCampaignId(fullDTO.getExternalCampaignId());
    noPII.setOrgSubUnitCode(fullDTO.getOrgSubUnitCode());

    return noPII;
  }

  @Override
  protected SendNotificationPIIDTO extractPiiDto(SendNotification fullDTO) {
    SendNotificationPIIDTO piiDto = new SendNotificationPIIDTO();
    piiDto.setPuRecipients(fullDTO.getPuRecipients());
    return piiDto;
  }

  @Override
  public SendNotification map(SendNotificationNoPII noPii) {
    SendNotificationPIIDTO pii = personalDataService.get(noPii.getPersonalDataId(), SendNotificationPIIDTO.class);
    return map(noPii, pii);
  }

  @Override
  protected SendNotification map(SendNotificationNoPII noPii, SendNotificationPIIDTO pii) {
    SendNotification sendNotification = new SendNotification();
    sendNotification.setSendNotificationId(noPii.getSendNotificationId());
    sendNotification.setOrganizationId(noPii.getOrganizationId());
    sendNotification.setPaProtocolNumber(noPii.getPaProtocolNumber());
    sendNotification.setPuRecipients(pii.getPuRecipients());
    sendNotification.setDocuments(noPii.getDocuments());
    sendNotification.setStatus(noPii.getStatus());
    sendNotification.setNotificationRequestId(noPii.getNotificationRequestId());
    sendNotification.setIun(noPii.getIun());
    sendNotification.setNotificationFeePolicy(noPii.getNotificationFeePolicy());
    sendNotification.setPhysicalCommunicationType(noPii.getPhysicalCommunicationType());
    sendNotification.setSubject(noPii.getSubject());
    sendNotification.setSenderDenomination(noPii.getSenderDenomination());
    sendNotification.setSenderTaxId(noPii.getSenderTaxId());
    sendNotification.setAmountCents(noPii.getAmountCents());
    sendNotification.setPaymentExpirationDate(noPii.getPaymentExpirationDate());
    sendNotification.setTaxonomyCode(noPii.getTaxonomyCode());
    sendNotification.setTaxonomyDescription(findTaxonomyDescription(noPii.getTaxonomyCode()));
    sendNotification.setPaFeeCents(noPii.getPaFeeCents());
    sendNotification.setVat(noPii.getVat());
    sendNotification.setPagoPaIntMode(noPii.getPagoPaIntMode());
    sendNotification.setLegalFacts(noPii.getLegalFacts());
    sendNotification.setCampaignId(noPii.getCampaignId());
    sendNotification.setExternalCampaignId(noPii.getExternalCampaignId());
    sendNotification.setOrgSubUnitCode(noPii.getOrgSubUnitCode());
    sendNotification.setNoPII(noPii);

    return sendNotification;
  }

  private String findTaxonomyDescription(String taxonomyCode) {
    return Optional.ofNullable(sendTaxonomyService.findByTaxonomyCode(taxonomyCode))
      .map(SendTaxonomy::getServiceTypeDescription)
      .orElse(null);
  }
}
