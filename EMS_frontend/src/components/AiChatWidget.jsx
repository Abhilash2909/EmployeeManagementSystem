import { useEffect, useRef, useState } from 'react'
import { aiChat } from '../services/AiService'

const AiChatWidget = () => {
  const [open, setOpen] = useState(false)
  const [input, setInput] = useState('')
  const [loading, setLoading] = useState(false)
  const [messages, setMessages] = useState([
    { role: 'assistant', text: "Hi! I'm your HR assistant. Ask me about the workforce." },
  ])
  const bodyRef = useRef(null)

  useEffect(() => {
    if (bodyRef.current) {
      bodyRef.current.scrollTop = bodyRef.current.scrollHeight
    }
  }, [messages, open])

  const send = (e) => {
    e?.preventDefault()
    const text = input.trim()
    if (!text || loading) return

    setMessages((prev) => [...prev, { role: 'user', text }])
    setInput('')
    setLoading(true)

    aiChat(text)
      .then((response) => {
        setMessages((prev) => [...prev, { role: 'assistant', text: response.data.reply }])
      })
      .catch((err) => {
        const msg = err.response?.data?.message || 'AI is unavailable.'
        setMessages((prev) => [...prev, { role: 'assistant', text: `⚠ ${msg}` }])
      })
      .finally(() => setLoading(false))
  }

  return (
    <>
      <button
        className="btn btn-primary rounded-circle shadow"
        onClick={() => setOpen((o) => !o)}
        style={{ position: 'fixed', bottom: 24, right: 24, width: 56, height: 56, zIndex: 1050 }}
        title="HR Assistant"
      >
        {open ? '×' : 'AI'}
      </button>

      {open && (
        <div
          className="card shadow"
          style={{ position: 'fixed', bottom: 92, right: 24, width: 340, maxWidth: '90vw', zIndex: 1050 }}
        >
          <div className="card-header bg-dark text-white py-2">HR Assistant</div>
          <div
            ref={bodyRef}
            className="card-body p-2"
            style={{ height: 320, overflowY: 'auto', background: '#f8f9fa' }}
          >
            {messages.map((m, i) => (
              <div key={i} className={`d-flex mb-2 ${m.role === 'user' ? 'justify-content-end' : 'justify-content-start'}`}>
                <div
                  className={`p-2 rounded ${m.role === 'user' ? 'bg-primary text-white' : 'bg-white border'}`}
                  style={{ maxWidth: '85%', whiteSpace: 'pre-wrap' }}
                >
                  {m.text}
                </div>
              </div>
            ))}
            {loading && <div className="text-muted small">Assistant is typing…</div>}
          </div>
          <small className="px-2 text-muted">OpenAI receives your text, department names and workforce counts. Use synthetic data only.</small>
          <form onSubmit={send} className="card-footer p-2">
            <div className="input-group">
              <input
                type="text"
                className="form-control"
                placeholder="Ask something…"
                value={input}
                onChange={(e) => setInput(e.target.value)}
                disabled={loading}
              />
              <button className="btn btn-primary" type="submit" disabled={loading}>Send</button>
            </div>
          </form>
        </div>
      )}
    </>
  )
}

export default AiChatWidget
