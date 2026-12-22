package it.gov.pagopa.pu.send.connector.pagopa.send.client;

import it.gov.pagopa.pu.send.config.rest.HttpClientErrorJsonBodyHandler;
import it.gov.pagopa.pu.send.connector.pagopa.send.config.PagopaSendApiClientConfig;
import it.gov.pagopa.pu.send.dto.DocumentDTO;
import it.gov.pagopa.pu.send.exception.UploadFileException;
import it.gov.pagopa.pu.send.utils.ErrorCodeConstants;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.Optional;

@Service
public class SendUploadClient {

  private final RestClient restClient;

  public SendUploadClient(
    RestClient.Builder restClientBuilder,
    PagopaSendApiClientConfig clientConfig
  ){
    this.restClient = clientConfig.buildRestClient(restClientBuilder, HttpClientErrorJsonBodyHandler.statusOnly("SEND-UPLOAD"));
  }

  public Optional<String> upload(DocumentDTO doc, byte[] fileBytes) {
    try {
      ResponseEntity<String> response = restClient
        .method(HttpMethod.valueOf(doc.getHttpMethod()))
        .uri(URI.create(doc.getUrl()))
        .body(fileBytes)
        .contentType(MediaType.valueOf(doc.getContentType()))
        .header("x-amz-meta-secret", doc.getSecret())
        .header("x-amz-checksum-sha256", doc.getDigest())
        .retrieve().toEntity(String.class);

      if(response.getStatusCode().is2xxSuccessful()) {
        return Optional.ofNullable(response.getHeaders().getFirst("x-amz-version-id"));
      } else {
        throw new UploadFileException(ErrorCodeConstants.ERROR_CODE_UPLOAD_ERROR, "Something went wrong while uploading file to send: " + doc.getFileName() + ". " + response.getStatusCode());
      }
    } catch (HttpStatusCodeException e) {
      throw new UploadFileException(ErrorCodeConstants.ERROR_CODE_UPLOAD_ERROR, "Something went wrong while uploading file to send: " + doc.getFileName() + ". " + e.getStatusCode());
    }
  }
}
