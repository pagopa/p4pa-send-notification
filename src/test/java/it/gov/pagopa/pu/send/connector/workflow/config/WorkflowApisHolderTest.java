package it.gov.pagopa.pu.send.connector.workflow.config;

import it.gov.pagopa.pu.send.config.json.JsonConfig;
import it.gov.pagopa.pu.send.connector.BaseApiHolderTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkflowApisHolderTest extends BaseApiHolderTest {

    private WorkflowApisHolder apisHolder;
    private WorkflowApiClientConfig apiClientConfig;

    @BeforeEach
    void init() {
        apiClientConfig = WorkflowApiClientConfig.builder()
          .baseUrl("http://example.com")
          .maxAttempts(3)
          .printBodyWhenError(true)
          .build();
        apisHolder = new WorkflowApisHolder(apiClientConfig, restClientBuilder, new JsonConfig().objectMapperJackson3());

      verifyApplicationNameConfiguration(apisHolder.getSendNotificationApi(null));
    }

  @Test
  void testRetryConfiguration() {
    assertRetry(apiClientConfig,
      accessToken -> apisHolder.getSendNotificationApi(accessToken)
        .sendNotificationProcess("sendNotificationId")
    );
  }

  @Test
  void testClientErrorHandling() {
    assertClientErrorTranscodedWithoutRetry(accessToken -> apisHolder.getSendNotificationApi(accessToken)
        .sendNotificationProcess("sendNotificationId")
    );
  }

    @Test
    void whenSendNotificationApiThenAuthenticationShouldBeSetInThreadSafeMode() throws InterruptedException {
        assertAuthenticationShouldBeSetInThreadSafeMode(
                accessToken -> apisHolder.getSendNotificationApi(accessToken)
                  .sendNotificationProcess("sendNotificationId"),
                apisHolder::unload);
    }

}
