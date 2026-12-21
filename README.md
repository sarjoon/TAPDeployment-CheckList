# TAP Deployment Checklist

A local Spring Boot + Angular application for component impact assessment, manual deployment evidence and PDF reporting. Angular is bundled inside one executable JAR; H2 stores records and configuration on disk outside the JAR.

## Start from Command Prompt

The JAR is already built. Run:

```bat
cd /d "D:\Personal Projects\TapDeployment-CheckList"
run.cmd
```

Open http://localhost:8080. Keep Command Prompt open while using the application. Press Ctrl+C to stop it. To use another port, run `run.cmd 9090`.

To rebuild later, stop the running application and run `build.cmd`. These Command Prompt scripts automatically use the project-local JDK when available.

## Start from PowerShell

Requires Java 17+ and Maven 3.6.3+ to build using the included frontend files. Node and npm are only needed when rebuilding Angular. Only Java is needed to run the built JAR. The initial setup includes an ignored project-local Temurin JDK 21 because the machine's installed OpenLogic JDK could not start.

```powershell
cd 'D:\Personal Projects\TapDeployment-CheckList'
.\build.ps1
.\run.ps1
```

Open http://localhost:8080. To run directly using a functioning Java installation:

```text
java -jar dist/tap-deployment-checklist-v2.jar
```

The compiled Angular frontend is included in backend/src/main/resources/static and should be committed to Git. A normal build.cmd or mvn clean verify packages these files without Node, npm, or npm registry access. Maven still needs access to its Java dependencies through your approved Maven repository.

After changing Angular source, use build.cmd --build-frontend (or mvn clean verify -Dfrontend.skip=false) on a machine with Node and npm. This opt-in profile runs npm ci and builds Angular. Copy frontend/dist/tap/browser contents into backend/src/main/resources/static and commit the refreshed static files before building in UOB.

## Workflow

1. Open **Configuration**. Replace the illustrative shared profile with your actual TAP object names, component types, modules, instruments and environments. Add each known consumer and its dependency evidence.
2. Create a change; enter its ticket, requirement, expected behaviour and owners.
3. Add exact objects to the manifest. Record action, package file, version/export reference, prerequisites, earlier fixes, unit tests and rollback steps.
4. Refresh impact suggestions. Review suggested consumers and add unlisted direct/indirect impacts. Record regression results or justified exclusions with the QA approver.
5. Reconcile packaging and complete the handover checklist with evidence.
6. Add the manifest to each target environment; record expected/actual state and verification evidence. When adding components later, click Add manifest to environment again to fill missing rows.
7. Save a draft at any time after supplying ticket, title and development owner. Export PDF from a saved revision. Complete sign-offs and validate a final record when all gates pass.

PDF reports include every saved field, status, ID, revision, catalogue revision, timestamps and page numbers. Unsaved edits must be saved before export.

## Storage and backup

H2 defaults to `./data/tap-checklist.mv.db`, relative to the directory where the JAR is launched. The run script consistently uses the project directory. Configure an absolute path with TAP_DATA_DIR to decouple storage from the launch directory.

```powershell
$env:TAP_DATA_DIR = 'D:\TAPData'
$env:TAP_DB_PASSWORD = 'set-your-local-database-password'
.\run.ps1 -Port 8080
```

Set the DB password before first use and keep it consistent for that database. This is a database credential, not an application login. Stop the app before copying the whole data folder for backup; restore the folder while stopped, then start with the same database settings. Never replace the database during a JAR upgrade. Keep backups of the H2 files before upgrades; schema.sql is idempotent initialisation, not a full migration framework.

## Development and checks

```powershell
# Backend tests only (no UI build)
mvn.cmd -f backend/pom.xml test '-Dfrontend.skip=true'

# Backend development
mvn.cmd -f backend/pom.xml spring-boot:run '-Dfrontend.skip=true'

# Separate terminal: Angular development, with /api proxy
cd frontend
npm.cmd ci
npm.cmd start
```

Backend integration tests cover persistence and stale-write protection, shared-component suggestions, final validation, historical deployment attempts, configuration conflicts, malformed requests, cross-origin restrictions and multi-page PDFs.

