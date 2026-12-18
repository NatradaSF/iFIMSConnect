package sf.sfis.ifimsconnect.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Entity
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "FIDS_PERMIT_FLIGHT")
public class FidsPermitFlight implements Serializable {
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "ID", length = 36, nullable = false, updatable = false)
	private String id;

	@Column(name = "URNO")
	private BigDecimal flightId;

	@Builder.Default
	@Column(name = "MASTER_OR_CS")
	private String masterOrCs = "M";

	@Column(name = "PERMIT_DATE")
	private LocalDateTime permitDate;

	@Column(name = "PERMIT_NUMBER")
	private String permitNumber;

	@Column(name = "CREATED_USER", insertable = true, updatable = false)
	private String createdBy;

	@Column(name = "CREATED_DATE", insertable = true, updatable = false)
	private LocalDateTime createdDate;

	@Column(name = "UPDATED_USER", insertable = false, updatable = true)
	private String updatedBy;

	@Column(name = "UPDATED_DATE", insertable = false, updatable = true)
	private LocalDateTime updatedDate;

	@JsonBackReference
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ID_PERMIT", referencedColumnName = "ID")
	@ToString.Exclude
	private FidsPermit fidsPermit;

	@JsonIgnoreProperties({ "permitFlights", "documents", "services", "flightReleases", "trainingFlights",
			"announcements", "payments", "aircraft", "airlinePayment", "releaseCondition" })
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "URNO", referencedColumnName = "URNO", insertable = false, updatable = false)
	@ToString.Exclude
	private FidsAfttab fidsAfttab;
}