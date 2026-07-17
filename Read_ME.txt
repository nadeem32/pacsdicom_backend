======================================================================
     MediSync PACS/DICOM Administration System: Production Readme
======================================================================

To run the entire system in production mode, simply run the master batch script:

  run_production.bat

This batch launcher will automatically:
  1. Build the frontend production assets using Vite.
  2. Compile and package the Spring Boot backend into a runnable JAR file.
  3. Start the Backend API Server on http://localhost:8085.
  4. Launch the Frontend Production Web App on http://localhost:3000.

Pre-requisites:
  - Java JDK 17+ installed and configured in your PATH environment.
  - Node.js installed and configured in your PATH environment.
  - Maven installed (or accessible on terminal).
  - A PostgreSQL database configured (matching application.properties).

Refer to the comprehensive guides in this folder for more detail:
  - project_Pacs_ebook.md         (Functional architecture & workflow)
  - technical_guide.md            (Code design, classes, & database layout)
  - unified_application_guide.md   (Complete page-by-page mapping matrix)
  - schema.sql                     (Full DDL database schema)
======================================================================