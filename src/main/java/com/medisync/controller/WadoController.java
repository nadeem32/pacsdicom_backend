package com.medisync.controller;

import com.medisync.model.ImageArchiveManifest;
import com.medisync.repository.ImageArchiveManifestRepository;
import com.medisync.service.DicomListenerService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/pacs")
@CrossOrigin(origins = "*")
public class WadoController {

    @Autowired
    private DicomListenerService dicomListenerService;

    @Autowired
    private ImageArchiveManifestRepository manifestRepository;

    @PostMapping("/upload")
    public ResponseEntity<?> uploadDicom(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request
    ) {
        try {
            byte[] fileBytes = file.getBytes();
            ImageArchiveManifest manifest = dicomListenerService.processIncomingDicom(
                    fileBytes, 
                    file.getOriginalFilename(), 
                    request.getRemoteAddr()
            );
            if (manifest == null) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to parse and archive file.");
            }
            return ResponseEntity.ok(manifest);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error reading file stream: " + e.getMessage());
        }
    }

    @GetMapping("/wado")
    public void getWadoImage(
            @RequestParam(value = "accession", required = false) String accession,
            @RequestParam(value = "studyInstanceUid", required = false) String studyInstanceUid,
            HttpServletResponse response
    ) throws IOException {
        response.setContentType(MediaType.IMAGE_PNG_VALUE);

        // Generate a 512x512 gray medical imaging viewport slice
        int size = 512;
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();

        // Anti-aliasing
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Black background
        g2.setColor(Color.BLACK);
        g2.fillRect(0, 0, size, size);

        // Outer circular skull (Bone density = White)
        g2.setColor(new Color(230, 230, 230)); // bone-white
        g2.setStroke(new BasicStroke(16));
        g2.drawOval(80, 50, 350, 400);

        // Brain parenchyma (Soft tissue density = Dark gray/Light gray texture)
        g2.setColor(new Color(60, 60, 60)); // deep gray brain tissue
        g2.fillOval(90, 60, 330, 380);

        // Draw grey matter sulci and gyri lines
        g2.setColor(new Color(80, 80, 80));
        g2.setStroke(new BasicStroke(3));
        g2.drawArc(150, 100, 100, 120, 0, 180);
        g2.drawArc(260, 100, 100, 120, 0, 180);
        g2.drawArc(130, 220, 120, 140, 90, 180);
        g2.drawArc(260, 220, 120, 140, 270, 180);

        // Middle ventricles (CSF density = Black butterfly shapes in center)
        g2.setColor(Color.BLACK);
        g2.fillOval(200, 210, 50, 80);
        g2.fillOval(260, 210, 50, 80);
        g2.fillOval(235, 250, 40, 50);

        // Simulated pathology/lesion (Hyperdense / Calcfication = Light Gray circle)
        g2.setColor(new Color(180, 180, 180));
        g2.fillOval(160, 180, 35, 30);
        g2.setColor(Color.WHITE);
        g2.fillOval(172, 192, 10, 8); // center core of calcification

        // Text Overlay tags (simulating DICOM tags rendered onto the viewport)
        g2.setColor(new Color(0, 255, 0)); // Green text overlay
        g2.setFont(new Font("Monospaced", Font.BOLD, 14));

        g2.drawString("Patient: Jane Doe", 20, 30);
        g2.drawString("MRN: MRN-20260706-5644", 20, 50);
        g2.drawString("DOB: 1990-05-15", 20, 70);

        g2.drawString("Modality: CT", size - 150, 30);
        g2.drawString("Size: 512x512", size - 150, 50);
        g2.drawString("W/L: 350 / 40", size - 150, 70);

        g2.drawString("Acc: " + (accession != null ? accession : "DEMO_ACC"), 20, size - 50);
        g2.drawString("UID: " + (studyInstanceUid != null ? studyInstanceUid.substring(0, Math.min(22, studyInstanceUid.length())) + "..." : "DEMO_UID"), 20, size - 30);
        g2.drawString("MEDISYNC PACS", size - 160, size - 30);

        g2.dispose();
        ImageIO.write(image, "PNG", response.getOutputStream());
    }
}
