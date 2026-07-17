package com.medisync.service;

import com.medisync.model.Machine;
import com.medisync.model.MachineCptLink;
import com.medisync.model.Patient;
import com.medisync.model.PatientOrder;
import com.medisync.model.Study;
import com.medisync.model.TestSetup;
import com.medisync.repository.MachineCptLinkRepository;
import com.medisync.repository.MachineRepository;
import com.medisync.repository.PatientRepository;
import com.medisync.repository.StudyRepository;
import com.medisync.repository.TestSetupRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

import com.medisync.model.MachineDicomTag;
import com.medisync.model.DicomSubTag;
import com.medisync.model.DicomTag;
import com.medisync.repository.MachineDicomTagRepository;
import com.medisync.repository.DicomSubTagRepository;
import com.medisync.repository.DicomTagRepository;
import java.util.stream.Collectors;

@Service
public class WorklistFileService {

    @Autowired
    private MachineRepository machineRepository;

    @Autowired
    private MachineCptLinkRepository machineCptLinkRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private StudyRepository studyRepository;

    @Autowired
    private TestSetupRepository testSetupRepository;

    @Autowired
    private MachineDicomTagRepository machineDicomTagRepository;

    @Autowired
    private DicomSubTagRepository dicomSubTagRepository;

    @Autowired
    private DicomTagRepository dicomTagRepository;

    public void generateWorklistFiles(PatientOrder order) {
        if (order == null) return;

        // Fetch patient details
        Patient patient = patientRepository.findByMrn(order.getPatientMrn()).orElse(null);

        // Fetch all target machines:
        Set<Machine> targets = new HashSet<>();

        // 1. Direct machine assignment
        if (order.getMachineId() != null && !order.getMachineId().trim().isEmpty()) {
            machineRepository.findById(order.getMachineId()).ifPresent(targets::add);
        }

        // 2. Broadcast mapped machines via CPT code
        List<MachineCptLink> links = machineCptLinkRepository.findByCptCodeAndStatus(order.getCptCode(), "Active");
        for (MachineCptLink link : links) {
            machineRepository.findById(link.getMachineId()).ifPresent(targets::add);
        }

        // Generate files for each machine
        for (Machine machine : targets) {
            if (machine.getWorklistFolder() == null || machine.getWorklistFolder().trim().isEmpty()) {
                continue;
            }

            if ("XML".equalsIgnoreCase(machine.getWorklistType())) {
                writeXmlFile(machine, order, patient);
            }
        }
    }

    public void generateWorklistFileForTest(Machine machine, PatientOrder order, Patient patient) {
        writeXmlFile(machine, order, patient);
    }

