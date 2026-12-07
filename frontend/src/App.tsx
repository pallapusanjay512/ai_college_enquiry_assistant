import { useEffect, useState, type ChangeEvent, type FormEvent, type ReactNode } from 'react'
import {
  GraduationCap, LayoutDashboard, MessageSquare, Bookmark, Bot, Clock,
  HelpCircle, Send, FileText, Users, Upload, CheckCircle2, Menu, Trash2,
  Plus, ArrowUpRight, LogIn, LogOut, Mail, Phone
} from 'lucide-react'

const API = 'http://localhost:8080/api'
const STUDENT_STORAGE_KEY = 'college-assistant-student-id'

type College = { id: number; name: string }
type Citation = { documentTitle: string; pageNumber: number; excerpt: string }
type DocumentInfo = { id: number; title: string; uploadedAt: string }
type Enquiry = {
  id: number
  collegeId: number
  collegeName: string
  question: string
  answer: string | null
  conversationId: number | null
  createdAt: string
  status: EnquiryStatus
  staffReply: string | null
}
type EnquiryStatus = 'NEW' | 'IN_PROGRESS' | 'RESPONDED' | 'AI_ANSWERED'
type AdminProfile = { collegeId: number; collegeName: string }
type AdminEnquiry = {
  id: number
  collegeId: number
  collegeName: string
  studentName: string
  studentEmail: string
  studentPhone: string
  program: string
  question: string
  createdAt: string
  status: EnquiryStatus
  staffReply: string | null
}
type SavedCollege = { id: number; collegeId: number; name: string; savedAt: string }
type Conversation = {
  id: number
  collegeId: number
  collegeName: string
  title: string
  preview: string
  createdAt: string
  updatedAt: string
}
type ChatMessage = {
  id?: number
  role: 'user' | 'assistant' | 'error'
  mode?: string
  content: string
  citations?: Citation[]
}

function getStudentId() {
  const existing = window.localStorage.getItem(STUDENT_STORAGE_KEY)
  if (existing) return existing
  const created = window.crypto.randomUUID()
  window.localStorage.setItem(STUDENT_STORAGE_KEY, created)
  return created
}

async function request<T>(path: string, studentId: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  headers.set('X-Student-Id', studentId)
  const response = await fetch(`${API}${path}`, { ...init, headers })
  const body = await response.text()
  const data = body ? JSON.parse(body) : undefined
  if (!response.ok) {
    throw new Error(data?.error || `The request failed (${response.status}). Please try again.`)
  }
  return data as T
}

async function adminRequest<T>(path: string, authorization: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  headers.set('Authorization', authorization)
  const response = await fetch(`${API}${path}`, { ...init, headers, credentials: 'omit' })
  const body = await response.text()
  const data = body ? JSON.parse(body) : undefined
  if (!response.ok) {
    throw new Error(data?.error || data?.detail || `The request failed (${response.status}). Please try again.`)
  }
  return data as T
}

function errorText(error: unknown) {
  return error instanceof Error ? error.message : 'The request could not be completed. Check your connection and try again.'
}

