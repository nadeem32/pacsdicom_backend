-- ===========================================================================
-- MediSync PACS/DICOM Administration System: Complete PostgreSQL DDL Schema
-- Path: Root Directory
-- File: schema.sql
-- ===========================================================================

-- Drop tables in reverse dependency order if they exist
DROP TABLE IF EXISTS audit_logs CASCADE;
DROP TABLE IF EXISTS notification_queue CASCADE;
DROP TABLE IF EXISTS reports CASCADE;
DROP TABLE IF EXISTS dicom_anonymization_records CASCADE;
DROP TABLE IF EXISTS dicom_archive_manifests CASCADE;
DROP TABLE IF EXISTS dicom_routing_manifests CASCADE;
DROP TABLE IF EXISTS image_archive_manifests CASCADE;
DROP TABLE IF EXISTS studies CASCADE;
DROP TABLE IF EXISTS patient_orders CASCADE;
DROP TABLE IF EXISTS patients CASCADE;
DROP TABLE IF EXISTS machine_cpt_links CASCADE;
DROP TABLE IF EXISTS test_setups CASCADE;
DROP TABLE IF EXISTS machines CASCADE;
DROP TABLE IF EXISTS dicom_routing_rules CASCADE;
DROP TABLE IF EXISTS dicom_sub_tags CASCADE;
DROP TABLE IF EXISTS dicom_tags CASCADE;
DROP TABLE IF EXISTS modality_sop_classes CASCADE;
DROP TABLE IF EXISTS dicom_sop_classes CASCADE;
DROP TABLE IF EXISTS modalities CASCADE;
DROP TABLE IF EXISTS role_permissions CASCADE;
DROP TABLE IF EXISTS user_accounts CASCADE;

-- Enable UUID extension
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ===========================================================================
-- 1. Security & Access Control Tables
-- ===========================================================================

CREATE TABLE user_accounts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL,
    display_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE,
    phone VARCHAR(50),
    specialty VARCHAR(100),
    cnic_card VARCHAR(50),
    status VARCHAR(20) DEFAULT 'Active',
    allowed_tabs VARCHAR(1024),
    assigned_modalities VARCHAR(512),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE role_permissions (
    id BIGSERIAL PRIMARY KEY,
    role VARCHAR(100) NOT NULL UNIQUE,
    allowed_tabs TEXT NOT NULL
);

-- ===========================================================================
-- 2. Modality & SOP Class Definitions
-- ===========================================================================

CREATE TABLE modalities (
    code VARCHAR(20) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description TEXT
);

CREATE TABLE dicom_sop_classes (
    sop_class_uid VARCHAR(120) PRIMARY KEY,
    name VARCHAR(150) NOT NULL
);

CREATE TABLE modality_sop_classes (
    id BIGSERIAL PRIMARY KEY,
    modality_code VARCHAR(20) NOT NULL REFERENCES modalities(code) ON DELETE CASCADE,
    sop_class_uid VARCHAR(120) NOT NULL REFERENCES dicom_sop_classes(sop_class_uid) ON DELETE CASCADE
);

-- ===========================================================================
-- 3. Machine Scanners & Tag Configurations
-- ===========================================================================

CREATE TABLE machines (
    machine_id VARCHAR(50) PRIMARY KEY,
    ae_title VARCHAR(64) NOT NULL,
    ip_address VARCHAR(45),
    port INTEGER,
    storage_path VARCHAR(255),
    modality_code VARCHAR(20) REFERENCES modalities(code) ON DELETE SET NULL
);

CREATE TABLE dicom_tags (
    tag_id VARCHAR(8) PRIMARY KEY,
    tag_name VARCHAR(100) NOT NULL,
    is_active BOOLEAN DEFAULT TRUE
);

CREATE TABLE dicom_sub_tags (
    tag_id VARCHAR(8) PRIMARY KEY,
    tag_name VARCHAR(100) NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    parent_tag_id VARCHAR(8) REFERENCES dicom_tags(tag_id) ON DELETE CASCADE
);

-- ===========================================================================
-- 4. Billing, Procedures & Scheduling Tables
-- ===========================================================================

CREATE TABLE test_setups (
    cpt_code VARCHAR(20) PRIMARY KEY,
    test_name VARCHAR(150) NOT NULL,
    modality_code VARCHAR(20) REFERENCES modalities(code) ON DELETE RESTRICT,
    cost NUMERIC(10,2) DEFAULT 0.00
);

CREATE TABLE machine_cpt_links (
    id SERIAL PRIMARY KEY,
    machine_id VARCHAR(50) NOT NULL REFERENCES machines(machine_id) ON DELETE CASCADE,
    cpt_code VARCHAR(20) NOT NULL REFERENCES test_setups(cpt_code) ON DELETE CASCADE
);

-- ===========================================================================
-- 5. Demographics, Patient Orders & Clinical Study Registries
-- ===========================================================================

CREATE TABLE patients (
    mrn VARCHAR(50) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    birth_date DATE,
    gender VARCHAR(10),
    phone VARCHAR(50),
    email VARCHAR(100)
);

CREATE TABLE patient_orders (
    accession VARCHAR(50) PRIMARY KEY,
    patient_mrn VARCHAR(50) NOT NULL REFERENCES patients(mrn) ON DELETE CASCADE,
    cpt_code VARCHAR(20) NOT NULL REFERENCES test_setups(cpt_code) ON DELETE RESTRICT,
    machine_id VARCHAR(50) REFERENCES machines(machine_id) ON DELETE SET NULL,
    scheduled_time TIMESTAMP WITH TIME ZONE NOT NULL,
    cost NUMERIC(10,2) DEFAULT 0.00,
    status VARCHAR(20) DEFAULT 'Scheduled'
);

