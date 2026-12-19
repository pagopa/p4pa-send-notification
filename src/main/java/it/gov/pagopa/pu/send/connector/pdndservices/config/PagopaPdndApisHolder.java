package it.gov.pagopa.pu.send.connector.pdndservices.config;

import it.gov.pagopa.pu.pdndservices.client.generated.P4paPdndApi;
import it.gov.pagopa.pu.pdndservices.dto.generated.PdndServicesErrorDTO;
import it.gov.pagopa.pu.pdndservices.generated.ApiClient;
import it.gov.pagopa.pu.send.config.rest.HttpClientErrorJsonBodyHandler;
import it.gov.pagopa.pu.send.connector.pdndservices.mapper.PdndServicesErrorDTOMapper;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

@Service
public class PagopaPdndApisHolder {

  private final P4paPdndApi pdndApi;
  private final ThreadLocal<String> tokenHolder = new ThreadLocal<>();

  public PagopaPdndApisHolder(
    PagopaPdndApiClientConfig clientConfig,
    RestClient.Builder restClientBuilder,
    JsonMapper jsonMapper
  ) {
    RestClient restClient = clientConfig.buildRestClient(restClientBuilder, new HttpClientErrorJsonBodyHandler<>(jsonMapper, "PDND-SERVICES",
      PdndServicesErrorDTO.class, PdndServicesErrorDTOMapper::map)
    );

    ApiClient apiClient = new ApiClient(restClient);
    apiClient.setBasePath(clientConfig.getBaseUrl());
    apiClient.setBearerToken(tokenHolder::get);

    this.pdndApi = new P4paPdndApi(apiClient);
  }

  @PreDestroy
  public void unload() {tokenHolder.remove();
  }

  public P4paPdndApi getP4paPdndApiByApiKey(String accessToken) {
    return getApi(accessToken, pdndApi);
  }

  private <T> T getApi(String accessToken, T api) {
    tokenHolder.set(accessToken);
    return api;
  }

}
