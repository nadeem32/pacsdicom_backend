package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "dicom_tags")
@Data
public class DicomTag {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "dicom_tag_id", nullable = false, length = 50)
    private String dicomTagId;

    @Column(length = 20)
    private String vr;

    @Column(name = "default_value", length = 100)
    private String defaultValue;

    @Column(length = 255)
    private String comments;

    private Boolean active = true;

    @Column(name = "empty_tag")
    private Boolean emptyTag = false;
}
