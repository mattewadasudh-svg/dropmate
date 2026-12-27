import { useEffect, useState } from 'react'
import LiveMap from './LiveMap'
import ShareLocation from './ShareLocation'

const words = { BOOKED: 'Booked', IN_TRANSIT: 'On the way', DELIVERED: 'Delivered', CANCELLED: 'Cancelled' }
const titles = { sender: 'You are sending', traveler: 'You are carrying', receiver: 'Coming to you' }

export default function Activity() {
  const [list, setList] = useState([])
  const [otp, setOtp] = useState({})
  const [message, setMessage] = useState('')
  const headers = { Authorization: `Bearer ${localStorage.getItem('token')}` }

  async function load() {
    const res = await fetch('/api/bookings/mine', { headers })
    if (res.ok) setList(await res.json())
    else setMessage('Could not load. Try logging in again.')
  }

  useEffect(() => { load() }, [])

  async function act(path) {
    const res = await fetch('/api/bookings/' + path, { method: 'POST', headers })
    setMessage(res.ok ? 'Done' : 'Not allowed: check the OTP and payment')
    load()
  }

  return (
    <div className="space-y-3">
      <h2 className="text-2xl font-bold">My activity</h2>
      <p>{message}</p>
      {list.map(b => {
        const step = b.status === 'BOOKED' ? 'pickup' : b.status === 'IN_TRANSIT' ? 'deliver' : null
        return (
          <div key={b.id} className="space-y-2 rounded-2xl bg-white p-4 shadow">
            <p className="font-semibold">#{b.id} · {b.route}</p>
            <p className="text-sm text-slate-500">{titles[b.role]}: {b.item}</p>
            <p>
              {words[b.status]}{b.cancelledBy && ` by ${b.cancelledBy}`}
              {b.role !== 'receiver' && ` · Payment: ${b.payment === 'CREATED' ? 'NOT PAID' : b.payment}`}
            </p>
            {b.contacts.map(c => <p key={c} className="text-sm break-words">{c}</p>)}
            {b.pickupOtp && b.status === 'BOOKED' && <p>Pickup OTP: <b>{b.pickupOtp}</b></p>}
            {b.deliveryOtp && <p>Delivery OTP: <b>{b.deliveryOtp}</b> (share only after you get the parcel)</p>}
            {b.status === 'IN_TRANSIT' && (b.role === 'traveler'
              ? <ShareLocation id={b.id} />
              : <LiveMap id={b.id} onStatus={load} />)}
            {b.role === 'traveler' && step && (
              <div className="flex gap-2">
                <input className="min-w-0 flex-1 rounded-xl border border-slate-300 p-3"
                       placeholder={step === 'pickup' ? 'Pickup OTP' : 'Delivery OTP'}
                       value={otp[b.id] || ''}
                       onChange={e => setOtp({ ...otp, [b.id]: e.target.value })} />
                <button className="rounded-xl bg-sky-600 px-4 font-semibold text-white"
                        onClick={() => { act(`${b.id}/${step}?otp=${otp[b.id] || ''}`); setOtp({}) }}>
                  Confirm
                </button>
              </div>
            )}
            {b.role !== 'receiver' && b.status === 'BOOKED' && (
              <button className="text-red-600" onClick={() => act(`${b.id}/cancel`)}>Cancel booking</button>
            )}
          </div>
        )
      })}
    </div>
  )
}