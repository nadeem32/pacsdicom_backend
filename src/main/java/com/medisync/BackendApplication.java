package com.medisync;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.CommandLineRunner;

@SpringBootApplication
@EnableScheduling
public class BackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(BackendApplication.class, args);
    }

    @Bean
    public CommandLineRunner migrateDatabase(org.springframework.jdbc.core.JdbcTemplate jdbcTemplate) {
        return args -> {
            try {
                String sql = "DO $$\n" +
                             "DECLARE\n" +
                             "    r RECORD;\n" +
                             "BEGIN\n" +
                             "    FOR r IN (\n" +
                             "        SELECT conname \n" +
                             "        FROM pg_constraint \n" +
                             "        WHERE conrelid = 'user_accounts'::regclass AND contype = 'c'\n" +
                             "    ) LOOP\n" +
                             "        EXECUTE 'ALTER TABLE user_accounts DROP CONSTRAINT ' || quote_ident(r.conname);\n" +
                             "    END LOOP;\n" +
                             "END $$;";
                jdbcTemplate.execute(sql);
                System.out.println("Dropped all check constraints on user_accounts successfully.");
            } catch (Exception e) {
                System.out.println("Could not drop check constraints: " + e.getMessage());
            }

            try {
                jdbcTemplate.execute("ALTER TABLE modalities ALTER COLUMN ae_title DROP NOT NULL");
                System.out.println("Altered modalities.ae_title column to be nullable.");
            } catch (Exception e) {
                System.out.println("Could not make modalities.ae_title nullable: " + e.getMessage());
            }

            try {
                jdbcTemplate.execute("DROP TABLE IF EXISTS modality_schedules CASCADE");
                System.out.println("Dropped old modality_schedules table successfully.");
            } catch (Exception e) {
                System.out.println("Could not drop modality_schedules table: " + e.getMessage());
            }
        };
    }

    @Bean
    public CommandLineRunner seedUsers(com.medisync.repository.UserAccountRepository userRepository) {
        return args -> {
            if (userRepository.count() == 0) {
                // Admin
                com.medisync.model.UserAccount admin = new com.medisync.model.UserAccount();
                admin.setUsername("admin");
                admin.setPasswordHash("admin123");
                admin.setRole("Administrator");
                admin.setDisplayName("System Administrator");
                admin.setEmail("admin@medisync.com");
                admin.setStatus("Active");
                userRepository.save(admin);

                // Radiologist
                com.medisync.model.UserAccount radio = new com.medisync.model.UserAccount();
                radio.setUsername("radiologist");
                radio.setPasswordHash("radio123");
                radio.setRole("Radiologist");
                radio.setDisplayName("Dr. Sarah Jenkins");
                radio.setEmail("sarah.jenkins@medisync.com");
                radio.setStatus("Active");
                userRepository.save(radio);

                // Technician
                com.medisync.model.UserAccount tech = new com.medisync.model.UserAccount();
                tech.setUsername("tech");
                tech.setPasswordHash("tech123");
                tech.setRole("Technician");
                tech.setDisplayName("Jane Smith, RT");
                tech.setEmail("jane.smith@medisync.com");
                tech.setStatus("Active");
                userRepository.save(tech);

                // Referring Physician
                com.medisync.model.UserAccount doc = new com.medisync.model.UserAccount();
                doc.setUsername("physician");
                doc.setPasswordHash("doc123");
                doc.setRole("Referring Physician");
                doc.setDisplayName("Dr. Robert Chen");
                doc.setEmail("robert.chen@medisync.com");
                doc.setStatus("Active");
                userRepository.save(doc);

                System.out.println("Default user accounts seeded successfully!");
            }
        };
    }
}
