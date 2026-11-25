package sf.sfis.ifimsconnect.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import sf.sfis.ifimsconnect.model.FidsAfttab;

@Repository
public interface FidsAfttabRepository extends JpaRepository<FidsAfttab, BigDecimal> {
    @Query("""
        select f from FidsAfttab f
        where trim(f.fltn) = :fltn and trim(f.alc2) = :alc2 and trim(f.alc3) = :alc3
          and trim(f.act5) = :act5 and replace(trim(f.regn), '-', '') = :regn
        """)
    List<FidsAfttab> findPermitFlights(@Param("fltn") String fltn, @Param("alc2") String alc2,
            @Param("alc3") String alc3, @Param("act5") String act5, @Param("regn") String regn);
}
