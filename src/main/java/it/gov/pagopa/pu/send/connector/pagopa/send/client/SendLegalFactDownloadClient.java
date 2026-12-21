package it.gov.pagopa.pu.send.connector.pagopa.send.client;

import it.gov.pagopa.pu.send.config.rest.HttpClientErrorJsonBodyHandler;
import it.gov.pagopa.pu.send.connector.pagopa.send.config.PagopaSendApiClientConfig;
import it.gov.pagopa.send.dto.generated.LegalFactDownloadMetadataResponseDTO;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Objects;

@Service
public class SendLegalFactDownloadClient {

  private final RestClient restClient;

  public SendLegalFactDownloadClient(
    RestClient.Builder restClientBuilder,
    PagopaSendApiClientConfig clientConfig
  ) {
    this.restClient = clientConfig.buildRestClient(restClientBuilder, HttpClientErrorJsonBodyHandler.statusOnly("SEND-LEGAL-FACT-DOWNLOAD"));
  }

  public byte[] downloadLegalFact(LegalFactDownloadMetadataResponseDTO legalFactDownloadMetadata) {
    return restClient.get()
      .uri(Objects.requireNonNull(legalFactDownloadMetadata.getUrl()))
      .retrieve()
      .body(byte[].class);
  }
}
