package it.gov.pagopa.pu.send.connector.debtpositions.client;

import it.gov.pagopa.pu.debtpositions.dto.generated.DebtPositionDTO;
import it.gov.pagopa.pu.send.connector.debtpositions.config.DebtPositionApisHolder;
import it.gov.pagopa.pu.send.utils.Constants;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Objects;

@Service
public class DebtPositionApiClient {

  private final DebtPositionApisHolder debtPositionApisHolder;

  public DebtPositionApiClient(DebtPositionApisHolder debtPositionApisHolder) {
    this.debtPositionApisHolder = debtPositionApisHolder;
  }

  public DebtPositionDTO findDebtPositionByInstallment(Long organizationId, String nav, String accessToken) {
      List<DebtPositionDTO> debtPositions = Objects.requireNonNull(debtPositionApisHolder.getDebtPositionApi(accessToken)
        .getDebtPositionsByOrganizationIdAndNav(organizationId, nav, Constants.ORDINARY_DEBT_POSITION_ORIGINS));
     if(CollectionUtils.isEmpty(debtPositions)){
       return null;
     } else {
       return debtPositions.getFirst();
     }
  }

}
