import { useState } from 'react'
import Book from './Book'
import Banner from './Banner'
import photo from './assets/travel2.jpg'
import PlaceInput from './PlaceInput'
const input = 'w-full rounded-xl border border-slate-300 bg-white p-3 text-base'

export default function Search() {
 const [from, setFrom] = useState(null)
  const [to, setTo] = useState(null)
  const [weight, setWeight] = useState('0.5')
  const [trips, setTrips] = useState(null)
  const [error, setError] = useState('')
  const [selected, setSelected] = useState(null)
  async function search() {
    setError('')
    if (!from || !to) return setError('Pick both places from the list')
    const { lat: pLat, lng: pLng } = from
    const { lat: dLat, lng: dLng } = to
    const q = new URLSearchParams({ pLat, pLng, dLat, dLng, weight })
    const res = await fetch(`/api/trips/search?${q}`, {
      headers: { Authorization: `Bearer ${localStorage.getItem('token')}` },
    })
    if (res.status === 401) {          // token expired
      localStorage.removeItem('token')
      return location.reload()
    }
    if (!res.ok) return setError('Search failed')
    setTrips(await res.json())
  }


  return (
    <div className="space-y-3">
            <Banner photo={photo} />
      <h2 className="text-2xl font-bold">Send a parcel</h2>
      <PlaceInput placeholder="Leaving from" onPick={setFrom} />
      <PlaceInput placeholder="Going to" onPick={setTo} />
      <input className={input} type="number" step="0.5" value={weight}
             onChange={e => setWeight(e.target.value)} />
      <button className="w-full rounded-xl bg-sky-600 p-3 font-semibold text-white" onClick={search}>
        Find travelers
      </button>
      <p className="text-red-600">{error}</p>
      {trips?.length === 0 && <p>No travelers found.</p>}
      {trips?.map(t => (
        <div key={t.id} className="rounded-2xl bg-white p-4 shadow">
          <p className="font-semibold">{t.fromCity} → {t.toCity}</p>
          <p className="text-sm text-slate-500">{new Date(t.departureTime).toLocaleString()}</p>
          <p>{t.availableWeightKg} kg free · ₹{t.pricePerKg}/kg</p>
          <button className="mt-2 font-semibold text-sky-600" onClick={() => setSelected(t.id)}>Book</button>
          {selected === t.id && <Book trip={t} weight={weight} />}
        </div>
      ))}
    </div>
  )
}