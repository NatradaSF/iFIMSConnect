package sf.sfis.ifimsconnect.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sf.sfis.ifimsconnect.model.FidsBayHistory;

public interface FidsBayHistoryRepository extends JpaRepository<FidsBayHistory, String> {
}
