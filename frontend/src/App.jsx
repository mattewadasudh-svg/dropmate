import { useState } from 'react'
import Home from './Home'
import Banner from './Banner'
import Info from './Info'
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
      setMessage('Could not send OTP. Wait a minute and try again.')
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
    <main className="min-h-dvh bg-linear-to-br from-sky-100 via-white to-emerald-100 p-6">
      <div className="mx-auto max-w-6xl">
        <b className="text-3xl text-sky-700">Drop<span className="text-emerald-500">Mate</span></b>

        <div className="grid items-center gap-10 py-10 md:min-h-[75dvh] md:grid-cols-2">
          <div className="space-y-5">
            <h1 className="text-5xl font-extrabold leading-tight text-sky-700 md:text-7xl">
              Send it with someone <span className="text-emerald-500">going your way.</span>
            </h1>
            <p className="text-xl text-slate-600">Verified travelers. OTP handovers. Live tracking.</p>
            <div className="space-y-3 rounded-3xl bg-white p-5 shadow-xl">
              <input className={input} type="email" placeholder="Your email"
                     value={email} onChange={e => setEmail(e.target.value)} />
              {sent && <input className={input} inputMode="numeric" placeholder="6-digit OTP"
                              value={otp} onChange={e => setOtp(e.target.value)} />}
              <button className={button} onClick={sent ? verify : sendOtp}>
                {sent ? 'Verify OTP' : 'Send OTP'}
              </button>
              <p className="text-sm text-slate-500">{message}</p>
            </div>
          </div>
          <img src={photo} alt="Handing over a parcel"
               className="h-64 w-full rotate-2 rounded-[2.5rem] border-8 border-white object-cover shadow-2xl md:h-[30rem]" />
        </div>

        <Info />
      </div>
    </main>
  )
}