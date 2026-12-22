package it.gov.pagopa.pu.send.connector.organization.config;

import it.gov.pagopa.pu.organization.client.generated.*;
import it.gov.pagopa.pu.organization.dto.generated.OrganizationErrorDTO;
import it.gov.pagopa.pu.organization.generated.ApiClient;
import it.gov.pagopa.pu.send.config.rest.HttpClientErrorJsonBodyHandler;
import it.gov.pagopa.pu.send.connector.organization.mapper.OrganizationErrorDTOMapper;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

@Service
public class OrganizationApisHolder {

  private final OrganizationApi organizationApi;
  private final OrganizationEntityControllerApi organizationEntityControllerApi;
  private final BrokerSearchControllerApi brokerSearchControllerApi;
  private final OrganizationSearchControllerApi organizationSearchControllerApi;
  private final BrokerConfigurationSearchControllerApi brokerConfigurationSearchControllerApi;
  private final OrgSubUnitEntityControllerApi orgSubUnitEntityControllerApi;

  private final ThreadLocal<String> bearerTokenHolder = new ThreadLocal<>();

  public OrganizationApisHolder(
    OrganizationApiClientConfig clientConfig,
    RestClient.Builder restClientBuilder,
    JsonMapper jsonMapper
  ) {
    RestClient restClient = clientConfig.buildRestClient(restClientBuilder, new HttpClientErrorJsonBodyHandler<>(jsonMapper, "ORGANIZATION",
      OrganizationErrorDTO.class, OrganizationErrorDTOMapper::map)
    );

    ApiClient apiClient = new ApiClient(restClient);
    apiClient.setBasePath(clientConfig.getBaseUrl());
    apiClient.setBearerToken(bearerTokenHolder::get);

    this.organizationApi = new OrganizationApi(apiClient);
    this.organizationEntityControllerApi = new OrganizationEntityControllerApi(apiClient);
    this.brokerSearchControllerApi = new BrokerSearchControllerApi(apiClient);
    this.organizationSearchControllerApi = new OrganizationSearchControllerApi(apiClient);
    this.brokerConfigurationSearchControllerApi = new BrokerConfigurationSearchControllerApi(apiClient);
    this.orgSubUnitEntityControllerApi = new OrgSubUnitEntityControllerApi(apiClient);
  }

  @PreDestroy
  public void unload() {
    bearerTokenHolder.remove();
  }

  public OrganizationApi getOrganizationApi(String accessToken) {
    return getApi(accessToken, organizationApi);
  }

  public OrganizationEntityControllerApi getOrganizationEntityControllerApi(String accessToken) {
    return getApi(accessToken, organizationEntityControllerApi);
  }

  public BrokerSearchControllerApi getBrokerSearchControllerApi(String accessToken) {
    return getApi(accessToken, brokerSearchControllerApi);
  }

  public OrganizationSearchControllerApi getOrganizationSearchControllerApi(String accessToken) {
    return getApi(accessToken, organizationSearchControllerApi);
  }

  public BrokerConfigurationSearchControllerApi getBrokerConfigurationSearchControllerApi(String accessToken) {
    return getApi(accessToken, brokerConfigurationSearchControllerApi);
  }

  public OrgSubUnitEntityControllerApi getOrgSubUnitEntityControllerApi(String accessToken) {
    return getApi(accessToken, orgSubUnitEntityControllerApi);
  }

  private <T> T getApi(String accessToken, T api) {
    bearerTokenHolder.set(accessToken);
    return api;
  }
}

