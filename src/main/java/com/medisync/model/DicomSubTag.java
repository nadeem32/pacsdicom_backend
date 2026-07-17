package com.medisync.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "dicom_sub_tags")
@Data
public class DicomSubTag {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "parent_tag_id", nullable = false, length = 50)
    private String parentTagId;

    @Column(name = "child_tag_id", nullable = false, length = 50)
    private String childTagId;

    private Boolean active = true;
}