export default function App() {
  const [page, setPage] = useState('Dashboard')
  const [studentId] = useState(getStudentId)
  const [colleges, setColleges] = useState<College[]>([])
  const [collegeId, setCollegeId] = useState('1')
  const [docs, setDocs] = useState<DocumentInfo[]>([])
  const [enquiries, setEnquiries] = useState<Enquiry[]>([])
  const [savedColleges, setSavedColleges] = useState<SavedCollege[]>([])
  const [conversations, setConversations] = useState<Conversation[]>([])
  const [activeConversationId, setActiveConversationId] = useState<number | null>(null)
  const [question, setQuestion] = useState('')
  const [messages, setMessages] = useState<ChatMessage[]>([])
  const [busy, setBusy] = useState(false)
  const [loading, setLoading] = useState(true)
  const [docsLoading, setDocsLoading] = useState(true)
  const [status, setStatus] = useState('')
  const [error, setError] = useState('')
  const [workspaceError, setWorkspaceError] = useState('')
  const [docsError, setDocsError] = useState('')
  const [mobile, setMobile] = useState(false)
  const [enquiryOpen, setEnquiryOpen] = useState(false)
  const [enquiryBusy, setEnquiryBusy] = useState(false)
  const [enquiryDraft, setEnquiryDraft] = useState({
    studentName: '', studentEmail: '', studentPhone: '', program: '', question: ''
  })
  const [adminUsername, setAdminUsername] = useState('')
  const [adminPassword, setAdminPassword] = useState('')
  const [adminAuthorization, setAdminAuthorization] = useState('')
  const [adminProfile, setAdminProfile] = useState<AdminProfile | null>(null)
  const [adminEnquiries, setAdminEnquiries] = useState<AdminEnquiry[]>([])
  const [adminBusyId, setAdminBusyId] = useState<number | null>(null)
  const [adminError, setAdminError] = useState('')

  async function loadWorkspace() {
    setLoading(true)
    try {
      const [collegeList, enquiryList, savedList, conversationList] = await Promise.all([
        request<College[]>('/colleges', studentId),
        request<Enquiry[]>('/enquiries', studentId),
        request<SavedCollege[]>('/saved-colleges', studentId),
        request<Conversation[]>('/conversations', studentId)
      ])
      setColleges(collegeList)
      setEnquiries(enquiryList)
      setSavedColleges(savedList)
      setConversations(conversationList)
      setWorkspaceError('')
      setError('')
    } catch (reason) {
      setWorkspaceError(errorText(reason))
      setError(errorText(reason))
    } finally {
      setLoading(false)
    }
  }

  async function submitEnquiry(e: FormEvent) {
    e.preventDefault()
    setEnquiryBusy(true)
    setError('')
    try {
      await request<Enquiry>('/enquiries', studentId, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'X-College-Id': collegeId },
        body: JSON.stringify(enquiryDraft)
      })
      setEnquiryDraft({ studentName: '', studentEmail: '', studentPhone: '', program: '', question: '' })
      setEnquiryOpen(false)
      setStatus('Your admission enquiry has been sent to the college.')
      await loadWorkspace()
    } catch (reason) {
      setError(errorText(reason))
    } finally {
      setEnquiryBusy(false)
    }
  }

  async function signInAdmin(e: FormEvent) {
    e.preventDefault()
    setAdminError('')
    const credentials = new TextEncoder().encode(`${adminUsername}:${adminPassword}`)
    const binaryCredentials = Array.from(credentials, byte => String.fromCharCode(byte)).join('')
    const authorization = `Basic ${window.btoa(binaryCredentials)}`
    try {
      const [profile, enquiryList] = await Promise.all([
        adminRequest<AdminProfile>('/admin/profile', authorization),
        adminRequest<AdminEnquiry[]>('/admin/enquiries', authorization)
      ])
      setAdminProfile(profile)
      setAdminEnquiries(enquiryList)
      setAdminAuthorization(authorization)
      setAdminPassword('')
    } catch (reason) {
      setAdminError(errorText(reason))
    }
  }

  async function updateAdminEnquiry(enquiryId: number, status: EnquiryStatus, staffReply: string) {
    if (!adminAuthorization) return
    setAdminBusyId(enquiryId)
    setAdminError('')
    try {
      const updated = await adminRequest<AdminEnquiry>(`/admin/enquiries/${enquiryId}`, adminAuthorization, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ status, staffReply })
      })
      setAdminEnquiries(current => current.map(enquiry => enquiry.id === enquiryId ? updated : enquiry))
    } catch (reason) {
      setAdminError(errorText(reason))
    } finally {
      setAdminBusyId(null)
    }
  }

  async function loadDocs() {
    setDocsLoading(true)
    try {
      const documents = await request<DocumentInfo[]>(`/documents`, studentId, {
        headers: { 'X-College-Id': collegeId }
      })
      setDocs(documents)
      setDocsError('')
    } catch (reason) {
      setDocsError(errorText(reason))
      setError(errorText(reason))
    } finally {
      setDocsLoading(false)
    }
  }

  useEffect(() => { void loadWorkspace() }, [studentId])
  useEffect(() => { void loadDocs() }, [studentId, collegeId])

  async function ask(e: FormEvent) {
    e.preventDefault()
    const text = question.trim()
    if (!text || busy) return
    setBusy(true)
    setError('')
    setQuestion('')
    setMessages(current => [...current, { role: 'user', content: text }])
    try {
      const result = await request<{
        conversationId: number
        answer: string
        citations: Citation[]
        mode: string
      }>('/chat', studentId, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'X-College-Id': collegeId },
        body: JSON.stringify({ question: text, conversationId: activeConversationId })
      })
      setActiveConversationId(result.conversationId)
      setMessages(current => [...current, {
        role: 'assistant',
        content: result.answer,
        citations: result.citations
      }])
      await loadWorkspace()
    } catch (reason) {
      setQuestion(text)
      setMessages(current => [...current, { role: 'error', content: errorText(reason) }])
    } finally {
      setBusy(false)
    }
  }

  async function openConversation(conversation: Conversation) {
    setError('')
    try {
      const history = await request<Array<ChatMessage & { role: 'user' | 'assistant' }>>(
        `/conversations/${conversation.id}/messages`, studentId
      )
      setCollegeId(String(conversation.collegeId))
      setActiveConversationId(conversation.id)
      setMessages(history)
      setQuestion('')
      setPage('AI Assistant')
    } catch (reason) {
      setError(errorText(reason))
    }
  }

  async function startNewChat() {
    setActiveConversationId(null)
    setMessages([])
    setQuestion('')
    setError('')
    setPage('AI Assistant')
  }

  async function saveSelectedCollege() {
    setError('')
    try {
      await request<SavedCollege>('/saved-colleges', studentId, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ collegeId: Number(collegeId) })
      })
      await loadWorkspace()
      setStatus('College saved to your list.')
    } catch (reason) {
      setError(errorText(reason))
    }
  }

  async function removeCollege(id: number) {
    setError('')
    try {
      await request<void>(`/saved-colleges/${id}`, studentId, { method: 'DELETE' })
      await loadWorkspace()
    } catch (reason) {
      setError(errorText(reason))
    }
  }

  async function deleteConversation(conversation: Conversation) {
    const confirmed = window.confirm('Delete this conversation and its enquiries from this browser profile?')
    if (!confirmed) return
    setError('')
    try {
      await request<void>(`/conversations/${conversation.id}`, studentId, { method: 'DELETE' })
      if (activeConversationId === conversation.id) {
        setActiveConversationId(null)
        setMessages([])
        setPage('Chat History')
      }
      await loadWorkspace()
    } catch (reason) {
      setError(errorText(reason))
    }
  }

  async function upload(e: ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0]
    if (!file) return
    const form = new FormData()
    form.append('file', file)
    setStatus('Uploading and reading the PDF…')
    setError('')
    try {
      const result = await request<{ message: string }>('/documents', studentId, {
        method: 'POST',
        headers: { 'X-College-Id': collegeId },
        body: form
      })
      setStatus(result.message)
      await loadDocs()
    } catch (reason) {
      setError(errorText(reason))
      setStatus('')
    } finally {
      e.target.value = ''
    }
  }

  const nav = [
    { name: 'Dashboard', icon: LayoutDashboard },
    { name: 'My Enquiries', icon: MessageSquare },
    { name: 'Saved Colleges', icon: Bookmark },
    { name: 'AI Assistant', icon: Bot },
    { name: 'Chat History', icon: Clock },
    { name: 'Documents', icon: FileText },
    { name: 'College Admin', icon: Users }
  ]
  const selectedCollege = colleges.find(college => String(college.id) === collegeId)
  const alreadySaved = savedColleges.some(saved => String(saved.collegeId) === collegeId)

  return <div className="app">
    <header className="topbar">
      <div className="brand"><span className="brandmark"><GraduationCap size={25} /></span><b>College Enquiry Assistant</b></div>
      <div className="topright">
        <label className="sr-only" htmlFor="college-select">Select college</label>
        <select id="college-select" value={collegeId} onChange={e => {
          setCollegeId(e.target.value)
          setActiveConversationId(null)
          setMessages([])
        }} aria-label="Select college">
          {colleges.map(college => <option key={college.id} value={college.id}>{college.name}</option>)}
        </select>
        <div className="avatar" aria-hidden="true">S</div>
        <span className="profile">Student<br /><small>This browser profile</small></span>
        <button className="mobile-menu" onClick={() => setMobile(!mobile)} aria-label="Toggle navigation" aria-expanded={mobile}><Menu /></button>
      </div>
    </header>
    <div className="layout">
      <aside className={mobile ? 'sidebar open' : 'sidebar'}>
        <div className="navlabel">WORKSPACE</div>
        {nav.map(item => <button key={item.name} className={`navitem ${page === item.name ? 'active' : ''}`} onClick={() => {
          setPage(item.name)
          setMobile(false)
          setStatus('')
          setError('')
        }}><item.icon size={17} />{item.name}</button>)}
        <div className="help"><HelpCircle size={17} /> Help &amp; Support</div>
        <div className="side-note"><CheckCircle2 size={17} /><b>Answers with sources</b><small>Check the document and page behind each answer.</small></div>
      </aside>
      <main className="main">
        {error && <div className="error-banner" role="alert">{error}</div>}
        {page === 'Dashboard' && <Dashboard
          docs={docs}
          docsLoading={docsLoading}
          docsError={docsError}
          enquiries={enquiries}
          savedColleges={savedColleges}
          conversations={conversations}
          loading={loading}
          workspaceError={workspaceError}
          onRetry={() => void loadWorkspace()}
          setPage={setPage}
        />}
        {page === 'AI Assistant' && <section className="chatpage">
          <div className="pagehead">
            <div><h1>AI Assistant</h1><p>Ask about admissions, courses, fees, or campus life at {selectedCollege?.name || 'your selected college'}.</p></div>
            <button className="outline" type="button" onClick={() => void saveSelectedCollege()} disabled={!selectedCollege || alreadySaved}>
              <Bookmark size={16} /> {alreadySaved ? 'College saved' : 'Save college'}
            </button>
          </div>
          <div className="chatbody" aria-live="polite">
            {messages.length === 0 && <div className="welcome">
              <div className="botbig"><Bot size={34} /></div>
              <h2>What would you like to know?</h2>
              <p>I’ll look for an answer in the selected college’s uploaded documents and show you the source.</p>
              <div className="suggestions">{[
                'What is the fee structure?',
                'What are the admission requirements?',
                'Tell me about hostel facilities.'
              ].map(suggestion => <button key={suggestion} type="button" onClick={() => setQuestion(suggestion)}>{suggestion} <span>↗</span></button>)}</div>
            </div>}
            {messages.map((message, index) => <div className={`message ${message.role}`} key={message.id ?? `${message.role}-${index}`}>
              <div className="bubble">
                <div>{message.content}</div>
                {message.citations && message.citations.length > 0 && <div className="sources">
                  <b>Document sources ({message.citations.length})</b>
                  {message.citations.map((citation, citationIndex) => <div className="source" key={`${citation.documentTitle}-${citation.pageNumber}-${citationIndex}`}>
                    <FileText size={15} aria-hidden="true" />
                    <span><strong>{citation.documentTitle}</strong><small>Page {citation.pageNumber} · {citation.excerpt}</small></span>
                  </div>)}
                </div>}
                {message.role === 'assistant' && message.mode === 'evidence-only' &&
                  <p className="mode-note">Document evidence only · no AI-generated summary</p>}
              </div>
            </div>)}
            {busy && <div className="message assistant"><div className="bubble muted">Looking through the college documents…</div></div>}
          </div>
          <form className="composer" onSubmit={ask}>
            <label htmlFor="chat-question" className="sr-only">Your college question</label>
            <input id="chat-question" value={question} onChange={e => setQuestion(e.target.value)} placeholder="Ask a question…" maxLength={2000} disabled={busy} />
            <button type="submit" disabled={busy || !question.trim()} aria-label="Send question"><Send size={18} /></button>
          </form>
          <p className="disclaimer">Answers use uploaded college documents. Confirm important dates, fees, and eligibility with the college office.</p>
        </section>}
        {page === 'Documents' && <section className="contentpage">
          <div className="pagehead"><div><h1>College Documents</h1><p>Uploaded PDFs are searchable as sources for student answers.</p></div>
            <label className="primary uploadbtn"><Upload size={17} /> Upload PDF<input type="file" accept="application/pdf,.pdf" onChange={upload} /></label>
          </div>
          {status && <div className="notice" role="status">{status}</div>}
          {docsError ? <FailedState title="Documents could not be loaded" message={docsError} onRetry={() => void loadDocs()} /> :
          <div className="panel"><h3>Uploaded documents <span className="count">{docs.length}</span></h3>
            {docs.length === 0
              ? docsLoading ? <Loading /> : <div className="empty"><FileText size={32} /><b>No documents uploaded for this college</b><p>Upload a handbook, fee circular, or admissions notice to help students find answers.</p></div>
              : docs.map(document => <div className="docrow" key={document.id}><div className="pdficon"><FileText /></div><div><b>{document.title}</b><small>Uploaded {new Date(document.uploadedAt).toLocaleString()}</small></div><span className="tag">Ready</span></div>)}
          </div>}
          <div className="hint"><b>PDF requirements:</b> text-based files up to 15 MB. Scanned PDFs need OCR and cannot be searched yet.</div>
        </section>}
        {page === 'My Enquiries' && <section className="contentpage">
          <div className="pagehead"><div><h1>My Enquiries</h1><p>Ask an admissions question and follow the college’s response.</p></div><div className="page-actions">
            <button className="outline" type="button" onClick={() => setEnquiryOpen(open => !open)}><Plus size={17} /> New admission enquiry</button>
            <button className="primary" onClick={() => void startNewChat()}><Bot size={17} /> Ask AI</button>
          </div></div>
          {status && <div className="notice" role="status">{status}</div>}
          {enquiryOpen && <form className="panel enquiry-form" onSubmit={submitEnquiry}>
            <h2>Contact the admissions office</h2>
            <p>Your contact details will be shared with the selected college.</p>
            <div className="form-grid">
              <label>Full name<input required maxLength={100} value={enquiryDraft.studentName} onChange={e => setEnquiryDraft({ ...enquiryDraft, studentName: e.target.value })} /></label>
              <label>Email address<input required type="email" maxLength={254} value={enquiryDraft.studentEmail} onChange={e => setEnquiryDraft({ ...enquiryDraft, studentEmail: e.target.value })} /></label>
              <label>Phone number<input required type="tel" minLength={7} maxLength={30} value={enquiryDraft.studentPhone} onChange={e => setEnquiryDraft({ ...enquiryDraft, studentPhone: e.target.value })} /></label>
              <label>Course or program<input required maxLength={160} value={enquiryDraft.program} onChange={e => setEnquiryDraft({ ...enquiryDraft, program: e.target.value })} /></label>
              <label className="form-full">Your question<textarea required maxLength={2000} rows={4} value={enquiryDraft.question} onChange={e => setEnquiryDraft({ ...enquiryDraft, question: e.target.value })} /></label>
            </div>
            <div className="form-actions"><button className="primary" type="submit" disabled={enquiryBusy}>{enquiryBusy ? 'Sending…' : 'Send enquiry'}</button><button className="outline" type="button" onClick={() => setEnquiryOpen(false)}>Cancel</button></div>
          </form>}
          {loading ? <Loading /> : workspaceError ? <FailedState message={workspaceError} onRetry={() => void loadWorkspace()} /> : enquiries.length === 0
            ? <EmptyState icon={<MessageSquare size={30} />} title="No enquiries yet" text="Send an admissions question to a college or ask the AI Assistant for document-based guidance." action="Ask the AI Assistant" onClick={() => setPage('AI Assistant')} />
            : <div className="record-list">{enquiries.map(enquiry => <article className="record" key={enquiry.id}>
              <div className="record-head"><span className="record-college">{enquiry.collegeName}</span><span className={`enquiry-status status-${enquiry.status.toLowerCase()}`}>{enquiry.status.replace('_', ' ')}</span><time dateTime={enquiry.createdAt}>{new Date(enquiry.createdAt).toLocaleString()}</time></div>
              <h2>{enquiry.question}</h2>
              {enquiry.answer && <p>{enquiry.answer}</p>}
              {enquiry.staffReply && <div className="staff-response"><b>College response</b><p>{enquiry.staffReply}</p></div>}
              {!enquiry.answer && !enquiry.staffReply && <p className="awaiting-response">Your enquiry is with the admissions team. Their response will appear here.</p>}
              {enquiry.conversationId && <button className="text-action" onClick={() => {
                const conversation = conversations.find(item => item.id === enquiry.conversationId)
                if (conversation) void openConversation(conversation)
              }}>Open this conversation <ArrowUpRight size={15} /></button>}
            </article>)}</div>}
        </section>}
        {page === 'Saved Colleges' && <section className="contentpage">
          <div className="pagehead"><div><h1>Saved Colleges</h1><p>Keep the colleges you’re comparing close at hand.</p></div>
            <button className="primary" type="button" onClick={() => void saveSelectedCollege()} disabled={!selectedCollege || alreadySaved}>
              <Plus size={17} /> {alreadySaved ? 'Already saved' : `Save ${selectedCollege?.name || 'college'}`}
            </button>
          </div>
          {loading ? <Loading /> : workspaceError ? <FailedState message={workspaceError} onRetry={() => void loadWorkspace()} /> : savedColleges.length === 0
            ? <EmptyState icon={<Bookmark size={30} />} title="No saved colleges" text="Save the selected college to keep it in your list while you compare options." action="Save selected college" onClick={() => void saveSelectedCollege()} />
            : <div className="record-list">{savedColleges.map(saved => <article className="saved-row" key={saved.id}>
              <div><span className="record-college">College</span><h2>{saved.name}</h2><small>Saved {new Date(saved.savedAt).toLocaleDateString()}</small></div>
              <div className="saved-actions">
                <button className="outline" onClick={() => {
                  setCollegeId(String(saved.collegeId))
                  setPage('AI Assistant')
                }}>Ask about this college</button>
                <button className="icon-button" aria-label={`Remove ${saved.name} from saved colleges`} onClick={() => void removeCollege(saved.collegeId)}><Trash2 size={17} /></button>
              </div>
            </article>)}</div>}
        </section>}
        {page === 'Chat History' && <section className="contentpage">
          <div className="pagehead"><div><h1>Chat History</h1><p>Continue an earlier conversation, including its cited sources.</p></div><button className="primary" onClick={() => void startNewChat()}><Plus size={17} /> New chat</button></div>
          {loading ? <Loading /> : workspaceError ? <FailedState message={workspaceError} onRetry={() => void loadWorkspace()} /> : conversations.length === 0
            ? <EmptyState icon={<Clock size={30} />} title="No conversations yet" text="Your chats are saved automatically on this browser profile." action="Start a conversation" onClick={() => void startNewChat()} />
            : <div className="record-list">{conversations.map(conversation => <div className="history-entry" key={conversation.id}>
              <button className="history-row" onClick={() => void openConversation(conversation)}>
                <span className="history-icon"><MessageSquare size={19} /></span>
                <span className="history-copy"><strong>{conversation.title}</strong><small>{conversation.collegeName} · {conversation.preview}</small></span>
                <time dateTime={conversation.updatedAt}>{new Date(conversation.updatedAt).toLocaleDateString()}</time>
              </button>
              <button className="icon-button" aria-label={`Delete conversation: ${conversation.title}`} onClick={() => void deleteConversation(conversation)}><Trash2 size={17} /></button>
            </div>)}</div>}
        </section>}
        {page === 'College Admin' && <section className="contentpage">
          <div className="pagehead"><div><h1>College Admin</h1><p>Review and respond to enquiries for your configured college.</p></div>
            {adminAuthorization && <button className="outline" type="button" onClick={() => {
              setAdminAuthorization('')
              setAdminProfile(null)
              setAdminEnquiries([])
              setAdminUsername('')
              setAdminPassword('')
              setAdminError('')
            }}><LogOut size={16} /> Sign out</button>}
          </div>
          {adminError && <div className="error-banner" role="alert">{adminError}</div>}
          {!adminAuthorization
            ? <form className="panel admin-login" onSubmit={signInAdmin}>
              <div className="admin-login-icon"><Users size={24} /></div>
              <h2>College staff sign in</h2>
              <p>Use the staff account configured for this college deployment.</p>
              <label>Username<input autoComplete="username" required value={adminUsername} onChange={e => setAdminUsername(e.target.value)} /></label>
              <label>Password<input type="password" autoComplete="current-password" required value={adminPassword} onChange={e => setAdminPassword(e.target.value)} /></label>
              <button className="primary" type="submit"><LogIn size={16} /> Sign in</button>
              <small>Credentials are held in memory only and cleared when you sign out or close this page.</small>
            </form>
            : <div className="admin-workspace">
              <div className="notice">Managing enquiries for <b>{adminProfile?.collegeName || 'your college'}</b>.</div>
              {adminEnquiries.length === 0
                ? <div className="panel empty"><MessageSquare size={30} /><b>No admission enquiries yet</b><p>Student-submitted enquiries for this college will appear here.</p></div>
                : <div className="admin-queue">{adminEnquiries.map(enquiry => <AdminEnquiryCard
                  key={enquiry.id}
                  enquiry={enquiry}
                  busy={adminBusyId === enquiry.id}
                  onSave={(status, reply) => void updateAdminEnquiry(enquiry.id, status, reply)}
                />)}</div>}
            </div>}
        </section>}
        {page !== 'Dashboard' && page !== 'AI Assistant' && page !== 'Documents' &&
          page !== 'My Enquiries' && page !== 'Saved Colleges' && page !== 'Chat History' &&
          page !== 'College Admin' &&
          <section className="contentpage"><div className="pagehead"><div><h1>{page}</h1><p>Student workspace</p></div></div>
            <div className="panel empty"><HelpCircle size={32} /><b>This section is not available yet</b><p>For now, you can ask questions, review your enquiries, save colleges, and return to your chat history.</p><button className="primary" onClick={() => setPage('AI Assistant')}>Open AI Assistant</button></div>
          </section>}
      </main>
    </div>
  </div>
}

