import { useState } from 'react'
import PlaceInput from './PlaceInput'
import Book from './Book'
import photo from './assets/travel2.jpg'
import Info from './Info'
export default function Search() {
  const [from, setFrom] = useState(null)
  const [to, setTo] = useState(null)
  const [weight, setWeight] = useState('0.5')
  const [trips, setTrips] = useState(null)
  const [selected, setSelected] = useState(null)
  const [error, setError] = useState('')

  async function search() {
    setError('')
    if (!from || !to) return setError('Pick both places from the list')
    const q = new URLSearchParams({ pLat: from.lat, pLng: from.lng, dLat: to.lat, dLng: to.lng, weight })
    const res = await fetch(`/api/trips/search?${q}`, {
      headers: { Authorization: `Bearer ${localStorage.getItem('token')}` },
    })
    if (res.status === 401) {
      localStorage.removeItem('token')
      return location.reload()
    }
    if (!res.ok) return setError('Search failed')
    setTrips(await res.json())
  }

  return (
    <div className="space-y-4">
            <h1 className="text-center text-3xl font-bold text-sky-700 md:text-4xl">
        Send parcels with people already going your way
      </h1>
      <img src={photo} alt="" className="h-44 w-full rounded-2xl object-cover md:h-72" />
      <div className="relative -mt-10 mx-2 grid items-start gap-2 rounded-2xl bg-white p-3 shadow-lg md:mx-6 md:grid-cols-[1fr_1fr_7rem_auto]">
        <PlaceInput placeholder="Leaving from" onPick={setFrom} />
        <PlaceInput placeholder="Going to" onPick={setTo} />
        <input type="number" step="0.5" value={weight} aria-label="Weight in kg"
               className="w-full rounded-xl border border-slate-300 p-3 text-base"
               onChange={e => setWeight(e.target.value)} />
        <button className="bg-sky-600 px-6 py-3 font-semibold text-white" onClick={search}>Search</button>
      </div>
      <p className="text-red-600">{error}</p>
      {trips?.length === 0 && <p>No travelers found.</p>}

      <div className="grid items-start gap-4 md:grid-cols-2">
        {trips?.map(t => (
          <div key={t.id} className="space-y-3 rounded-2xl bg-white p-5 shadow">
            <div className="flex justify-between gap-3">
              <p className="font-semibold">{t.fromCity} → {t.toCity}</p>
              <p className="text-xl font-bold">₹{t.pricePerKg}<span className="text-sm">/kg</span></p>
            </div>
            <p className="text-sm text-slate-500">
              {new Date(t.departureTime).toLocaleString()} · {t.availableWeightKg} kg free · {t.vehicle || 'Vehicle not given'}
            </p>
            <div className="flex items-center gap-3">
              <span className="flex h-11 w-11 items-center justify-center rounded-full bg-sky-100 font-bold">
                {(t.travelerName || 'T')[0]}
              </span>
              <div>
                <p className="font-semibold">{t.travelerName || 'Traveler'}
                  {t.verified && <span className="text-sm text-emerald-600"> · Aadhaar checked</span>}</p>
                <p className="text-sm text-slate-500">
                  {t.rating ? `★ ${t.rating.toFixed(1)}` : 'New'} · {t.delivered} delivered · {t.cancelled} cancelled
                </p>
              </div>
            </div>
            <button className="font-semibold text-sky-600" onClick={() => setSelected(t.id)}>Book</button>
            {selected === t.id && <Book trip={t} weight={weight} />}
          </div>
        ))}
      </div>
            <Info />
    </div>
  )
}