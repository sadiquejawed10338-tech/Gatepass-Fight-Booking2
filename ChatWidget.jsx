import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { MessageCircle, Send, X } from 'lucide-react'
import { api } from '../api/client.js'
import { useAuth } from '../context/AuthContext.jsx'

const SUGGESTIONS = [
  'Which flights go from Delhi to Mumbai tomorrow?',
  'What is the status of my latest ticket?',
  'When does my next flight leave?',
]

export default function ChatWidget() {
  const { user } = useAuth()
  const [open, setOpen] = useState(false)
  const [messages, setMessages] = useState([]) // { role: 'user' | 'assistant', text, sources?, error? }
  const [input, setInput] = useState('')
  const [busy, setBusy] = useState(false)
  const endRef = useRef(null)
  const inputRef = useRef(null)

  useEffect(() => {
    endRef.current?.scrollIntoView({ block: 'end' })
  }, [messages, busy, open])

  useEffect(() => {
    if (open) inputRef.current?.focus()
    const onKey = (e) => e.key === 'Escape' && setOpen(false)
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [open])

  // A different person signing in must never see the previous person's conversation
  useEffect(() => setMessages([]), [user?.id])

  const send = async (text) => {
    const question = text.trim()
    if (!question || busy) return
    const history = messages.filter((m) => !m.error).slice(-6).map((m) => ({ role: m.role, text: m.text }))
    setMessages((m) => [...m, { role: 'user', text: question }])
    setInput('')
    setBusy(true)
    try {
      const res = await api.chat({ message: question, history })
      setMessages((m) => [...m, { role: 'assistant', text: res.reply, sources: res.sources }])
    } catch (err) {
      setMessages((m) => [...m, { role: 'assistant', text: err.message, error: true }])
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <button className="chat-fab" onClick={() => setOpen((o) => !o)} aria-expanded={open} aria-controls="chat-panel">
        {open ? <X size={22} /> : <MessageCircle size={22} />}
        <span>{open ? 'Close' : 'Ask Gatepass'}</span>
      </button>

      {open && (
        <section className="chat" id="chat-panel" aria-label="Gatepass assistant">
          <header className="chat-head">
            <h2>Gatepass assistant</h2>
            <p>Answers from live flights and your own tickets.</p>
          </header>

          {!user ? (
            <div className="chat-gate">
              <p>Sign in so the assistant can look up your tickets.</p>
              <Link to="/login" className="btn btn-primary" onClick={() => setOpen(false)}>Sign in</Link>
            </div>
          ) : (
            <>
              <div className="chat-log" aria-live="polite">
                {messages.length === 0 && (
                  <div className="chat-intro">
                    <p>Ask about flight times, seats and fares, or about a ticket you booked.</p>
                    <div className="chips">
                      {SUGGESTIONS.map((s) => (
                        <button key={s} className="chip" onClick={() => send(s)}>{s}</button>
                      ))}
                    </div>
                  </div>
                )}

                {messages.map((m, i) => (
                  <div key={i} className={`msg msg-${m.role} ${m.error ? 'msg-error' : ''}`}>
                    <p>{m.text}</p>
                    {m.sources?.length > 0 && (
                      <details className="msg-sources">
                        <summary>Based on {m.sources.length} records</summary>
                        <ul>{m.sources.map((s, j) => <li key={j}>{s}</li>)}</ul>
                      </details>
                    )}
                  </div>
                ))}

                {busy && <div className="msg msg-assistant msg-typing" aria-label="Assistant is typing"><span /><span /><span /></div>}
                <div ref={endRef} />
              </div>

              <form className="chat-input" onSubmit={(e) => { e.preventDefault(); send(input) }}>
                <label htmlFor="chat-q" className="sr-only">Your question</label>
                <input
                  id="chat-q"
                  ref={inputRef}
                  value={input}
                  onChange={(e) => setInput(e.target.value)}
                  maxLength={500}
                  placeholder="Ask about a flight or ticket"
                  autoComplete="off"
                />
                <button className="btn btn-primary" disabled={busy || !input.trim()} aria-label="Send question">
                  <Send size={18} />
                </button>
              </form>
            </>
          )}
        </section>
      )}
    </>
  )
}