function Dashboard({
  docs, docsLoading, docsError, enquiries, savedColleges, conversations, loading, workspaceError, onRetry, setPage
}: {
  docs: DocumentInfo[]
  docsLoading: boolean
  docsError: string
  enquiries: Enquiry[]
  savedColleges: SavedCollege[]
  conversations: Conversation[]
  loading: boolean
  workspaceError: string
  onRetry: () => void
  setPage: (page: string) => void
}) {
  const recent = enquiries.slice(0, 4)
  return <section className="contentpage">
    <div className="greeting"><div><span className="eyebrow">STUDENT WORKSPACE</span><h1>Your college questions, in one place</h1><p>Ask for guidance, save colleges, and return to answers when you need them.</p></div>
      <span className="datechip">Selected college information</span>
    </div>
    <div className="stats">
      <Stat icon={<MessageSquare />} value={loading || !!workspaceError ? '—' : String(enquiries.length)} label="Saved enquiries" tint="purple" />
      <Stat icon={<CheckCircle2 />} value={loading || !!workspaceError ? '—' : String(conversations.length)} label="Conversations" tint="green" />
      <Stat icon={<Bookmark />} value={loading || !!workspaceError ? '—' : String(savedColleges.length)} label="Saved colleges" tint="amber" />
      <Stat icon={<FileText />} value={docsLoading || !!docsError ? '—' : String(docs.length)} label="College documents" tint="pink" />
    </div>
    <div className="dashgrid">
      <div className="panel enquiries"><div className="panelhead"><h3>Recent enquiries</h3><button onClick={() => setPage('My Enquiries')}>View all →</button></div>
        {loading ? <div className="empty compact" role="status"><b>Loading enquiries…</b></div> : workspaceError
          ? <div className="empty compact"><b>Your enquiries couldn’t be loaded</b><p>{workspaceError}</p><button className="text-action" onClick={onRetry}>Try again</button></div>
          : recent.length === 0
          ? <div className="empty compact"><b>No questions saved yet</b><p>Your answers and sources will appear here.</p><button className="text-action" onClick={() => setPage('AI Assistant')}>Ask a question <ArrowUpRight size={15} /></button></div>
          : recent.map(enquiry => <div className="enqrow" key={enquiry.id}><span className="bookmark"><MessageSquare size={15} /></span><div><b>{enquiry.question}</b><small>{enquiry.collegeName}</small></div><span className="status">Answered</span></div>)}
      </div>
      <div className="ai-card"><div className="glow"><Bot size={54} /></div><span className="eyebrow light">COLLEGE GUIDANCE</span><h2>Find an answer in college documents</h2><p>Get a clear response with the source document and page number.</p><button onClick={() => setPage('AI Assistant')}>Ask a question <span>→</span></button></div>
    </div>
    <div className="panel docsummary">    <div className="panelhead"><h3>College documents</h3><button onClick={() => setPage('Documents')}>Manage documents →</button></div>
      <div className="docsummaryrow"><div className="pdficon"><FileText /></div><div><b>{docsLoading ? 'Loading documents…' : docsError ? 'Documents could not be loaded' : `${docs.length} documents available`}</b><small>{docsError || (docs.length ? 'Answers can include citations from these documents.' : 'Upload college PDFs to make them searchable.')}</small></div><button className="outline" onClick={() => setPage('Documents')}>Open documents</button></div>
    </div>
  </section>
}

