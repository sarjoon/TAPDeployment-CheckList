# API

All routes are under /api and use JSON except PDF downloads.

| Method | Route | Purpose |
| --- | --- | --- |
| GET | /health | Readiness |
| GET, PUT | /configuration | Read/update component catalogue and configurable lists |
| GET | /checklist | Server-controlled checklist IDs and labels |
| GET, POST | /changes | List or create records |
| GET, PUT | /changes/{id} | Read/update one record |
| GET | /changes/{id}/audit | Revision metadata |
| GET | /changes/{id}/report | Download PDF of the saved revision |
| POST | /impact-preview | Suggest consumers for componentIds |

Create/update body: {"version":0,"data":{...change fields...}}. Creation returns version 1; updates must send the latest returned version. A stale update returns 409 without overwriting data.

Configuration body: {"revision":1,"data":{"instruments":[],"modules":[],"componentTypes":[],"environments":[],"components":[]}}. Lists must be nonempty except components. IDs, names and consumers have length and duplicate validation.

Final status requires completed manifest, configured consumers assessed, primary instrument coverage, all required tests passed with evidence, approved exclusions, complete checklist, latest per-component deployment verification in each selected environment, and all sign-offs. The server enforces these checks independently of the UI.

## Latest PDF archive

- GET /api/reports: one stored-report entry per checklist, with generation time, availability and outdated status.
- POST /api/changes/{id}/report: generate the latest saved checklist PDF, publish it to disk, update the single archive entry and return the PDF.
- GET /api/changes/{id}/report/download: return the exact last archived PDF without generation, including when it is marked outdated. Returns 404 when no archive exists or the file is missing.
- GET /api/changes/{id}/report remains compatible with older clients; it now archives the PDF before returning it. New clients use POST for generation.

Report files use server-generated IDs and are written through a temporary file and atomic rename before archive metadata is published. The one-row-per-checklist index is stored in H2 report_archive. Older physical files are retained, while only the latest index entry is exposed. Checklist audit data remains internal and is no longer displayed as revision history.
