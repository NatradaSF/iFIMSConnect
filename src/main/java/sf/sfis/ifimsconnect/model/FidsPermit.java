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

	// Flat legacy API fields. Database values belong to operations, legs and aircraft.
	@jakarta.persistence.Transient
	private LocalDateTime validFrom;

	@jakarta.persistence.Transient
	private LocalDateTime validTo;

	@jakarta.persistence.Transient
	private String dayOfOperation;

	@Builder.Default
	@Column(name = "PERMIT_STATUS")
	private String permitStatus = "A";

	@jakarta.persistence.Transient
	private String referencePermitNumber;

	@Column(name = "DATE_TIME_GROUP_NAME")
	private String dateTimeGroupName;

	@Column(name = "APPROVE_DATE")
	private LocalDateTime permitDate;

	@jakarta.persistence.Transient
	private String fposFlightId;

	@jakarta.persistence.Transient
	private String flightNo;

	@jakarta.persistence.Transient
	private String carrierIata;

	@jakarta.persistence.Transient
	private String carrierIcao;

	@jakarta.persistence.Transient
	private String aircraftType;

	@jakarta.persistence.Transient
	private String regn;

	@jakarta.persistence.Column(name="SEASON", length=100)
	private String season;

	@Column(name = "REQUEST_TYPE")
	private String requestType;

	@jakarta.persistence.Transient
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

	@jakarta.persistence.Transient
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