## Operating boundaries

- Designed for one trusted local workstation. Binds to 127.0.0.1, with no application authentication or role enforcement. Do not expose it on a shared network until authentication, roles, TLS and operational controls are implemented.
- Sign-offs and audit actor names are user-entered attestations. Each saved change revision is snapshotted in H2; optimistic concurrency rejects stale updates. This is not a tamper-proof audit system.
- Impact suggestions use configured relationships, not automatic discovery of TAP internals. Development and QA must confirm completeness. Consumer mappings changed after a draft require refreshed assessment before finalisation.
- Deployment verification is entered by staff; this application does not connect to TAP or inspect deployed objects.
- Manifest and configuration snapshots preserve saved reports when catalogue entries change. Finalisation requires currently configured component IDs.
- For repeated attempts, the last appended row for each environment/component is the current verification; prior failed attempts remain in the report. Final checks apply to that latest row. For deletions use ABSENT for expected and actual state after verifying removal.
- Exception notes record context but do not bypass final validation. Draft PDFs remain available for incomplete handovers.
- Evidence fields store text and references, not uploaded files. Do not enter passwords or customer data.
- Reports bundle Noto Sans under the SIL Open Font License. Unsupported glyphs are replaced with ?; Latin names and common punctuation are supported.
- Configuration is maintained through the UI. H2 console is not enabled.

## Project layout

- backend: REST API, file-based H2, audit snapshots, validation and PDF export
- frontend: Angular standalone application with responsive forms and configuration screens
- build.ps1 / run.ps1: Windows convenience commands
- backend/target/tap-deployment-checklist.jar: runnable deliverable after build
- docs: API notes and verification records

Dependency baselines were checked against official [Spring Boot requirements](https://docs.spring.io/spring-boot/3.5/system-requirements.html), [Angular version compatibility](https://angular.dev/reference/versions), and [PDFBox documentation](https://pdfbox.apache.org/3.0/migration.html).

Browser smoke tests (against a running isolated instance; uses installed Edge):

```powershell
cd frontend
$env:TAP_TEST_URL = 'http://127.0.0.1:18080'
npx.cmd playwright test
```

## PDF report layout update

Reports now use an overview, six numbered sections, component references, shaded tables, coloured results, readable Singapore timestamps and repeated table headings. The sample is output/pdf/TAP_Report_Sample.pdf. Long evidence is wrapped and paginated without truncation.

The launch scripts prefer dist/tap-deployment-checklist-v2.jar. Build scripts refresh that runnable copy. Save your work and stop the application with Ctrl+C before restarting with run.cmd to load an update. The same data folder is reused.

## Managing larger catalogues

Configuration opens a searchable, paginated component table. Filter by type, owning module or shared scope, and sort by name or consumer count. Only 20 rows are rendered per page, in a bounded table area.

- Open a component to edit its object details or switch to its Consumers tab. Consumer mappings use their own searchable table with 10 rows per page. Only one consumer form is open at a time.
- Apply the consumer edit, apply the component, then Save configuration to persist the working copy. Cancel leaves the saved record unchanged. Unapplied edits are guarded when closing the editor.
- Consumer directory searches mappings across the catalogue by component, instrument, module, business flow or test ID.
- Reference lists are maintained in their own configuration tab. Values still referenced by components cannot be removed through the editor.
- Add components to a change using the multi-select picker. Selection is retained across filters and pages; components already included are disabled. Edit individual manifest rows to record change and recovery details.
- Regression, packaging and environment verification use searchable paginated tables and focused editors. Historical deployment attempts remain in their original order; the last attempt is the current verification.

Capacity: 500 catalogue components; 2,000 consumer mappings per component; 300 components per change; 20,000 regression assessments and 5,000 deployment verification rows per change. Lists are currently loaded into the local browser and paginated there; this is designed for a trusted local workstation.

The current executable is dist/tap-deployment-checklist-v2.jar. Existing data files are reused. Save your work, stop the existing application with Ctrl+C, run run.cmd, and refresh the browser to load this interface.