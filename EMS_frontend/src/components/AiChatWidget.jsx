import { useEffect, useRef, useState } from 'react'
import PropTypes from 'prop-types'
import { useAuth } from '../context/AuthContext'
import {
  aiChat, aiCitationHref, aiConfirmLeave, aiLeaveBalance, aiLeavePolicy, aiLeavePreview,
} from '../services/AiService'

const AiChatWidget = ({ onLeaveConfirmed }) => {
  const { hasRole } = useAuth()
  const canUseLeave = hasRole('EMPLOYEE') || hasRole('MANAGER')
  const [open, setOpen] = useState(false)
  const [input, setInput] = useState('')
  const [busy, setBusy] = useState('')
  const [error, setError] = useState('')
  const [messages, setMessages] = useState([])
  const [showDates, setShowDates] = useState(false)
  const [preview, setPreview] = useState(null)
  const bodyRef = useRef(null)

  useEffect(() => {
    const body = bodyRef.current
    if (body) body.scrollTop = body.scrollHeight
  }, [busy, error, messages, open, preview])

  function reply(text, citation) {
    setMessages((previous) => [...previous, { role: 'assistant', text, citation }])
  }

  async function perform(progress, request, onSuccess, failure) {
    if (busy) return
    setError('')
    setBusy(progress)
    try {
      const { data } = await request()
      onSuccess(data)
    } catch (requestError) {
      setError(requestError.response?.data?.message || failure)
    } finally {
      setBusy('')
    }
  }

  function send(event) {
    event.preventDefault()
    const text = input.trim()
    if (!text || busy) return
    setMessages((previous) => [...previous, { role: 'user', text }])
    setInput('')
    perform('Assistant is typing…', () => aiChat(text), (data) => {
      reply(data.reply, data.citation)
      if (data.preview) {
        setPreview(data.preview)
        setShowDates(false)
      }
    }, 'AI is unavailable.')
  }

  function showBalance() {
    perform('Checking your balance…', aiLeaveBalance, ({ year, balance }) => {
      reply(`Your ${year} leave balance is ${balance} working days.`)
    }, 'Could not load your leave balance.')
  }

  function showPolicy() {
    perform('Reading the leave policy…', aiLeavePolicy, (data) => {
      reply(data.reply, data.citation)
    }, 'Could not load the leave policy.')
  }

  function preparePreview(event) {
    event.preventDefault()
    const fields = new FormData(event.currentTarget)
    const dates = { startDate: fields.get('startDate'), endDate: fields.get('endDate') }
    perform('Preparing your leave preview…', () => aiLeavePreview(dates), (data) => {
      setPreview(data)
      setShowDates(false)
    }, 'Could not prepare a leave preview.')
  }

  function confirm() {
    perform('Submitting your leave request…', () => aiConfirmLeave(preview.id), ({ id, status }) => {
      const outcome = status === 'PENDING' ? 'pending manager approval' : status.toLowerCase()
      reply(`Leave request #${id} is ${outcome}.`)
      setPreview(null)
      onLeaveConfirmed()
    }, 'Could not verify whether the request was submitted. Retry this confirmation or check My Leave.')
  }

  return (
    <>
      <button
        className="btn btn-primary rounded-circle shadow"
        onClick={() => setOpen((previous) => !previous)}
        style={{ position: 'fixed', bottom: 24, right: 24, width: 56, height: 56, zIndex: 1050 }}
        title="HR Assistant"
        aria-label="HR Assistant"
        aria-expanded={open}
        aria-controls="hr-assistant-panel"
        type="button"
      >
        {open ? '×' : 'AI'}
      </button>

      {open && (
        <section
          id="hr-assistant-panel"
          aria-label="HR Assistant"
          className="card shadow"
          style={{ position: 'fixed', bottom: 92, right: 24, width: 380, maxWidth: '90vw', maxHeight: 'calc(100dvh - 108px)', zIndex: 1050 }}
        >
          <h2 className="card-header h6 bg-dark text-white py-2">HR Assistant</h2>
          <div
            ref={bodyRef}
            className="card-body p-2"
            style={{ minHeight: 0, maxHeight: 320, overflowY: 'auto', background: '#f8f9fa' }}
          >
            <p className="small mb-2">
              {canUseLeave
                ? 'Ask about the workforce, your leave balance, or the leave policy. Include dates to prepare a leave request.'
                : 'Ask about the workforce.'}
            </p>
            <div role="log" aria-label="Conversation">
              {messages.map(({ role, text, citation }, index) => {
                const source = citation && aiCitationHref(citation.url)
                return (
                  <div key={index} className={`d-flex mb-2 ${role === 'user' ? 'justify-content-end' : 'justify-content-start'}`}>
                    <div
                      className={`p-2 rounded text-break ${role === 'user' ? 'bg-primary text-white' : 'bg-white border'}`}
                      style={{ maxWidth: '90%', whiteSpace: 'pre-wrap' }}
                    >
                      {text}
                      {source && <a className="d-block small mt-1" href={source} target="_blank" rel="noreferrer">{citation.title}</a>}
                    </div>
                  </div>
                )
              })}
            </div>
            {preview && canUseLeave && (
              <section className="border rounded bg-white p-2 mb-2" aria-label="Leave preview">
                <h3 className="h6">Leave preview</h3>
                <dl className="small mb-2">
                  <dt>Start date</dt><dd><time dateTime={preview.startDate}>{preview.startDate}</time></dd>
                  <dt>End date</dt><dd><time dateTime={preview.endDate}>{preview.endDate}</time></dd>
                  <dt>Working days</dt><dd>{preview.days}</dd>
                  <dt>Current balance</dt><dd>{preview.balance} working days</dd>
                  <dt>Expires</dt><dd><time dateTime={preview.expiresAt}>{new Date(preview.expiresAt).toLocaleString()}</time></dd>
                </dl>
                <p className="small mb-2">Confirmation submits this request for manager approval.</p>
                <div className="d-flex flex-wrap gap-2">
                  <button type="button" className="btn btn-success btn-sm" disabled={!!busy} onClick={confirm}>Confirm leave request</button>
                  <button type="button" className="btn btn-outline-secondary btn-sm" disabled={!!busy} onClick={() => { setPreview(null); setError('') }}>Discard preview</button>
                </div>
              </section>
            )}
            {error && <div className="alert alert-danger p-2 small mb-0" role="alert">{error}</div>}
            {busy && <p className="text-muted small mb-0" role="status">{busy}</p>}
          </div>
          {canUseLeave && (
            <div className="border-top px-2 pt-2 pb-1">
              <div className="d-flex gap-1 flex-wrap">
                <button type="button" className="btn btn-outline-secondary btn-sm" disabled={!!busy} onClick={showBalance}>My leave balance</button>
                <button type="button" className="btn btn-outline-secondary btn-sm" disabled={!!busy} onClick={showPolicy}>Leave policy</button>
                <button type="button" className="btn btn-outline-secondary btn-sm" disabled={!!busy} onClick={() => setShowDates((value) => !value)} aria-expanded={showDates}>Choose leave dates</button>
              </div>
              {showDates && (
                <form onSubmit={preparePreview} className="mt-2">
                  <div className="row gx-2 mb-2">
                    <label className="col-6 small">
                      Start date
                      <input name="startDate" type="date" className="form-control form-control-sm" defaultValue={preview?.startDate} required disabled={!!busy} />
                    </label>
                    <label className="col-6 small">
                      End date
                      <input name="endDate" type="date" className="form-control form-control-sm" defaultValue={preview?.endDate} required disabled={!!busy} />
                    </label>
                  </div>
                  <button type="submit" className="btn btn-outline-primary btn-sm" disabled={!!busy}>Preview leave request</button>
                </form>
              )}
            </div>
          )}
          <form onSubmit={send} className="card-footer p-2">
            <small className="d-block mb-1 text-muted">Chat sends your text to the configured AI provider. Use synthetic data only.</small>
            <div className="input-group">
              <input
                type="text"
                className="form-control"
                aria-label="Message"
                placeholder="Ask something…"
                value={input}
                onChange={(event) => setInput(event.target.value)}
                maxLength={1000}
                disabled={!!busy}
              />
              <button className="btn btn-primary" type="submit" disabled={!!busy || !input.trim()}>Send</button>
            </div>
          </form>
        </section>
      )}
    </>
  )
}

AiChatWidget.propTypes = {
  onLeaveConfirmed: PropTypes.func.isRequired,
}

export default AiChatWidget
