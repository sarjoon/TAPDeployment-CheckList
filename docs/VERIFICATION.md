# Verification - 21 December 2026

- Angular production build: passed; approximately 220 KB raw application bundle.
- Maven executable JAR packaging: passed; Angular assets and PDF font bundled.
- Backend integration tests: 10 passed, 0 failures, 0 errors.
- Browser tests in Edge: 2 passed; no browser JavaScript errors in the change workflow.
- Browser coverage: new change, component selection, three suggested consumers, saved draft revisions, environment rows, PDF download, final validation rejection, configuration update and stale revision conflict.
- Mobile viewport: 390 x 844; no document horizontal overflow.
- H2 file persistence: saved change revision 2 and configured FX instrument survived a full server process restart.
- Representative four-page final PDF: rendered and visually inspected; pagination, readable fields and sign-offs checked. Multi-page long text and repeated headers verified by integration tests.
- Test data used a separate database under backend/target/smoke-data. The normal ./data database was not populated by tests.
- Isolated test server stopped after verification.

Reproduce builds with build.ps1. Start the application with run.ps1 and open http://localhost:8080. Stop the app before rebuilding its JAR on Windows.
## PDF layout refresh

- Backend tests: 11 passed, including long table evidence retention and page margin checks.
- Five-page representative report rendered and all pages visually reviewed.
- Updated executable JAR started on isolated port 18082 with an in-memory database; saved-record PDF endpoint returned a valid PDF.
- Published runnable copy: dist/tap-deployment-checklist.jar. Launch scripts now prefer this copy.
- Current user application was not stopped. Restart through run.cmd to load the new report layout.


## Scalable catalogue and change workspaces

- Production Angular build passed.
- Backend integration tests: 12 passed, including saving 250 consumers on one component and expanding all consumers into regression suggestions.
- Browser tests: 4 passed in Edge. Covered native modal keyboard focus restoration and mobile viewport containment; component/consumer CRUD and cancellation; reference-list persistence; PDF download; and the full change workflow.
- Scale fixture: 100 components, 547 consumer mappings, with 250 mappings on one component. Component tables rendered 20 rows and component consumers 10 rows per page.
- Bulk selection across pages and filters added 22 components; 313 regression assessments were suggested, edited and saved.
- Packaging review and environment verification persisted through the server API; the 22 deployment rows were paginated and individually editable.
- Desktop catalogue, consumer editor, regression table and mobile editor screenshots inspected for readability and overflow.
- Tests used an isolated in-memory database on port 18083. No user database was changed.
- Published current JAR: dist/tap-deployment-checklist-v2.jar; both launch/build script variants updated to use it. Previous running application left untouched.

## HTTP deployment UUID compatibility

Component catalogue creation now uses createComponentId(). It uses native crypto.randomUUID when available and a UUID v4 fallback backed by crypto.getRandomValues on HTTP origins where randomUUID is unavailable. No browser security flags are required. Rebuilt Angular assets are included in backend/src/main/resources/static, so a normal build does not require npm.

Verification: production Angular build and Maven executable-JAR packaging succeeded. The browser regression test disables randomUUID, creates two components, saves configuration, reloads, and verifies distinct UUID v4 identifiers and no browser errors. The existing mobile component editor test also passes using native randomUUID.
