package it.gov.pagopa.pu.send.connector.pdndservices.config;

import it.gov.pagopa.pu.pdndservices.dto.generated.PdndServiceType;
import it.gov.pagopa.pu.send.config.json.JsonConfig;
import it.gov.pagopa.pu.send.connector.BaseApiHolderTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PagopaPdndApisHolderTest extends BaseApiHolderTest {

  private PagopaPdndApisHolder apisHolder;
  private PagopaPdndApiClientConfig apiClientConfig;

  @BeforeEach
  void setUp() {
    apiClientConfig = PagopaPdndApiClientConfig.builder()
      .baseUrl("http://example.com")
      .maxAttempts(3)
      .printBodyWhenError(true)
      .build();
    apisHolder = new PagopaPdndApisHolder(apiClientConfig, restClientBuilder, new JsonConfig().objectMapperJackson3());

    verifyApplicationNameConfiguration(apisHolder.getP4paPdndApiByApiKey(null));
  }

  @Test
  void testRetryConfiguration() {
    assertRetry(apiClientConfig,
      token -> apisHolder.getP4paPdndApiByApiKey(token)
        .getVoucherToken(PdndServiceType.SEND, 1L, "subUnitCode")
    );
  }

  @Test
  void testClientErrorHandling() {
    assertClientErrorTranscodedWithoutRetry(token -> apisHolder.getP4paPdndApiByApiKey(token)
        .getVoucherToken(PdndServiceType.SEND, 1L, "subUnitCode")
    );
  }

  @Test
  void whenGetPagopaPdndApiThenAuthenticationShouldBeSetInThreadSafeMode() throws InterruptedException {
    assertAuthenticationShouldBeSetInThreadSafeMode(
      token -> apisHolder.getP4paPdndApiByApiKey(token)
        .getVoucherToken(PdndServiceType.SEND, 1L, "subUnitCode"),
      apisHolder::unload);
  }
}
