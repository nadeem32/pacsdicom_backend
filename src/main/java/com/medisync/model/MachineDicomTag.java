package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "machine_dicom_tags")
@Data
public class MachineDicomTag {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "machine_id", nullable = false, length = 50)
    private String machineId;

    @Column(name = "dicom_tag_id", nullable = false, length = 50)
    private String dicomTagId;

    @Column(length = 20)
    private String vr;

    @Column(length = 255)
    private String comments;

    @Column(name = "default_value", length = 100)
    private String defaultValue;

    @Column(name = "is_empty")
    private Boolean isEmpty = false;

    @Column(name = "value_source", length = 50)
    private String valueSource = "Static"; // Static, DB, Predb, Postdb

    @Column(name = "db_column_name", length = 100)
    private String dbColumnName;

    @Column(name = "predb_static_value", length = 255)
    private String predbStaticValue;

    @Column(name = "postdb_static_value", length = 255)
    private String postdbStaticValue;

    @Column(name = "concat_symbol", length = 10)
    private String concatSymbol;

    @Column(name = "active_for_worklist")
    private Boolean activeForWorklist = false;
}
