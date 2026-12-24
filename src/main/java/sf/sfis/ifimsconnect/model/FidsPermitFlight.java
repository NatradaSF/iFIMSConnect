package sf.sfis.ifimsconnect.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/** Legacy API payload. Ownership is persisted on FIDS_AFTTAB. */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class FidsPermitFlight implements Serializable {
	private static final long serialVersionUID = 1L;

	private String id;

	private BigDecimal flightId;

	@Builder.Default
	private String masterOrCs = "M";

	private LocalDateTime permitDate;

	private String createdBy;

	private LocalDateTime createdDate;

	private String updatedBy;

	private LocalDateTime updatedDate;

	@JsonBackReference
	@ToString.Exclude
	private FidsPermit fidsPermit;

	@JsonIgnoreProperties({ "permitFlights", "documents", "services", "flightReleases", "trainingFlights",
			"announcements", "payments", "aircraft", "airlinePayment", "releaseCondition" })
	@ToString.Exclude
	private FidsAfttab fidsAfttab;
}
