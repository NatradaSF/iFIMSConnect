package sf.sfis.ifimsconnect.model;

import java.io.Serializable;
import java.time.LocalDateTime;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "FIDS_PERMIT")
public class FidsPermit implements Serializable {
	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "ID", length = 36, nullable = false, updatable = false)
	private String id;

	@Column(name = "ID_HOPO", insertable = true, updatable = true)
	private String HOPO;

	@Column(name = "PERMIT_NUMBER")
	private String permitNumber;

	@Column(name = "VALID_FROM")
	private LocalDateTime validFrom;

	@Column(name = "VALID_TO")
	private LocalDateTime validTo;

	@Column(name = "DAY_OF_OPERATION")
	private String dayOfOperation;

	@Builder.Default
	@Column(name = "PERMIT_STATUS")
	private String permitStatus = "A";

	@Column(name = "REF_PERMIT_NUMBER")
	private String referencePermitNumber;

	@Column(name = "DATE_TIME_GROUP_NAME")
	private String dateTimeGroupName;

	@Column(name = "PERMIT_DATE")
	private LocalDateTime permitDate;

	@Column(name = "FPOS_FLIGHT_ID")
	private String fposFlightId;

	@Column(name = "FLIGHT_NO")
	private String flightNo;

	@Column(name = "CARRIER_IATA")
	private String carrierIata;

	@Column(name = "CARRIER_ICAO")
	private String carrierIcao;

	@Column(name = "AIRCRAFT_TYPE")
	private String aircraftType;

	@Column(name = "REGN", length = 4000)
	private String regn;

	@Column(name = "SEASON")
	private String season;

	@Column(name = "REQUEST_TYPE")
	private String requestType;

	@Column(name = "INTER_DOM")
	private String interDom;

	@Column(name = "OPERATION_CATEGORY")
	private String operationCategory;

	@Basic(fetch = FetchType.LAZY)
	@Column(name = "PERMIT_REMARK")
	private String permitRemark;

	@Basic(fetch = FetchType.LAZY)
	@Column(name = "OBLIGATION_REMARK")
	private String obligationRemark;

	@Basic(fetch = FetchType.LAZY)
	@Column(name = "USER_REMARK")
	private String userRemark;

	@Column(name = "ROUTE")
	private String route;

	@Builder.Default
	@Column(name = "DATA_SOURCE")
	private String dataSource = "FPOS";

	@Column(name = "CREATED_USER", insertable = true, updatable = false)
	private String createdBy;

	@Column(name = "CREATED_DATE", insertable = true, updatable = false)
	private LocalDateTime createdDate;

	@Column(name = "UPDATED_USER", insertable = false, updatable = true)
	private String updatedBy;

	@Column(name = "UPDATED_DATE", insertable = false, updatable = true)
	private LocalDateTime updatedDate;
}
