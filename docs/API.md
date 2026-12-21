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