CREATE TABLE studies (
    study_instance_uid VARCHAR(120) PRIMARY KEY,
    patient_mrn VARCHAR(50) NOT NULL REFERENCES patients(mrn) ON DELETE CASCADE,
    accession VARCHAR(50) REFERENCES patient_orders(accession) ON DELETE SET NULL,
    modality VARCHAR(20),
    study_date VARCHAR(30),
    description VARCHAR(255),
    status VARCHAR(30) DEFAULT 'Scheduled'
);

-- ===========================================================================
-- 6. Storage Slices, Routing Rules & Archiving Manifests
-- ===========================================================================

CREATE TABLE image_archive_manifests (
    id BIGSERIAL PRIMARY KEY,
    study_instance_uid VARCHAR(120) REFERENCES studies(study_instance_uid) ON DELETE CASCADE,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(512) NOT NULL,
    file_size_bytes BIGINT,
    accession VARCHAR(50) REFERENCES patient_orders(accession) ON DELETE CASCADE,
    received_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE dicom_routing_rules (
    id SERIAL PRIMARY KEY,
    rule_name VARCHAR(100) NOT NULL,
    modality VARCHAR(20) REFERENCES modalities(code) ON DELETE SET NULL,
    source_aet VARCHAR(64) DEFAULT '*',
    destination_folder_path VARCHAR(255) NOT NULL,
    archive_folder_path VARCHAR(255) NOT NULL,
    is_active BOOLEAN DEFAULT TRUE
);

CREATE TABLE dicom_routing_manifests (
    accession VARCHAR(50) PRIMARY KEY REFERENCES patient_orders(accession) ON DELETE CASCADE,
    modality VARCHAR(20),
    total_images_received INTEGER DEFAULT 0,
    total_images_done INTEGER DEFAULT 0,
    status VARCHAR(20),
    last_activity TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE dicom_archive_manifests (
    id BIGSERIAL PRIMARY KEY,
    accession VARCHAR(50) NOT NULL,
    study_instance_uid VARCHAR(120),
    file_name VARCHAR(255) NOT NULL,
    original_path VARCHAR(512) NOT NULL,
    archive_path VARCHAR(512) NOT NULL,
    file_size_bytes BIGINT,
    status VARCHAR(20) DEFAULT 'Archived',
    archived_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    restored_at TIMESTAMP WITH TIME ZONE
);

-- ===========================================================================
-- 7. Diagnostic Reporting & Communication Queues
-- ===========================================================================

CREATE TABLE reports (
    id BIGSERIAL PRIMARY KEY,
    accession VARCHAR(50) NOT NULL UNIQUE REFERENCES patient_orders(accession) ON DELETE CASCADE,
    patient_mrn VARCHAR(50) REFERENCES patients(mrn) ON DELETE SET NULL,
    modality VARCHAR(20),
    study_date VARCHAR(30),
    clinical_history TEXT,
    findings TEXT,
    impression TEXT,
    radiologist VARCHAR(100),
    status VARCHAR(30) DEFAULT 'Draft',
    signed_by VARCHAR(100),
    signed_at TIMESTAMP WITH TIME ZONE
);

CREATE TABLE notification_queue (
    id BIGSERIAL PRIMARY KEY,
    report_id BIGINT REFERENCES reports(id) ON DELETE CASCADE,
    patient_mrn VARCHAR(50) REFERENCES patients(mrn) ON DELETE SET NULL,
    recipient_contact VARCHAR(100) NOT NULL,
    channel VARCHAR(20) NOT NULL, -- SMS, WHATSAPP, EMAIL
    message_body TEXT NOT NULL,
    status VARCHAR(20) DEFAULT 'Pending',
    sent_at TIMESTAMP WITH TIME ZONE
);

-- ===========================================================================
-- 8. Audit Trail & Research Anonymization Registers
-- ===========================================================================

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    timestamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    actor VARCHAR(50),
    event_type VARCHAR(50) NOT NULL,
    description TEXT NOT NULL,
    ip_address VARCHAR(45),
    severity VARCHAR(20)
);

CREATE TABLE dicom_anonymization_records (
    id BIGSERIAL PRIMARY KEY,
    original_accession VARCHAR(50) NOT NULL,
    anonymized_accession VARCHAR(50) NOT NULL,
    original_patient_id VARCHAR(50),
    anonymized_patient_id VARCHAR(50),
    original_patient_name VARCHAR(150),
    anonymized_patient_name VARCHAR(150),
    disease_keyword VARCHAR(100),
    original_file_path VARCHAR(512),
    anonymized_file_path VARCHAR(512),
    anonymized_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- ===========================================================================
-- 9. Indices for Query Optimization
-- ===========================================================================

CREATE INDEX idx_user_username ON user_accounts(username);
CREATE INDEX idx_patient_name ON patients(name);
CREATE INDEX idx_order_patient_mrn ON patient_orders(patient_mrn);
CREATE INDEX idx_order_status ON patient_orders(status);
CREATE INDEX idx_study_accession ON studies(accession);
CREATE INDEX idx_study_status ON studies(status);
CREATE INDEX idx_image_manifest_accession ON image_archive_manifests(accession);
CREATE INDEX idx_archive_manifest_accession ON dicom_archive_manifests(accession);
CREATE INDEX idx_report_accession ON reports(accession);
CREATE INDEX idx_report_status ON reports(status);
CREATE INDEX idx_notification_status ON notification_queue(status);
CREATE INDEX idx_audit_event_type ON audit_logs(event_type);
CREATE INDEX idx_anon_record_accession ON dicom_anonymization_records(original_accession);

-- ===========================================================================
-- End of Schema
-- ===========================================================================
