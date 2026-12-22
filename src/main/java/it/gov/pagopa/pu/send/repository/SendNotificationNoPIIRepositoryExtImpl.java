package it.gov.pagopa.pu.send.repository;

import com.mongodb.client.result.UpdateResult;
import it.gov.pagopa.pu.debtpositions.dto.generated.InstallmentStatus;
import it.gov.pagopa.pu.send.config.BaseEntityListener;
import it.gov.pagopa.pu.send.dto.*;
import it.gov.pagopa.pu.send.dto.generated.LegalFactDTO;
import it.gov.pagopa.pu.send.dto.generated.StreamEventSummaryDTO;
import it.gov.pagopa.pu.send.enums.FileStatus;
import it.gov.pagopa.pu.send.enums.NotificationStatus;
import it.gov.pagopa.pu.send.model.BaseEntity;
import it.gov.pagopa.pu.send.model.SendNotificationNoPII;
import it.gov.pagopa.pu.send.model.SendNotificationNoPII.Fields;
import it.gov.pagopa.pu.send.utils.CampaignCounterRules;
import it.gov.pagopa.pu.send.utils.DateUtils;
import it.gov.pagopa.pu.send.utils.OrgSubUnitCriteriaUtils;
import it.gov.pagopa.send.dto.generated.NotificationRequestRefusedProblemErrorDTO;
import it.gov.pagopa.send.dto.generated.PreLoadResponseDTO;
import org.apache.commons.lang3.StringUtils;
import org.bson.Document;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.*;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class SendNotificationNoPIIRepositoryExtImpl implements SendNotificationNoPIIRepositoryExt {

  private static final String FIELD_TEMPLATE = "%s.$.%s";

  public static final String FIELD_DOCUMENT_ID = "%s.%s".formatted(Fields.documents, DocumentDTO.Fields.fileName);
  public static final String FIELD_DOCUMENT_KEY = FIELD_TEMPLATE.formatted(Fields.documents, DocumentDTO.Fields.key);
  public static final String FIELD_DOCUMENT_URL = FIELD_TEMPLATE.formatted(Fields.documents, DocumentDTO.Fields.url);
  public static final String FIELD_DOCUMENT_SECRET = FIELD_TEMPLATE.formatted(Fields.documents, DocumentDTO.Fields.secret);
  public static final String FIELD_DOCUMENT_HTTPMETHOD = FIELD_TEMPLATE.formatted(Fields.documents, DocumentDTO.Fields.httpMethod);
  public static final String FIELD_DOCUMENT_STATUS = FIELD_TEMPLATE.formatted(Fields.documents, DocumentDTO.Fields.status);
  public static final String FIELD_DOCUMENT_UPLOAD_DATE = FIELD_TEMPLATE.formatted(Fields.documents, DocumentDTO.Fields.uploadDate);
  public static final String FIELD_DOCUMENT_VERSIONID = FIELD_TEMPLATE.formatted(Fields.documents, DocumentDTO.Fields.versionId);
  public static final String FIELD_PAYMENT_NOTICE_CODE = "%s.%s.%s.pagoPa.noticeCode".formatted(Fields.recipients, PuRecipientNoPIIDTO.Fields.puPayments, PuPayment.Fields.payment);
  public static final String FIELD_RECIPIENT_FISCAL_CODE_HASH = "%s.%s".formatted(Fields.recipients, PuRecipientNoPIIDTO.Fields.fiscalCodeHash);
  private static final String FIELD_FILTERED_NOTIFICATION_DATE = "recipients.$[].puPayments.$[elem].notificationDate";
  private static final String FIELD_NOTIFICATION_UPDATE_DATE = "updateDate";
  private static final String FIELD_FILTERED_PAYMENT_STATUS = "recipients.$[].puPayments.$[elem].status";

  private final MongoTemplate mongoTemplate;

  public SendNotificationNoPIIRepositoryExtImpl(MongoTemplate mongoTemplate) {
    this.mongoTemplate = mongoTemplate;
  }

  private UpdateResult updateFirst(Query query, Update update) {
    return mongoTemplate.updateFirst(query, BaseEntityListener.setTechFieldsOnDocumentUpdate(update), SendNotificationNoPII.class);
  }

  @Override
  public UpdateResult updateFilePreloadInformation(String sendNotificationId, PreLoadResponseDTO preloadResponse) {
    return updateFirst(
      Query.query(Criteria
        .where(Fields.sendNotificationId).is(sendNotificationId)
        .and(FIELD_DOCUMENT_ID).is(preloadResponse.getPreloadIdx())
      ),
      new Update()
        .set(FIELD_DOCUMENT_KEY, preloadResponse.getKey())
        .set(FIELD_DOCUMENT_SECRET, preloadResponse.getSecret())
        .set(FIELD_DOCUMENT_HTTPMETHOD, preloadResponse.getHttpMethod())
        .set(FIELD_DOCUMENT_URL, preloadResponse.getUrl())
      );
  }

  @Override
  public UpdateResult updateNotificationStatus(String notificationRequestId, NotificationStatus newStatus) {
    return updateFirst(
      Query.query(Criteria.where(Fields.notificationRequestId).is(notificationRequestId)),
      new Update().set(Fields.status, newStatus)
    );
  }

  @Override
  public UpdateResult updateNotificationStatusById(String sendNotificationId, NotificationStatus newStatus, List<NotificationRequestRefusedProblemErrorDTO> errors) {
    Update updateStatement = new Update().set(Fields.status, newStatus);
    if(errors!=null) {
      updateStatement.set(Fields.errors, errors);
    }
    return updateFirst(
      Query.query(Criteria.where(Fields.sendNotificationId).is(sendNotificationId)),
      updateStatement
    );
  }

  @Override
  public UpdateResult updateNotificationRequestId(String sendNotificationId, String notificationRequestId) {
    return updateFirst(
      Query.query(Criteria.where(Fields.sendNotificationId).is(sendNotificationId)),
      new Update().set(Fields.notificationRequestId, notificationRequestId)
    );
  }

  @Override
  public UpdateResult updateFileStatus(String sendNotificationId, String fileName, FileStatus newStatus) {
    return updateFirst(
      Query.query(Criteria.where(Fields.sendNotificationId).is(sendNotificationId)
        .and(FIELD_DOCUMENT_ID).is(fileName)),
      new Update().set(FIELD_DOCUMENT_STATUS, newStatus)
    );
  }

  @Override
  public UpdateResult updateFileStatusAndUploadDate(String sendNotificationId, String fileName, FileStatus newStatus, OffsetDateTime uploadDate) {
    return updateFirst(
      Query.query(Criteria.where(Fields.sendNotificationId).is(sendNotificationId)
        .and(FIELD_DOCUMENT_ID).is(fileName)),
      new Update()
        .set(FIELD_DOCUMENT_STATUS, newStatus)
        .set(FIELD_DOCUMENT_UPLOAD_DATE, uploadDate)
    );
  }

  @Override
  public UpdateResult updateFileVersionId(String sendNotificationId, String fileName, String versionId) {
    return updateFirst(
      Query.query(Criteria.where(Fields.sendNotificationId).is(sendNotificationId)
        .and(FIELD_DOCUMENT_ID).is(fileName)),
      new Update().set(FIELD_DOCUMENT_VERSIONID, versionId)
    );
  }

  @Override
  public UpdateResult updateNotificationIun(String sendNotificationId, String iun) {
    return updateFirst(
      Query.query(Criteria.where(Fields.sendNotificationId).is(sendNotificationId)),
      new Update().set(Fields.iun, iun)
    );
  }

  @Override
  public UpdateResult updateNotificationDate(String sendNotificationId,
                                             OffsetDateTime notificationDate,
                                             String nav) {
    Query query = new Query();
    query.addCriteria(
      Criteria.where(Fields.sendNotificationId).is(sendNotificationId)
        .and(FIELD_PAYMENT_NOTICE_CODE).is(nav)
    );
    Update update = new Update();
    update.set(FIELD_FILTERED_NOTIFICATION_DATE, notificationDate.toString());
    update.filterArray("elem.payment.pagoPa.noticeCode", nav);

    return updateFirst(query, update);
  }

  @Override
  public Optional<SendNotificationNoPII> findByIdAndOrganizationId(String notificationId, Long organizationId) {
    Query query = new Query();
    query.addCriteria(Criteria.where(Fields.sendNotificationId).is(notificationId)
      .and(Fields.organizationId).is(organizationId));

    return Optional.ofNullable(mongoTemplate.findOne(query, SendNotificationNoPII.class));
  }

  @Override
  public Optional<SendNotificationNoPII> findByOrganizationIdAndNav(Long organizationId, String nav) {
    Query query = new Query();
    query.addCriteria(Criteria.where(Fields.organizationId).is(organizationId)
      .and(FIELD_PAYMENT_NOTICE_CODE).is(nav));

    return Optional.ofNullable(mongoTemplate.findOne(query, SendNotificationNoPII.class));
  }

  @Override
  public Optional<SendNotificationNoPII> findByNotificationRequestId(String notificationRequestId) {
    Query query = new Query();
    query.addCriteria(
      Criteria.where(Fields.notificationRequestId).is(notificationRequestId)
    );

    return Optional.ofNullable(mongoTemplate.findOne(query, SendNotificationNoPII.class));
  }

  @Override
  public UpdateResult addLegalFact(String sendNotificationId, LegalFactDTO legalFact) {
    Query query = Query.query(Criteria.where(Fields.sendNotificationId).is(sendNotificationId));
    Update update = new Update().push(Fields.legalFacts, legalFact);

    return updateFirst(query, update);
  }

  @Override
  public UpdateResult updateLegalFactStatus(String sendNotificationId, String fileName, FileStatus status) {
    Query query = Query.query(
      Criteria.where(Fields.sendNotificationId).is(sendNotificationId)
        .and(Fields.legalFacts + ".fileName").is(fileName)
    );

    Update update = new Update()
      .set(Fields.legalFacts + ".$.status", status);

    return updateFirst(query, update);
  }

  @Override
  public CampaignCountersAggregationResult calculateCampaignCounters(String campaignId) {
    GroupOperation groupOperation = Aggregation.group()
      .count().as(Counters.Fields.total)
      .min(BaseEntity.Fields.creationDate).as(CampaignCountersAggregationResult.Fields.startDate)
      .max(BaseEntity.Fields.creationDate).as(CampaignCountersAggregationResult.Fields.endDate);

    for (String counterName : CampaignCounterRules.COUNTER_RULES.keySet()) {
      groupOperation = groupOperation.sum(buildStatusCondition(counterName)).as(counterName);
    }

    Aggregation aggregation = Aggregation.newAggregation(
      Aggregation.match(Criteria.where(Fields.campaignId).is(campaignId)),
      groupOperation
    );

    AggregationResults<CampaignCountersAggregationResult> results = mongoTemplate.aggregate(aggregation, SendNotificationNoPII.class, CampaignCountersAggregationResult.class);

    CampaignCountersAggregationResult counters = results.getUniqueMappedResult();

    return counters != null ? counters : new CampaignCountersAggregationResult();
  }

  private AggregationExpression buildStatusCondition(String counterName) {
    AggregationExpression isActive = buildIsActiveExpression(counterName);
    return ConditionalOperators.when(isActive).then(1).otherwise(0);
  }

  private AggregationExpression buildIsActiveExpression(String counterName) {
    CampaignCounterRules.CounterRule rule = CampaignCounterRules.COUNTER_RULES.get(counterName);
    AggregationExpression isEligible = buildIsEligibleExpression(rule);

    if (rule.getDeactivatingCounters().isEmpty()) {
      return isEligible;
    }

    List<AggregationExpression> conditions = new ArrayList<>();
    conditions.add(isEligible);

    for (String deactivatingCounter : rule.getDeactivatingCounters()) {
      CampaignCounterRules.CounterRule deactivatingRule = CampaignCounterRules.COUNTER_RULES.get(deactivatingCounter);
      conditions.add(BooleanOperators.Not.not(buildIsEligibleExpression(deactivatingRule)));
    }

    return BooleanOperators.And.and(conditions.toArray());
  }

  private AggregationExpression buildIsEligibleExpression(CampaignCounterRules.CounterRule rule) {
    AggregationExpression matchesActivation = rule.getActivationConditions().isEmpty()
      ? rule.getActivationExpressionSupplier().get()
      : buildAnyMatchExpression(rule.getActivationConditions());

    if (rule.getDeactivationConditions().isEmpty()) {
      return matchesActivation;
    }

    AggregationExpression matchesDeactivation = buildAnyMatchExpression(rule.getDeactivationConditions());

    return BooleanOperators.And.and(matchesActivation, BooleanOperators.Not.not(matchesDeactivation));
  }

  private AggregationExpression buildAnyMatchExpression(List<StreamEventSummaryDTO> conditions) {
    AggregationExpression condExpression;

    if (conditions.size() == 1) {
      condExpression = buildConditionExpression(conditions.getFirst());
    } else {
      List<AggregationExpression> orConditions = conditions.stream()
        .map(this::buildConditionExpression)
        .toList();

      condExpression = BooleanOperators.Or.or(orConditions.toArray());
    }

    AggregationExpression historyOrDefault = ConditionalOperators.ifNull(Fields.history)
      .then(Collections.emptyList());

    AggregationExpression filter = ArrayOperators.Filter.filter(historyOrDefault)
      .as("event")
      .by(condExpression);

    AggregationExpression size = ArrayOperators.Size.lengthOfArray(filter);
    return ComparisonOperators.Gt.valueOf(size).greaterThanValue(0);
  }

  private AggregationExpression buildConditionExpression(StreamEventSummaryDTO condition) {
    AggregationExpression statusEq = ComparisonOperators.Eq.valueOf("$$event.newNotificationStatus")
      .equalToValue(condition.getNewNotificationStatus().getValue());

    if (condition.getTimelineElementCategory() != null) {
      AggregationExpression categoryEq = ComparisonOperators.Eq.valueOf("$$event.timelineElementCategory")
        .equalToValue(condition.getTimelineElementCategory().getValue());
      return BooleanOperators.And.and(statusEq, categoryEq);
    }

    return statusEq;
  }

  @Override
  public SendNotificationNoPII pushStreamEventsHistory(String sendNotificationId, List<StreamEventSummaryDTO> streamEvents) {
    Query query = new Query(Criteria.where(Fields.sendNotificationId).is(sendNotificationId));
    Update update = BaseEntityListener.setTechFieldsOnDocumentUpdate(new Update().push(Fields.history).each(streamEvents));
    return mongoTemplate.findAndModify(
      query,
      update,
      FindAndModifyOptions.options().returnNew(true),
      SendNotificationNoPII.class
    );
  }

  @Override
  public Page<SendNotificationNoPII> findSendNotificationsByFilters(SendNotificationFiltersDTO sendNotificationFiltersDTO, Pageable pageable) {
    Query query = new Query();
    query.addCriteria(Criteria
      .where(SendNotificationNoPII.Fields.organizationId).is(sendNotificationFiltersDTO.getOrganizationId())
      .and(Fields.campaignId).is(sendNotificationFiltersDTO.getCampaignId()));
    if(StringUtils.isNotBlank(sendNotificationFiltersDTO.getIun())){
      query.addCriteria(Criteria.where(SendNotificationNoPII.Fields.iun).is(sendNotificationFiltersDTO.getIun()));
    }
    if(sendNotificationFiltersDTO.getDateTimeFrom()!=null && sendNotificationFiltersDTO.getDateTimeTo()!=null){
      query.addCriteria(Criteria.where(BaseEntity.Fields.creationDate)
        .gte(DateUtils.toLocalDateTime(sendNotificationFiltersDTO.getDateTimeFrom()))
        .lte(DateUtils.toLocalDateTime(sendNotificationFiltersDTO.getDateTimeTo())));
    }
    if(!CollectionUtils.isEmpty(sendNotificationFiltersDTO.getStatuses())){
      query.addCriteria(Criteria.where(Fields.status).in(sendNotificationFiltersDTO.getStatuses()));
    }
    if(sendNotificationFiltersDTO.getFiscalCodeHash() != null && sendNotificationFiltersDTO.getFiscalCodeHash().length > 0){
      query.addCriteria(Criteria.where(FIELD_RECIPIENT_FISCAL_CODE_HASH).is(sendNotificationFiltersDTO.getFiscalCodeHash()));
    }

    long count = mongoTemplate.count(query, SendNotificationNoPII.class);
    query.with(pageable);
    List<SendNotificationNoPII> sendNotifications = mongoTemplate.find(query, SendNotificationNoPII.class);
    return new PageImpl<>(sendNotifications, pageable, count);
  }

  @Override
  public List<String> findIdsOfUpdatedCampaignsByNotificationUpdateDate(OffsetDateTime latestRecalculationDate) {
    String campaignIdListAlias = Fields.campaignId + "List";
    Aggregation aggregation = Aggregation.newAggregation(
      Aggregation.match(Criteria.where(FIELD_NOTIFICATION_UPDATE_DATE).gt(latestRecalculationDate)),
      Aggregation.sort(Sort.Direction.ASC, Fields.campaignId),
      Aggregation.group()
        .addToSet(Fields.campaignId).as(campaignIdListAlias)
    );
    AggregationResults<Document> lastRecalculationDateAggregationResults = mongoTemplate.aggregate(aggregation, SendNotificationNoPII.class, Document.class);
    Document result = lastRecalculationDateAggregationResults.getUniqueMappedResult();
    return result != null && result.getList(campaignIdListAlias, String.class) != null ?
      result.getList(campaignIdListAlias, String.class) :
      new ArrayList<>();
  }

  @Override
  public Optional<SendNotificationNoPII> updatePaymentStatusByOrganizationIdAndNav(Long organizationId, String nav, InstallmentStatus status) {
    Query query = Query.query(
      Criteria.where(Fields.organizationId).is(organizationId)
        .and(FIELD_PAYMENT_NOTICE_CODE).is(nav)
    );

    Update update = BaseEntityListener.setTechFieldsOnDocumentUpdate(
      new Update().set(FIELD_FILTERED_PAYMENT_STATUS, status)
        .filterArray("elem.payment.pagoPa.noticeCode", nav)
    );

    SendNotificationNoPII updatedNotification =
      mongoTemplate.findAndModify(query, update, FindAndModifyOptions.options().returnNew(true), SendNotificationNoPII.class);

    return Optional.ofNullable(updatedNotification);
  }

  @Override
  public Page<SendNotificationNoPII> findOrganizationSendNotificationsByFilters(SendNotificationRowFiltersDTO sendNotificationRowFiltersDTO, Pageable pageable) {
    Query query = buildOrganizationSendNotificationQuery(sendNotificationRowFiltersDTO);
    long count = mongoTemplate.count(query, SendNotificationNoPII.class);
    query.with(pageable);
    List<SendNotificationNoPII> sendNotifications = mongoTemplate.find(query, SendNotificationNoPII.class);
    return new PageImpl<>(sendNotifications, pageable, count);
  }

  private static Query buildOrganizationSendNotificationQuery(SendNotificationRowFiltersDTO filters) {
    Query query = Query.query(Criteria.where(Fields.organizationId).is(filters.getOrganizationId()));
    OrgSubUnitCriteriaUtils.addOrgSubUnitCriteria(query, Fields.orgSubUnitCode, filters.getOrgSubUnitCodes(), filters.getFetchAll());
    if(StringUtils.isNotBlank(filters.getIun())){
      query.addCriteria(Criteria.where(Fields.iun).is(filters.getIun()));
    }
    if(filters.getDateFrom()!=null && filters.getDateTo()!=null){
      query.addCriteria(Criteria.where(BaseEntity.Fields.creationDate)
        .gte(filters.getDateFrom().atStartOfDay())
        .lt(LocalDateTime.of(filters.getDateTo(), LocalTime.MAX.truncatedTo(java.time.temporal.ChronoUnit.MILLIS))));
    }
    if(!CollectionUtils.isEmpty(filters.getStatuses())){
      query.addCriteria(Criteria.where(Fields.status).in(filters.getStatuses()));
    }
    if(filters.getFiscalCodeHash() != null && filters.getFiscalCodeHash().length > 0){
      query.addCriteria(Criteria.where(FIELD_RECIPIENT_FISCAL_CODE_HASH).is(filters.getFiscalCodeHash()));
    }
    return query;
  }

  @Override
  public UpdateResult updateNotificationIunAndStatus(String sendNotificationId, String iun, NotificationStatus newStatus) {
    return updateFirst(
      Query.query(Criteria.where(Fields.sendNotificationId).is(sendNotificationId)),
      new Update()
        .set(Fields.iun, iun)
        .set(Fields.status, newStatus)
    );
  }
}
