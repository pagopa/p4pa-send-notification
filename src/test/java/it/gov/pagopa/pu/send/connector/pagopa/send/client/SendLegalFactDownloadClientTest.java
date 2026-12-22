package it.gov.pagopa.pu.send.connector.pagopa.send.client;

import it.gov.pagopa.pu.send.connector.pagopa.send.config.PagopaSendApiClientConfig;
import it.gov.pagopa.send.dto.generated.LegalFactDownloadMetadataResponseDTO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.web.client.RestClient;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;

@ExtendWith(MockitoExtension.class)
public class SendLegalFactDownloadClientTest {

  private MockRestServiceServer server;

  private SendLegalFactDownloadClient client;

  @BeforeEach
  public void setUp() {
    RestClient.Builder restClientBuilder = RestClient.builder();
    server = MockRestServiceServer.bindTo(restClientBuilder).ignoreExpectOrder(true).build();

    client = new SendLegalFactDownloadClient(
      restClientBuilder,
      PagopaSendApiClientConfig
        .builder()
        .printBodyWhenError(true)
        .build());
  }

  @AfterEach
  void clear() {
    server.verify();
    server.reset();
  }

  @Test
  void whenDownloadLegalFactThenReturnsFileBytes() {
    // Given
    String url = "http://localhost:8080/legal-fact-download";
    LegalFactDownloadMetadataResponseDTO legalFactDownloadMetadataResponseDTO = new LegalFactDownloadMetadataResponseDTO();
    legalFactDownloadMetadataResponseDTO.setUrl(url);

    byte[] fileBytes = "TEST FILE HASH P4PA SEND".getBytes();

    server.expect(requestTo(url))
      .andExpect(method(HttpMethod.GET))
      .andRespond(MockRestResponseCreators.withSuccess(fileBytes, MediaType.APPLICATION_OCTET_STREAM));

    // When
    byte[] result = client.downloadLegalFact(legalFactDownloadMetadataResponseDTO);

    // Then
    Assertions.assertArrayEquals(fileBytes, result);
  }
}
