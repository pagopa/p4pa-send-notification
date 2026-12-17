package it.gov.pagopa.pu.send.utils.faker;

import it.gov.pagopa.pu.send.dto.generated.Recipient;

import java.util.List;

import static it.gov.pagopa.pu.send.utils.faker.AddressFaker.buildDigitalAddress;
import static it.gov.pagopa.pu.send.utils.faker.AddressFaker.buildPhysicalAddress;
import static it.gov.pagopa.pu.send.utils.faker.PaymentFaker.buildPayment;

public class RecipientFaker {

  public static Recipient buildRecipient() {
    return Recipient.builder()
      .recipientType(Recipient.RecipientTypeEnum.fromValue("PF"))
      .taxId("BNRMHL75C06G702B")
      .denomination("ROSSI MARIO")
      .physicalAddress(buildPhysicalAddress())
      .digitalDomicile(buildDigitalAddress())
      .payments(List.of(buildPayment()))
      .build();
  }
}
