package sf.sfis.ifimsconnect.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import sf.sfis.ifimsconnect.model.FidsAfttab;

@Repository
public interface FidsAfttabRepository extends JpaRepository<FidsAfttab, BigDecimal> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from FidsAfttab f where f.urno = :urno")
    Optional<FidsAfttab> findForUpdate(@Param("urno") BigDecimal urno);

    @Query("""
        select f from FidsAfttab f
        where trim(f.fltn) = :fltn
          and ((:alc3 <> ' ' and trim(f.alc3) = :alc3)
            or ((:alc3 = ' ' or trim(f.alc3) is null) and :alc2 <> ' ' and trim(f.alc2) = :alc2))
          and ((f.adid = 'A' and f.sibt >= :fromTime and f.sibt < :toTime)
            or (f.adid = 'D' and f.sobt >= :fromTime and f.sobt < :toTime))
        """)
    List<FidsAfttab> findPermitFlights(@Param("fltn") String fltn, @Param("alc2") String alc2,
            @Param("alc3") String alc3, @Param("fromTime") String fromTime, @Param("toTime") String toTime);
}
