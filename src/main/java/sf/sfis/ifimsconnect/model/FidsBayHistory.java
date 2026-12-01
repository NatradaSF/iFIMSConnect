package sf.sfis.ifimsconnect.model;

import java.io.Serializable;
import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

@Entity
@Data
@Table(name = "FIDS_BAY_HISTORY")
public class FidsBayHistory implements Serializable {
	private static final long serialVersionUID = 1L;
	@Id
	@Column(name = "URNO", length = 20)
	private String urno;
	
	@Column(name = "UPDATE_TIME", length = 6)
	private OffsetDateTime updateTime;

	@Column(name = "NEWPSTA", length = 20)
	private String newpsta;

	@Column(name = "OLDPSTA", length = 20)
	private String oldpsta;

	@Column(name = "NEWPSTD", length = 20)
	private String newpstd;

	@Column(name = "OLDPSTD", length = 20)
	private String oldpstd;

	@Column(name = "FLNO", length = 9)
	private String flno;

	@Column(name = "HOPO", length = 3)
	private String hopo;
}