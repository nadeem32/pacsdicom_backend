package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.OffsetDateTime;

@Entity
@Table(name = "machines")
@Data
public class Machine {

    @Id
    @Column(length = 50)
    private String id; // Scanner ID, e.g., 'MC-101'

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 10)
    private String modality; // Code referencing modalities.code

    @Column(name = "ip_address", nullable = false, length = 45)
    private String ipAddress;

    @Column(nullable = false)
    private Integer port;

    @Column(nullable = false, length = 50)
    private String aetitle;

    @Column(length = 100)
    private String location;

    @Column(length = 20)
    private String status = "Active"; // 'Active', 'Maintenance', 'Inactive'

    @Column(name = "model_name", length = 100)
    private String modelName;

    @Column(name = "max_pdu_size")
    private Integer maxPduSize = 131072;

    @Column(name = "host_aetitle", length = 50)
    private String hostAetitle;

    @Column(name = "worklist_type", length = 20)
    private String worklistType = "XML";

    private Boolean active = true;

    @Column(name = "is_verbose")
    private Boolean verbose = true;

    @Column(name = "active_worklist")
    private Boolean activeWorklist = true;

    @Column(name = "worklist_folder", length = 255)
    private String worklistFolder;

    @Column(name = "received_images_folder", length = 255)
    private String receivedImagesFolder;

    @Column(name = "station_ae", length = 50)
    private String stationAe;

    @Column(length = 50)
    private String charset = "ISO_IR 100";

    @Column(name = "spsid_pattern", length = 50)
    private String spsidPattern = "SPS-{ACC}";

    @Column(name = "include_weight")
    private Boolean includeWeight = true;

    @Column(name = "include_pregnancy")
    private Boolean includePregnancy = true;

    @Column(name = "include_institution")
    private Boolean includeInstitution = true;

    @Column(name = "include_physician")
    private Boolean includePhysician = true;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
