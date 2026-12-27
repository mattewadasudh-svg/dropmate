import { useEffect, useState } from 'react'

const input = 'w-full rounded-xl border border-slate-300 bg-white p-3 text-base'
const button = 'w-full rounded-xl bg-sky-600 p-3 font-semibold text-white'

export default function Profile() {
  const [user, setUser] = useState(null)
  const [name, setName] = useState('')
  const [phone, setPhone] = useState('')
  const [aadhaar, setAadhaar] = useState('')
  const [message, setMessage] = useState('')

  function logout() {
    localStorage.removeItem('token')
    location.reload()
  }

  async function call(path, body) {
    const res = await fetch('/api/users/me' + path, {
      method: body ? 'POST' : 'GET',
      headers: { Authorization: `Bearer ${localStorage.getItem('token')}` },
      body: body && new URLSearchParams(body),
    })
    if (res.status === 401) return logout()
    if (!res.ok) return setMessage('Please check what you entered')
    const data = await res.json()
    setUser(data)
    setName(data.name || '')
    setPhone(data.phone || '')
    setMessage('')
  }

  useEffect(() => { call('') }, [])

  if (!user) return <p>{message || 'Loading...'}</p>

  return (
    <div className="space-y-3">
      <div className="rounded-2xl bg-white p-4 text-center shadow">
        <div className="mx-auto flex h-20 w-20 items-center justify-center rounded-full bg-sky-100 text-3xl font-bold text-sky-700">
          {(user.name || user.email)[0].toUpperCase()}
        </div>
        <p className="mt-2 text-xl font-bold">{user.name || 'Add your name'}</p>
        <p className="text-sm break-all text-slate-500">{user.email}</p>
        <p className={`mt-2 font-semibold ${user.aadhaarVerified ? 'text-emerald-600' : 'text-amber-600'}`}>
          {user.aadhaarVerified ? `✅ Aadhaar checked (${user.maskedAadhaar})` : 'Aadhaar not checked'}
        </p>
      </div>
      <input className={input} placeholder="Your name" value={name}
             onChange={e => setName(e.target.value)} />
      <button className={button} onClick={() => call('/name', { name })}>Save name</button>
            <input className={input} inputMode="numeric" maxLength={10} placeholder="Mobile number"
             value={phone} onChange={e => setPhone(e.target.value)} />
      <button className={button} onClick={() => call('/phone', { phone })}>Save number</button>
      {!user.aadhaarVerified && (
        <>
          <input className={input} inputMode="numeric" maxLength={12} placeholder="12-digit number (demo)"
                 value={aadhaar} onChange={e => setAadhaar(e.target.value)} />
          <button className={button} onClick={() => call('/aadhaar', { number: aadhaar })}>
            Check Aadhaar
          </button>
        </>
      )}
      <p className="text-red-600">{message}</p>
      <button className="w-full p-3 text-slate-500" onClick={logout}>Log out</button>
    </div>
  )
}