import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'

const FALLBACK_PROMPTS = [
  'What games do you sell?',
  "What's the cheapest game?",
  'Games for 2 players',
  'Party games',
  'How much is Wingspan?',
  'How does checkout work?',
]

const WELCOME = 'Ask me about a game, stock, or checkout.'

function safeLinks(links) {
  if (!Array.isArray(links)) return []
  return links.filter(
    (link) =>
      link &&
      typeof link.label === 'string' &&
      typeof link.itemId === 'string' &&
      /^[A-Za-z0-9_-]+$/.test(link.itemId),
  )
}

export default function ChatWidget() {
  const [open, setOpen] = useState(false)
  const [prompts, setPrompts] = useState(FALLBACK_PROMPTS)
  const [messages, setMessages] = useState([{ id: 'welcome', role: 'bot', text: WELCOME, links: [] }])
  const [text, setText] = useState('')
  const [pending, setPending] = useState(false)
  const pendingRef = useRef(false)
  const logRef = useRef(null)
  const inputRef = useRef(null)
  const nextId = useRef(1)

  useEffect(() => {
    let cancelled = false
    api
      .get('/api/chat/suggestions')
      .then((data) => {
        if (!cancelled && Array.isArray(data) && data.length > 0 && data.every((item) => typeof item === 'string')) {
          setPrompts(data)
        }
      })
      .catch(() => {})
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    if (!open) return undefined
    inputRef.current?.focus()
    function onKey(event) {
      if (event.key === 'Escape') setOpen(false)
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [open])

  useEffect(() => {
    const log = logRef.current
    if (log) log.scrollTop = log.scrollHeight
  }, [messages, pending, open])

  function push(role, messageText, links = []) {
    const id = `m${nextId.current++}`
    setMessages((current) => {
      const next = [...current, { id, role, text: messageText, links }]
      return next.length > 40 ? next.slice(next.length - 40) : next
    })
  }

  async function ask(raw) {
    const message = (raw || '').trim().slice(0, 500)
    if (!message || pendingRef.current) return
    pendingRef.current = true
    setPending(true)
    setText('')
    push('user', message)
    try {
      const data = await api.post('/api/chat', { message })
      const reply = typeof data?.reply === 'string' && data.reply.trim()
        ? data.reply.trim()
        : 'I can help with the catalog and checkout. Pick a question below.'
      push('bot', reply, safeLinks(data?.links))
      if (Array.isArray(data?.suggestions) && data.suggestions.every((item) => typeof item === 'string') && data.suggestions.length) {
        setPrompts(data.suggestions.slice(0, 6))
      }
    } catch {
      push('bot', 'I couldn’t reach the store just now. Please try that again.')
    } finally {
      pendingRef.current = false
      setPending(false)
    }
  }

  function onSubmit(event) {
    event.preventDefault()
    ask(text)
  }

  return (
    <div className="help-dock">
      {open ? (
        <section className="help-panel" role="dialog" aria-label="Help">
          <header className="help-head">
            <div>
              <strong>Help</strong>
              <span>Catalog and checkout</span>
            </div>
            <button type="button" className="help-close" onClick={() => setOpen(false)}>
              Close
            </button>
          </header>
          <div className="help-log" ref={logRef} aria-live="polite">
            {messages.map((message) => (
              <div key={message.id} className={`help-msg ${message.role}`}>
                <p>{message.text}</p>
                {message.links.length > 0 && (
                  <div className="help-links">
                    {message.links.map((link) => (
                      <Link key={link.itemId} to={`/items/${link.itemId}`}>
                        {link.label}
                      </Link>
                    ))}
                  </div>
                )}
              </div>
            ))}
            {pending && <p className="help-status">Checking the catalog…</p>}
          </div>
          <div className="help-suggest">
            {prompts.map((prompt) => (
              <button key={prompt} type="button" disabled={pending} onClick={() => ask(prompt)}>
                {prompt}
              </button>
            ))}
          </div>
          <form className="help-form" onSubmit={onSubmit}>
            <input
              ref={inputRef}
              value={text}
              maxLength={500}
              autoComplete="off"
              placeholder="Ask about a game"
              aria-label="Question"
              onChange={(event) => setText(event.target.value)}
            />
            <button type="submit" disabled={pending || !text.trim()}>
              Send
            </button>
          </form>
        </section>
      ) : (
        <button type="button" className="help-launcher" onClick={() => setOpen(true)}>
          <span className="help-mark" aria-hidden="true" />
          Help
        </button>
      )}
    </div>
  )
}