    private void writeXmlFile(Machine machine, PatientOrder order, Patient patient) {
        try {
            // Fetch associated study for StudyInstanceUID
            Optional<Study> optStudy = studyRepository.findById(order.getAccession());
            String studyUid = optStudy.map(Study::getStudyInstanceUid)
                    .orElse("1.2.826.0.1.3680043.8.1963." + System.currentTimeMillis() + "." + ((int)(Math.random() * 100000)));

            // Fetch test setup
            Optional<TestSetup> optTest = testSetupRepository.findById(order.getCptCode());
            String procedureDesc = optTest.map(TestSetup::getName).orElse("General Modality Procedure");
            String codeMeaning = procedureDesc;
            String cptCode = order.getCptCode();

            // Calculate age
            int age = 0;
            if (patient != null && patient.getDob() != null) {
                age = java.time.Period.between(patient.getDob(), LocalDate.now()).getYears();
            }

            // Map gender
            String dicomSex = "O";
            if (patient != null && patient.getGender() != null) {
                String g = patient.getGender().trim().toLowerCase();
                if (g.startsWith("m")) {
                    dicomSex = "M";
                } else if (g.startsWith("f")) {
                    dicomSex = "F";
                }
            }

            // Formatter for Dates & Times
            DateTimeFormatter daFormatter = DateTimeFormatter.ofPattern("yyyyMMdd");
            DateTimeFormatter tmFormatter = DateTimeFormatter.ofPattern("HHmmss");

            String patientDob = "";
            if (patient != null && patient.getDob() != null) {
                patientDob = patient.getDob().format(daFormatter);
            }

            String schDate = order.getScheduledDateTime().toLocalDate().format(daFormatter);
            String schTime = order.getScheduledDateTime().toLocalTime().format(tmFormatter);

            // Verify and create machine-wise directory inside the configured worklist folder
            File rootFolder = new File(machine.getWorklistFolder());
            File machineFolder = new File(rootFolder, machine.getId());
            if (!machineFolder.exists()) {
                machineFolder.mkdirs();
            }

            // Prepare XML structure matching user's template
            StringBuilder xml = new StringBuilder();
            xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            xml.append("<dicom>\n");
            xml.append("<!-- Specific Character Set -->\n");
            xml.append("<attr vr=\"CS\" tag=\"00080005\">").append(escapeXml(machine.getCharset() != null ? machine.getCharset() : "ISO_IR 100")).append("</attr>\n");
            xml.append("<!-- Accession Number -->\n");
            xml.append("<attr vr=\"SH\" tag=\"00080050\">").append(escapeXml(order.getAccession())).append("</attr>\n");
            xml.append("<!-- Referring Physicians Name -->\n");
            xml.append("<attr vr=\"PN\" tag=\"00080090\"></attr>\n");
            xml.append("<!-- Referenced Study Sequence -->\n");
            xml.append("<attr vr=\"SQ\" tag=\"00081110\"/>\n");
            xml.append("<!-- Referenced Patient Sequence -->\n");
            xml.append("<attr vr=\"SQ\" tag=\"00081120\"/>\n");
            xml.append("<!-- Patients Name -->\n");
            xml.append("<attr vr=\"PN\" tag=\"00100010\">").append(escapeXml(patient != null ? patient.getName() : "Unknown")).append("</attr>\n");
            xml.append("<!-- Patient ID -->\n");
            xml.append("<attr vr=\"LO\" tag=\"00100020\">").append(escapeXml(order.getPatientMrn())).append("</attr>\n");
            xml.append("<!-- Patients Birth Date -->\n");
            xml.append("<attr vr=\"DA\" tag=\"00100030\">").append(escapeXml(patientDob)).append("</attr>\n");
            xml.append("<!-- Patients Sex -->\n");
            xml.append("<attr vr=\"CS\" tag=\"00100040\">").append(escapeXml(dicomSex)).append("</attr>\n");
            xml.append("<!-- Patients Age -->\n");
            xml.append("<attr vr=\"AS\" tag=\"00101010\">").append(age).append("</attr>\n");
            xml.append("<!-- Patients Weight -->\n");
            xml.append("<attr vr=\"DS\" tag=\"00101030\">0</attr>\n");
            xml.append("<!-- Medical Alerts -->\n");
            xml.append("<attr vr=\"LO\" tag=\"00102000\"></attr>\n");
            xml.append("<!-- Contrast Allergies -->\n");
            xml.append("<attr vr=\"LO\" tag=\"00102110\"></attr>\n");
            xml.append("<!-- Pregnancy Status -->\n");
            xml.append("<attr vr=\"US\" tag=\"001021C0\"></attr>\n");
            xml.append("<!-- Study Instance UID -->\n");
            xml.append("<attr vr=\"UI\" tag=\"0020000D\">").append(escapeXml(studyUid)).append("</attr>\n");
            xml.append("<!-- Requesting Physicians Name -->\n");
            xml.append("<attr vr=\"PN\" tag=\"00321032\"></attr>\n");
            xml.append("<!-- Requested Procedure Description -->\n");
            xml.append("<attr vr=\"LO\" tag=\"00321060\">").append(escapeXml(procedureDesc)).append("</attr>\n");
            xml.append("<!-- Requested Procedure Code Sequence -->\n");
            xml.append("<attr vr=\"SQ\" tag=\"00321064\">\n");
            xml.append("<item>\n");
            xml.append("<!-- Code Value -->\n");
            xml.append("<attr vr=\"SH\" tag=\"00080100\">").append(escapeXml(cptCode)).append("</attr>\n");
            xml.append("<!-- Coding Scheme Designator -->\n");
            xml.append("<attr vr=\"SH\" tag=\"00080102\">IMAGEACTION</attr>\n");
            xml.append("<!-- Code Meaning -->\n");
            xml.append("<attr vr=\"LO\" tag=\"00080104\">").append(escapeXml(codeMeaning)).append("</attr>\n");
            xml.append("</item>\n");
            xml.append("</attr>\n");
            xml.append("<!-- Admission ID -->\n");
            xml.append("<attr vr=\"LO\" tag=\"00380010\"></attr>\n");
            xml.append("<!-- Special Needs -->\n");
            xml.append("<attr vr=\"LO\" tag=\"00380050\"></attr>\n");
            xml.append("<!-- Current Patient Location -->\n");
            xml.append("<attr vr=\"LO\" tag=\"00380300\"></attr>\n");
            xml.append("<!-- Patient State -->\n");
            xml.append("<attr vr=\"LO\" tag=\"00380500\"></attr>\n");
            
            xml.append("<!-- Scheduled Procedure Step Sequence -->\n");
            xml.append("<attr vr=\"SQ\" tag=\"00400100\">\n");
            xml.append("<item>\n");
            xml.append("<!-- Modality -->\n");
            xml.append("<attr vr=\"CS\" tag=\"00080060\">").append(escapeXml(machine.getModality())).append("</attr>\n");
            xml.append("<!-- Requested Contrast Agent -->\n");
            xml.append("<attr vr=\"LO\" tag=\"00321070\"></attr>\n");
            xml.append("<!-- Scheduled Station AE Title -->\n");
            xml.append("<attr vr=\"AE\" tag=\"00400001\">").append(escapeXml(machine.getStationAe() != null ? machine.getStationAe() : machine.getAetitle())).append("</attr>\n");
            xml.append("<!-- Body Part Examined -->\n");
            xml.append("<attr vr=\"CS\" tag=\"00180015\">").append(escapeXml(procedureDesc)).append("</attr>\n");
            xml.append("<!-- Scheduled Procedure Step Start Date -->\n");
            xml.append("<attr vr=\"DA\" tag=\"00400002\">").append(escapeXml(schDate)).append("</attr>\n");
            xml.append("<!-- Scheduled Procedure Step Start Time -->\n");
            xml.append("<attr vr=\"TM\" tag=\"00400003\">").append(escapeXml(schTime)).append("</attr>\n");
            xml.append("<!-- Scheduled Performing Physicians Name -->\n");
            xml.append("<attr vr=\"PN\" tag=\"00400006\"></attr>\n");
            xml.append("<!-- Scheduled Procedure Step Description -->\n");
            xml.append("<attr vr=\"LO\" tag=\"00400007\">").append(escapeXml(procedureDesc)).append("</attr>\n");
            xml.append("<!-- Scheduled Protocol Code Sequence -->\n");
            xml.append("<attr vr=\"SQ\" tag=\"00400008\">\n");
            xml.append("<item>\n");
            xml.append("</item>\n");
            xml.append("</attr>\n");
            xml.append("<!-- Scheduled Procedure Step ID -->\n");
            xml.append("<attr vr=\"SH\" tag=\"00400009\">").append(escapeXml(cptCode)).append("</attr>\n");
            xml.append("<!-- Scheduled Station Name -->\n");
            xml.append("<attr vr=\"SH\" tag=\"00400010\"></attr>\n");
            xml.append("<!-- Scheduled Procedure Step Location -->\n");
            xml.append("<attr vr=\"SH\" tag=\"00400011\"></attr>\n");
            xml.append("<!-- Pre-Medication -->\n");
            xml.append("<attr vr=\"LO\" tag=\"00400012\"></attr>\n");
            xml.append("<!-- Scheduled Procedure Step Status -->\n");
            xml.append("<attr vr=\"CS\" tag=\"00400020\"></attr>\n");
            xml.append("</item>\n");
            xml.append("</attr>\n");

            xml.append("<!-- Requested Procedure ID -->\n");
            xml.append("<attr vr=\"SH\" tag=\"00401001\">").append(escapeXml(cptCode)).append("</attr>\n");
            xml.append("<!-- Requested Procedure Priority -->\n");
            xml.append("<attr vr=\"SH\" tag=\"00401003\"></attr>\n");
            xml.append("<!-- Patient Transport Arrangements -->\n");
            xml.append("<attr vr=\"LO\" tag=\"00401004\"></attr>\n");
            xml.append("<!-- STATIC RENAL SCAN:SPECT WITH DMSA -->\n");
            xml.append("<attr vr=\"LO\" tag=\"00200010\"></attr>\n");
            // 9. Append dynamic machine DICOM tags & sub-tags from DB configuration
            try {
                List<MachineDicomTag> activeTags = machineDicomTagRepository.findByMachineId(machine.getId()).stream()
                        .filter(t -> t.getActiveForWorklist() != null && t.getActiveForWorklist())
                        .collect(Collectors.toList());

                for (MachineDicomTag tag : activeTags) {
                    String tagId = tag.getDicomTagId();
                    if ("00080005".equals(tagId) || "00080050".equals(tagId) || "00100010".equals(tagId) || 
                        "00100020".equals(tagId) || "00100030".equals(tagId) || "00100040".equals(tagId) || 
                        "0020000D".equals(tagId) || "00321060".equals(tagId)) {
                        continue;
                    }

                    if ("SQ".equalsIgnoreCase(tag.getVr())) {
                        xml.append("<!-- Dynamic Sequence Tag ").append(tagId).append(" -->\n");
                        xml.append("<attr vr=\"SQ\" tag=\"").append(tagId).append("\">\n");
                        xml.append("<item>\n");
                        List<DicomSubTag> subTags = dicomSubTagRepository.findByParentTagId(tagId).stream()
                                .filter(s -> s.getActive() != null && s.getActive())
                                .collect(Collectors.toList());

                        for (DicomSubTag sub : subTags) {
                            Optional<DicomTag> dtOpt = dicomTagRepository.findByDicomTagId(sub.getChildTagId());
                            String subVr = dtOpt.map(DicomTag::getVr).orElse("LO");
                            String subVal = dtOpt.map(DicomTag::getDefaultValue).orElse("");

                            if ("00080060".equals(sub.getChildTagId())) {
                                subVal = machine.getModality();
                            } else if ("00400001".equals(sub.getChildTagId())) {
                                subVal = machine.getStationAe() != null ? machine.getStationAe() : machine.getAetitle();
                            }

                            xml.append("<!-- Sub-tag -->\n");
                            xml.append("<attr vr=\"").append(subVr).append("\" tag=\"").append(sub.getChildTagId()).append("\">").append(escapeXml(subVal)).append("</attr>\n");
                        }
                        xml.append("</item>\n");
                        xml.append("</attr>\n");
                    } else {
                        String val = "";
                        if (tag.getIsEmpty() != null && tag.getIsEmpty()) {
                            val = "";
                        } else if ("Static".equalsIgnoreCase(tag.getValueSource())) {
                            val = tag.getDefaultValue();
                        } else if ("DB".equalsIgnoreCase(tag.getValueSource())) {
                            String col = tag.getDbColumnName();
                            if ("patientName".equalsIgnoreCase(col)) {
                                val = patient != null ? patient.getName() : "";
                            } else if ("mrn".equalsIgnoreCase(col)) {
                                val = patient != null ? patient.getMrn() : "";
                            } else if ("gender".equalsIgnoreCase(col)) {
                                val = patient != null ? patient.getGender() : "";
                            } else if ("dob".equalsIgnoreCase(col)) {
                                val = (patient != null && patient.getDob() != null) ? patient.getDob().format(daFormatter) : "";
                            } else if ("accession".equalsIgnoreCase(col)) {
                                val = order != null ? order.getAccession() : "";
                            } else if ("modality".equalsIgnoreCase(col)) {
                                val = machine.getModality();
                            } else {
                                val = tag.getDefaultValue();
                            }
                        } else {
                            val = tag.getDefaultValue();
                        }
                        if (val == null) val = "";

                        xml.append("<!-- Dynamic Tag ").append(tagId).append(" -->\n");
                        xml.append("<attr vr=\"").append(tag.getVr()).append("\" tag=\"").append(tagId).append("\">").append(escapeXml(val)).append("</attr>\n");
                    }
                }
            } catch (Exception ex) {
                System.err.println("Error appending dynamic machine tags: " + ex.getMessage());
            }

            xml.append("</dicom>\n");

            // Write to file
            File file = new File(machineFolder, order.getAccession() + ".xml");
            try (FileWriter writer = new FileWriter(file, StandardCharsets.UTF_8)) {
                writer.write(xml.toString());
            }
            System.out.println("Generated DICOM XML worklist for machine " + machine.getId() + " at: " + file.getAbsolutePath());
        } catch (Exception e) {
            System.err.println("Error generating DICOM XML worklist for machine " + machine.getId() + ": " + e.getMessage());
        }
    }

