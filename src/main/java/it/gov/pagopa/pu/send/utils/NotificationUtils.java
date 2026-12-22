package it.gov.pagopa.pu.send.utils;

import it.gov.pagopa.pu.send.exception.InvalidStatusException;
import it.gov.pagopa.pu.send.exception.StatusAlreadyProcessedException;

public class NotificationUtils {

  private NotificationUtils(){}

  public static <T extends Enum<T>> void validateStatus(T expectedStatus, T actualStatus){
    if(!expectedStatus.equals(actualStatus)){
      if(expectedStatus.compareTo(actualStatus) > 0){
        throw new InvalidStatusException(ErrorCodeConstants.ERROR_CODE_INVALID_NOTIFICATION_STATUS, expectedStatus, actualStatus);
      } else {
        throw new StatusAlreadyProcessedException(expectedStatus, actualStatus);
      }
    }
  }
}
