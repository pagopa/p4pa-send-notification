package it.gov.pagopa.pu.send.connector.workflow.config;

import it.gov.pagopa.pu.send.config.rest.HttpClientErrorJsonBodyHandler;
import it.gov.pagopa.pu.send.connector.workflow.mapper.WorkflowErrorDTOMapper;
import it.gov.pagopa.pu.workflowhub.client.generated.SendNotificationApi;
import it.gov.pagopa.pu.workflowhub.dto.generated.WorkflowErrorDTO;
import it.gov.pagopa.pu.workflowhub.generated.ApiClient;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

@Service
public class WorkflowApisHolder {

  private final SendNotificationApi sendNotificationApi;

  private final ThreadLocal<String> bearerTokenHolder = new ThreadLocal<>();

  public WorkflowApisHolder(
    WorkflowApiClientConfig clientConfig,
    RestClient.Builder restClientBuilder,
    JsonMapper jsonMapper
  ) {
    RestClient restClient = clientConfig.buildRestClient(restClientBuilder,
      new HttpClientErrorJsonBodyHandler<>(jsonMapper, "WORKFLOW-HUB", WorkflowErrorDTO.class, WorkflowErrorDTOMapper::map));
    ApiClient apiClient = new ApiClient(restClient);
    apiClient.setBasePath(clientConfig.getBaseUrl());
    apiClient.setBearerToken(bearerTokenHolder::get);

    this.sendNotificationApi = new SendNotificationApi(apiClient);
  }

  @PreDestroy
  public void unload() {
    bearerTokenHolder.remove();
  }

  public SendNotificationApi getSendNotificationApi(String accessToken) {
    return getApi(accessToken, sendNotificationApi);
  }

  private <T> T getApi(String accessToken, T api) {
    bearerTokenHolder.set(accessToken);
    return api;
  }
}
