package sf.sfis.ifimsconnect.model;

import java.io.Serializable;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnore;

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
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Entity
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "FIDS_PERMIT_VER_LEG")
public class FidsPermitVerLeg implements Serializable {
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "ID", length = 40, nullable = false, updatable = false)
	private String id;

	@JsonIgnore
	@EqualsAndHashCode.Exclude
	@ToString.Exclude
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ID_PERMIT_VER_FLT", referencedColumnName = "ID")
	private FidsPermitVerFlt fidsPermitVerFlt;

	@Column(name = "ID_HOPO", length = 4)
	private String hopo;

	@Column(name = "LEG_SEQUENCE")
	private Integer legSequence;

	@JsonAlias("depAiportCodeIata")
	@Column(name = "DEP_AIRPORT_CODE_IATA", length = 3, columnDefinition = "CHAR(3 BYTE)")
	private String depAirportCodeIata;

	@JsonAlias("depAiportCodeIcao")
	@Column(name = "DEP_AIRPORT_CODE_ICAO", length = 4, columnDefinition = "CHAR(4 BYTE)")
	private String depAirportCodeIcao;

	@Column(name = "DEP_TIME", length = 4, columnDefinition = "CHAR(4 BYTE)")
	private String depTime;

	@Column(name = "DEP_NEXT_DAY")
	private Integer depNextDay;

	@JsonAlias("arrAiportCodeIata")
	@Column(name = "ARR_AIRPORT_CODE_IATA", length = 3, columnDefinition = "CHAR(3 BYTE)")
	private String arrAirportCodeIata;

	@JsonAlias("arrAiportCodeIcao")
	@Column(name = "ARR_AIRPORT_CODE_ICAO", length = 4, columnDefinition = "CHAR(4 BYTE)")
	private String arrAirportCodeIcao;

	@Column(name = "ARR_TIME", length = 4, columnDefinition = "CHAR(4 BYTE)")
	private String arrTime;

	@Column(name = "ARR_NEXT_DAY")
	private Integer arrNextDay;

	@Column(name = "DATA_SOURCE", length = 20)
	private String dataSource = "FPOS";

	@Column(name = "CREATED_DATE", columnDefinition = "DATE", updatable = false)
	private LocalDateTime createdDate;

	@Column(name = "CREATED_USER", length = 32, updatable = false)
	private String createdBy;

	@Column(name = "UPDATED_DATE", columnDefinition = "DATE")
	private LocalDateTime updatedDate;

	@Column(name = "UPDATED_USER", length = 32)
	private String updatedBy;
}
