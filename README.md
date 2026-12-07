# AI College Enquiry Assistant

A runnable starter implementation based on the uploaded project seminar and abstract.

## Included
- React + TypeScript + Vite frontend (dashboard, AI chat, document upload)
- Java 21 + Spring Boot REST backend
- MySQL persistence for college documents and extracted chunks
- Apache PDFBox PDF text extraction
- College-scoped retrieval and source/page citations
- Saved colleges, student enquiry records, and resumable chat history
- Student admission-enquiry submissions with a college-staff response workflow
- Authenticated college staff queue with college-scoped status updates
- Optional OpenAI-compatible chat completion API integration
- Docker Compose for MySQL and Qdrant (Qdrant is provisioned for the vector-search phase)

> This is a development MVP. The current retrieval implementation uses college-filtered keyword matching in MySQL so the project runs without paid AI/vector credentials. The chat API can use an LLM when configured; otherwise it returns relevant retrieved source excerpts and clearly identifies that it is operating in evidence-only mode. Enquiries, saved colleges, and conversations are stored in MySQL and scoped to a browser-generated student profile ID. That ID is not authentication: anyone who knows or changes it can impersonate that profile, and the data does not follow a student to another browser. Add real sign-in, server-verified college memberships, and authorization before using real student data. Qdrant is included in the environment but vector embedding/upsert/search is a planned integration, not falsely represented as already implemented.

The college catalogue is a hard-coded starter list of 18 institutions, not a verified directory. Names in the list do not imply an institutional partnership, and uploaded PDFs are not independently verified as official. Replace the catalogue with verified college data and restrict document uploads before relying on answers for real admissions decisions.

The staff queue uses a single in-memory college-admin account configured with environment variables and HTTP Basic authentication. Set its college ID on the backend; staff requests are always scoped to that configured college rather than a caller-provided college header. This is a development/demo authentication setup, not a production identity system. Student profiles still use a browser-generated UUID, not authentication, so do not enter real student data or expose this MVP to the public internet. Production use requires verified student and staff accounts, managed memberships, HTTPS, durable role management, and appropriate privacy controls.

## Requirements
- JDK 21
- Node.js 20+
- Docker Desktop (or Docker Engine + Compose)
- VS Code (recommended extensions: Extension Pack for Java, Spring Boot Extension Pack)

## 1. Start databases
From the project root:
```bash
docker compose up -d
```
MySQL: `localhost:3306`, database `college_assistant`, user `college_user`, password `college_pass`.
Qdrant: `http://localhost:6333`.

## 2. Start backend
Open a terminal:
```bash
cd backend
./mvnw spring-boot:run
```
On Windows:
```powershell
.\mvnw.cmd spring-boot:run
```
Backend URL: `http://localhost:8080`.
The first run may take time while Maven downloads dependencies. If the wrapper is not executable on Linux/macOS, run `chmod +x mvnw`.

Optional LLM configuration (PowerShell example):
```powershell
$env:LLM_API_URL="https://api.openai.com/v1/chat/completions"
$env:LLM_API_KEY="YOUR_API_KEY"
$env:LLM_MODEL="gpt-4o-mini"
.\mvnw.cmd spring-boot:run
```
The API expects an OpenAI-compatible `/chat/completions` endpoint. Do not commit API keys.

Optional college staff account (PowerShell, set before starting the backend):
```powershell
$env:COLLEGE_ADMIN_USERNAME="college-admin"
$env:COLLEGE_ADMIN_PASSWORD="use-a-local-secret"
$env:COLLEGE_ADMIN_COLLEGE_ID="1"
.\mvnw.cmd spring-boot:run
```
The admin username and password are optional for running the student portal, but must both be configured to sign in to **College Admin**. The account is restricted to the configured college ID (1 or 2 in the starter catalogue). Keep credentials out of source control.

## 3. Start frontend
In another terminal:
```bash
cd frontend
npm install
npm run dev
```
Open the URL printed by Vite (usually `http://localhost:5173`).

## 4. Try it
1. Select a college from the college selector in the app.
2. Open **Documents** and upload a text-based PDF containing college information.
3. Open **AI Assistant** and ask a question about that document.
4. The response includes the document title, page number and excerpt when matching evidence is found.
5. In **My Enquiries**, submit an admission question with contact details; in **College Admin**, sign in using the configured account to update its status and send a response.
6. Open **Documents** to inspect uploaded college PDFs.

For best results, ask questions using terms present in the PDF. Scanned/image-only PDFs need OCR, which is not included in this MVP.

## API
- `GET /api/health`
- `GET /api/colleges`
- `GET /api/documents` (header `X-College-Id`, default `1`)
- `POST /api/documents` multipart field `file` (header `X-College-Id`)
- `POST /api/chat` JSON `{ "question": "...", "conversationId": null }` (headers `X-Student-Id`, `X-College-Id`)
- `GET /api/enquiries` (header `X-Student-Id`)
- `POST /api/enquiries` (headers `X-Student-Id`, `X-College-Id`; JSON student name, email, phone, program, and question)
- `GET /api/admin/profile`, `GET /api/admin/enquiries`, and `PATCH /api/admin/enquiries/{id}` (HTTP Basic; account is restricted to `COLLEGE_ADMIN_COLLEGE_ID`)
- `GET /api/saved-colleges`, `POST /api/saved-colleges` JSON `{ "collegeId": 1 }`, and `DELETE /api/saved-colleges/{collegeId}` (header `X-Student-Id`)
- `GET /api/conversations`, `GET /api/conversations/{id}/messages`, and `DELETE /api/conversations/{id}` (header `X-Student-Id`)

The frontend creates and stores a UUID in browser local storage and sends it as `X-Student-Id`. Starting a new chat creates a saved conversation; follow-up questions reuse it. Each question and answer is also recorded as an enquiry, including source citations on chat messages.

## Project structure
```text
ai-college-enquiry-assistant/
├── backend/       Spring Boot API, PDF extraction, MySQL persistence
├── frontend/      React + TypeScript + Vite UI
├── docker-compose.yml
└── README.md
```

## Important next steps for the major project
- Add JWT login, role-based access and verified college membership.
- Add embedding generation and Qdrant upsert/search with mandatory `collegeId` payload filter.
- Add document versioning, replace/delete workflows and controlled file storage.
- Add conversation history, feedback, staff management and audit logging.
- Add OCR for scanned documents and automated retrieval/citation evaluation.
