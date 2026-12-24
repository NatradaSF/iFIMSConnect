package sf.sfis.ifimsconnect.service;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class FidsPermitReconciliationService {
    private final NormalizedPermitStore store;
    private final TransactionTemplate transactions;
    private final Set<BigDecimal> pending=ConcurrentHashMap.newKeySet();
    public void reconcileOrRetry(BigDecimal flightId) {
        if(flightId==null)return;
        try {
            transactions.executeWithoutResult(status->store.reconcileUrno(flightId));
            pending.remove(flightId);
        } catch(RuntimeException error) {
            pending.add(flightId);
            log.error("Permit reconciliation failed for URNO {}; will retry",flightId,error);
        }
    }
    @Scheduled(fixedDelay=30000)
    public void retryFailedFlights(){pending.stream().limit(100).toList().forEach(this::reconcileOrRetry);}
    public void reconcileImportedPermits(List<String> ids){
        for(String id:ids)transactions.executeWithoutResult(status->store.reconcile(store.read(id),"FPOS"));
    }
}