function Stat({ icon, value, label, tint }: { icon: ReactNode; value: string; label: string; tint: string }) {
  return <div className="stat"><span className={`staticon ${tint}`}>{icon}</span><div><b>{value}</b><small>{label}</small></div></div>
}

function EmptyState({ icon, title, text, action, onClick }: { icon: ReactNode; title: string; text: string; action: string; onClick: () => void }) {
  return <div className="panel empty"><span className="empty-icon">{icon}</span><b>{title}</b><p>{text}</p><button className="primary" onClick={onClick}>{action}</button></div>
}

function Loading() {
  return <div className="panel empty" role="status"><b>Loading your student workspace…</b></div>
}

function FailedState({ title = 'Your saved information couldn’t be loaded', message, onRetry }: { title?: string; message: string; onRetry: () => void }) {
  return <div className="panel empty" role="alert"><b>{title}</b><p>{message}</p><button className="primary" onClick={onRetry}>Try again</button></div>
}

function AdminEnquiryCard({
  enquiry, busy, onSave
}: {
  enquiry: AdminEnquiry
  busy: boolean
  onSave: (status: EnquiryStatus, staffReply: string) => void
}) {
  const [status, setStatus] = useState<EnquiryStatus>(enquiry.status)
  const [reply, setReply] = useState(enquiry.staffReply || '')

  useEffect(() => {
    setStatus(enquiry.status)
    setReply(enquiry.staffReply || '')
  }, [enquiry.status, enquiry.staffReply])

  return <article className="panel admin-enquiry">
    <div className="admin-enquiry-head">
      <div><span className={`enquiry-status status-${enquiry.status.toLowerCase()}`}>{enquiry.status.replace('_', ' ')}</span><time dateTime={enquiry.createdAt}>{new Date(enquiry.createdAt).toLocaleString()}</time></div>
      <span className="record-college">{enquiry.collegeName}</span>
    </div>
    <h2>{enquiry.question}</h2>
    <div className="applicant-details">
      <b>{enquiry.studentName}</b><span>{enquiry.program}</span>
      <a href={`mailto:${encodeURIComponent(enquiry.studentEmail)}`}><Mail size={14} />{enquiry.studentEmail}</a>
      <a href={`tel:${encodeURIComponent(enquiry.studentPhone)}`}><Phone size={14} />{enquiry.studentPhone}</a>
    </div>
    <form className="admin-reply-form" onSubmit={event => {
      event.preventDefault()
      onSave(status, status === 'RESPONDED' ? reply : '')
    }}>
      <label>Status<select value={status} onChange={event => {
        const value = event.target.value
        if (value === 'NEW' || value === 'IN_PROGRESS' || value === 'RESPONDED') setStatus(value)
      }}>
        <option value="NEW">New</option>
        <option value="IN_PROGRESS">In progress</option>
        <option value="RESPONDED">Responded</option>
      </select></label>
      <label>Response to student<textarea rows={3} maxLength={4000} value={reply} onChange={event => setReply(event.target.value)} disabled={status !== 'RESPONDED'} placeholder={status === 'RESPONDED' ? 'Write an admissions response…' : 'Set status to Responded to write a response.'} /></label>
      <div className="form-actions"><button className="primary" type="submit" disabled={busy || (status === 'RESPONDED' && !reply.trim())}>{busy ? 'Saving…' : 'Save update'}</button>
        {enquiry.staffReply && <span className="saved-reply-note">Last response is visible in the student portal.</span>}
      </div>
    </form>
  </article>
}
