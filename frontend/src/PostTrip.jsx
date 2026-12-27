import { useState } from 'react'
import PlaceInput from './PlaceInput'
import Banner from './Banner'
import photo from './assets/travel3.jpg'
const input = 'mt-1 w-full rounded-xl border border-slate-300 bg-white p-3 text-base'

export default function PostTrip() {
  const [trip, setTrip] = useState({ from: 'null', to: 'null', time: '', weight: '', price: '' })
  const [message, setMessage] = useState('')

  const field = name => ({
    className: input,
    value: trip[name],
    onChange: e => setTrip({ ...trip, [name]: e.target.value }),
  })

  async function publish() {
    const { from, to, time, weight, price } = trip
    if (!from || !to || from.name === to.name || !time || !(weight > 0) || !(price > 0)) {      return setMessage('Please fill all fields correctly')
    }
        const { name: fromCity, lat: fromLat, lng: fromLng } = from
    const { name: toCity, lat: toLat, lng: toLng } = to
    const res = await fetch('/api/trips', {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${localStorage.getItem('token')}`,
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({ fromCity, fromLat, fromLng, toCity, toLat, toLng,
        departureTime: time, availableWeightKg: weight, pricePerKg: price }),
    })
    if (res.status === 401) {
      localStorage.removeItem('token')
      return location.reload()
    }
    if (res.status === 403) return setMessage('Check your Aadhaar in Profile first')
    setMessage(res.ok ? 'Trip published' : 'Could not publish. Use a future date.')
  }


  return (
    <div className="space-y-3">
            <Banner photo={photo} />
      <h2 className="text-2xl font-bold">Post your trip</h2>
      <PlaceInput placeholder="From" onPick={p => setTrip(t => ({ ...t, from: p }))} />
      <PlaceInput placeholder="To" onPick={p => setTrip(t => ({ ...t, to: p }))} />
              <label className="block">Travelling by
        <select {...field('vehicle')}>
          <option>Car</option><option>Bus</option><option>Train</option><option>Flight</option>
        </select>
      </label>
      <label className="block">Leaving on <input type="datetime-local" {...field('time')} /></label>
      <label className="block">Free weight (kg) <input type="number" {...field('weight')} /></label>
      <label className="block">Price per kg (₹) <input type="number" {...field('price')} /></label>
      <button className="w-full rounded-xl bg-sky-600 p-3 font-semibold text-white" onClick={publish}>
        Publish trip
      </button>
      <p>{message}</p>
    </div>
  )
}