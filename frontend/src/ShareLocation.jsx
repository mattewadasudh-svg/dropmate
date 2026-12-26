import { useEffect, useState } from 'react'

export default function ShareLocation({ id }) {
  const [on, setOn] = useState(false)
  const [message, setMessage] = useState('')

  useEffect(() => {
    if (!on) return
    let last
    const send = async () => {
      if (!last) return
      const { latitude: lat, longitude: lng } = last
      const res = await fetch(`/api/bookings/${id}/location?lat=${lat}&lng=${lng}`, {
        method: 'POST',
        headers: { Authorization: `Bearer ${localStorage.getItem('token')}` },
      })
      setMessage(res.ok ? 'Sharing your location' : 'Could not send')
    }
    const watch = navigator.geolocation.watchPosition(
      p => { last = p.coords; send() },
      () => setMessage('Location not available. Allow it in Chrome.'))
    const timer = setInterval(send, 10000)   // so a late viewer still gets it
    return () => { navigator.geolocation.clearWatch(watch); clearInterval(timer) }
  }, [on, id])

  return (
    <div>
      <button className="font-semibold text-sky-600" onClick={() => { setOn(!on); setMessage('') }}>
        {on ? 'Stop sharing' : 'Share location'}
      </button>
      <p className="text-sm text-slate-500">{message}</p>
    </div>
  )
}