    public void generateTestWorklistFile(Machine machine) {
        if (machine == null || machine.getWorklistFolder() == null || machine.getWorklistFolder().trim().isEmpty()) {
            return;
        }
        
        try {
            File rootFolder = new File(machine.getWorklistFolder());
            File machineFolder = new File(rootFolder, machine.getId());
            if (!machineFolder.exists()) {
                machineFolder.mkdirs();
            }

            StringBuilder xml = new StringBuilder();
            xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            xml.append("<dicom>\n");
            xml.append("<!-- Specific Character Set -->\n");
            xml.append("<attr vr=\"CS\" tag=\"00080005\">").append(escapeXml(machine.getCharset() != null ? machine.getCharset() : "ISO_IR 100")).append("</attr>\n");
            xml.append("<!-- Accession Number -->\n");
            xml.append("<attr vr=\"SH\" tag=\"00080050\">TEST-ACCESSION</attr>\n");
            xml.append("<!-- Patients Name -->\n");
            xml.append("<attr vr=\"PN\" tag=\"00100010\">TEST^PATIENT</attr>\n");
            xml.append("<!-- Patient ID -->\n");
            xml.append("<attr vr=\"LO\" tag=\"00100020\">TEST-MRN-999</attr>\n");
            xml.append("<!-- Patients Birth Date -->\n");
            xml.append("<attr vr=\"DA\" tag=\"00100030\">19800101</attr>\n");
            xml.append("<!-- Patients Sex -->\n");
            xml.append("<attr vr=\"CS\" tag=\"00100040\">M</attr>\n");
            xml.append("<!-- Patients Age -->\n");
            xml.append("<attr vr=\"AS\" tag=\"00101010\">46Y</attr>\n");
            xml.append("<!-- Study Instance UID -->\n");
            xml.append("<attr vr=\"UI\" tag=\"0020000D\">1.2.826.0.1.3680043.8.1963.999.999</attr>\n");
            xml.append("<!-- Requested Procedure Description -->\n");
            xml.append("<attr vr=\"LO\" tag=\"00321060\">TEST PROCEDURE CONNECTION</attr>\n");
            
            xml.append("<!-- Scheduled Procedure Step Sequence -->\n");
            xml.append("<attr vr=\"SQ\" tag=\"00400100\">\n");
            xml.append("<item>\n");
            xml.append("<!-- Modality -->\n");
            xml.append("<attr vr=\"CS\" tag=\"00080060\">").append(escapeXml(machine.getModality())).append("</attr>\n");
            xml.append("<!-- Scheduled Station AE Title -->\n");
            xml.append("<attr vr=\"AE\" tag=\"00400001\">").append(escapeXml(machine.getStationAe() != null ? machine.getStationAe() : machine.getAetitle())).append("</attr>\n");
            xml.append("<!-- Scheduled Procedure Step Start Date -->\n");
            xml.append("<attr vr=\"DA\" tag=\"00400002\">").append(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))).append("</attr>\n");
            xml.append("<!-- Scheduled Procedure Step Start Time -->\n");
            xml.append("<attr vr=\"TM\" tag=\"00400003\">120000</attr>\n");
            xml.append("</item>\n");
            xml.append("</attr>\n");
            xml.append("</dicom>\n");

            File file = new File(machineFolder, "test_connection.xml");
            try (FileWriter writer = new FileWriter(file, StandardCharsets.UTF_8)) {
                writer.write(xml.toString());
            }
            System.out.println("Generated TEST DICOM XML worklist for machine " + machine.getId() + " at: " + file.getAbsolutePath());
        } catch (Exception e) {
            System.err.println("Error generating test XML worklist for machine " + machine.getId() + ": " + e.getMessage());
        }
    }

    private String escapeXml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;")
                    .replace("'", "&apos;");
    }
}
