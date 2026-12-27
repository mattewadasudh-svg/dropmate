import { useState } from 'react'
import Home from './Home'
import Banner from './Banner'
import photo from './assets/travel1.jpg'
const input = 'w-full rounded-xl border border-slate-300 p-3 text-base'
const button = 'w-full rounded-xl bg-sky-600 p-3 font-semibold text-white'

export default function App() {
  const [email, setEmail] = useState('')
  const [otp, setOtp] = useState('')
  const [sent, setSent] = useState(false)
  const [token, setToken] = useState(localStorage.getItem('token'))
  const [message, setMessage] = useState('')

  async function post(path, params) {
    const res = await fetch(`/api/auth/${path}?${new URLSearchParams(params)}`, { method: 'POST' })
    if (!res.ok) throw new Error()
    return res
  }

  async function sendOtp() {
    setMessage('Sending...')
    try {
      await post('send-otp', { email })
      setSent(true)
      setMessage('Check your email')
    } catch {
      setMessage('Could not send OTP')
    }
  }

  async function verify() {
    try {
      const data = await (await post('verify-otp', { email, otp })).json()
      localStorage.setItem('token', data.token)
      setToken(data.token)
    } catch {
      setSent(false)
      setOtp('')
      setMessage('Wrong OTP. Please request a new one.')
    }
  }

  function logout() {
    localStorage.removeItem('token')
    location.reload()
  }
  if (token) return <Home />
  return (
    <main className="min-h-dvh bg-slate-50">
      <div className="mx-auto max-w-md space-y-4 p-6">
        <h1 className="pt-10 text-3xl font-bold text-sky-700">DropMate</h1>
        <p className="text-slate-600">Send parcels with people already going your way.</p>
                <Banner photo={photo} />
        {token ? (
          <>
            <p>You're logged in ✅</p>
            <button className={button} onClick={logout}>Log out</button>
          </>
        ) : (
          <>
            <input className={input} type="email" placeholder="Your email"
                   value={email} onChange={e => setEmail(e.target.value)} />
            {sent && (
              <input className={input} inputMode="numeric" placeholder="6-digit OTP"
                     value={otp} onChange={e => setOtp(e.target.value)} />
            )}
            <button className={button} onClick={sent ? verify : sendOtp}>
              {sent ? 'Verify OTP' : 'Send OTP'}
            </button>
            <p className="text-sm text-slate-500">{message}</p>
          </>
        )}
      </div>
    </main>
  )
}