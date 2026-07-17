package com.medisync.controller;

import com.medisync.model.*;
import com.medisync.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/mwl")
@CrossOrigin(origins = "*")
public class MwlController {

    @Autowired
    private StudyRepository studyRepository;

    @Autowired
    private PatientOrderRepository orderRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private MachineRepository machineRepository;

    @Autowired
    private MachineCptLinkRepository machineCptLinkRepository;

    @GetMapping
    public ResponseEntity<?> getModalityWorklist(@RequestParam(value = "aetitle", required = false) String aetitle) {
        List<Study> scheduledStudies = studyRepository.findAll().stream()
                .filter(s -> "Scheduled".equalsIgnoreCase(s.getStatus()) || "In Progress".equalsIgnoreCase(s.getStatus()))
                .collect(Collectors.toList());

        Machine requestingMachine = null;
        if (aetitle != null && !aetitle.isEmpty()) {
            requestingMachine = machineRepository.findAll().stream()
                    .filter(m -> aetitle.equalsIgnoreCase(m.getAetitle()))
                    .findFirst().orElse(null);
            
            if (requestingMachine == null) {
                // If AETitle doesn't match any machine, return empty list
                return ResponseEntity.ok(new ArrayList<>());
            }
        }

        List<Map<String, Object>> mwlItems = new ArrayList<>();

        for (Study study : scheduledStudies) {
            PatientOrder order = orderRepository.findByAccession(study.getAccession()).orElse(null);
            if (order == null) continue;

            // If query is for a specific machine, verify if this order is broadcastable to it
            if (requestingMachine != null) {
                boolean isDirect = requestingMachine.getId().equals(order.getMachineId());
                boolean isLinked = machineCptLinkRepository.existsByMachineIdAndCptCode(requestingMachine.getId(), order.getCptCode());
                if (!isDirect && !isLinked) {
                    continue; // Skip this study/order as it is not targeted or mapped to this machine
                }
            }

            Patient patient = patientRepository.findByMrn(study.getPatientMrn()).orElse(null);
            Machine machine = (requestingMachine != null) ? requestingMachine : machineRepository.findById(order.getMachineId()).orElse(null);

            Map<String, Object> item = new HashMap<>();
            item.put("accession", study.getAccession());
            item.put("studyInstanceUid", study.getStudyInstanceUid());
            item.put("modality", study.getModality());
            item.put("scheduledDate", study.getScheduledDate());
            item.put("procedureName", study.getDescription());
            item.put("bodyPart", study.getBodyPart());
            item.put("studyStatus", study.getStatus());

            if (patient != null) {
                item.put("patientMrn", patient.getMrn());
                item.put("patientName", patient.getName());
                item.put("patientGender", patient.getGender());
                item.put("patientDob", patient.getDob());
            }

            if (machine != null) {
                item.put("targetMachineId", machine.getId());
                item.put("targetMachineName", machine.getName());
                item.put("targetMachineAet", machine.getAetitle());
            }

            // Include MWL config settings directly from Machine entity
            if (machine != null) {
                item.put("stationAe", machine.getStationAe() != null ? machine.getStationAe() : machine.getAetitle());
                item.put("charset", machine.getCharset() != null ? machine.getCharset() : "ISO_IR 100");
                String spsPattern = machine.getSpsidPattern() != null ? machine.getSpsidPattern() : "SPS-{ACC}";
                item.put("spsId", spsPattern.replace("{ACC}", study.getAccession()));
            } else {
                item.put("stationAe", "GENERIC_STATION");
                item.put("charset", "ISO_IR 100");
                item.put("spsId", "SPS-" + study.getAccession());
            }

            item.put("priority", order.getPriority());
            item.put("orderId", order.getId());
            mwlItems.add(item);
        }

        return ResponseEntity.ok(mwlItems);
    }
}
