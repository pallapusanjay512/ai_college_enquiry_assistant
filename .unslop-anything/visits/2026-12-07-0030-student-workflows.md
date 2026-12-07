Dr. Unslopovich's diagnosis
Verdict: Student enquiry tools now save and resume, but browser IDs and unverified college documents still prevent production use with real student records.
Stack: React, TypeScript, Vite web app; Java 21, Spring Boot, MySQL API.
Reviewed: Dashboard, AI Assistant, My Enquiries, Saved Colleges, Chat History, and Documents; ask/save/reopen/remove flows. Live review at mobile width; horizontal overflow measured at 375, 768, 1280, and 1920 CSS pixels. Keyboard focus tested.
Score: 17/24 Outpatient. Task path 3 · Truth 3 · Native fit 3 · States and input 3 · Access 3 · Specificity 2.
Performance: Not profiled.

Critical
- README.md:15 Browser-generated X-Student-Id values scope data but are not authentication and can be impersonated. Do not use this identity scheme for real student records; add authenticated accounts and verified college membership first.
- README.md:17 The college list is a small hard-coded starter catalogue and uploaded PDFs are not verified as official. Load verified college records and restrict document management before using answers for admissions decisions.

Noticeable
- frontend/src/App.tsx:410 Staff & Members, Analytics, and Profile & Settings remain explicitly unavailable. They are outside the implemented enquiry, saved-college, and chat-history flows.
- frontend/src/style.css:2 The existing purple gradients, colored glow, and compressed one-line style sheet remain. The product has no documented brand direction, so the visual identity was not changed during this functional treatment.

Ask first
- frontend/src/style.css:2 Confirm whether the purple palette is the intended college brand before replacing it with a different visual system.

Worth keeping
- Student questions, answers, conversation messages, source citations, and saved colleges persist in MySQL and are scoped by the browser profile identifier.
- Duplicate saves are idempotent; deleting a conversation also removes its linked enquiries.
- Evidence-only answers identify when a fee amount is missing and show relevant source excerpts rather than presenting a guessed figure.
- Dashboard counts now come from stored records; placeholder counts and sample enquiry rows were removed.
- Existing navigation and visual palette were retained.

Not checked
- Dark-mode presentation, 200% zoom, a screen-reader/accessibility-panel audit, and performance profiling.
- Live responses from an external LLM provider; no provider credentials were configured.
- A production identity provider, verified college catalogue, and staff/admin permissions.
- Fresh-context visual review.
- The project has no standing design chart; brand intent remains unconfirmed.
