import { useEffect, useState } from 'react'

export default function PlaceInput({ placeholder, onPick }) {
  const [text, setText] = useState('')
  const [picked, setPicked] = useState(false)
  const [results, setResults] = useState([])

  useEffect(() => {
    setResults([])
    if (picked || text.length < 3) return
    const timer = setTimeout(async () => {   // wait till typing pauses
      const res = await fetch(`https://photon.komoot.io/api/?limit=5&q=${encodeURIComponent(text)}`)
      if (res.ok) setResults((await res.json()).features)
    }, 500)
    return () => clearTimeout(timer)
  }, [text, picked])

  function choose(name, [lng, lat]) {
    setText(name)
    setPicked(true)
    onPick({ name, lat, lng })
  }

  return (
    <div>
      <input className="w-full rounded-xl border border-slate-300 bg-white p-3 text-base"
             placeholder={placeholder} value={text}
             onChange={e => { setText(e.target.value); setPicked(false); onPick(null) }} />
      {results.map((r, i) => {
        const p = r.properties
        const name = [p.name, p.state, p.country].filter(Boolean).join(', ')
        return (
          <button key={i} className="block w-full border-b border-slate-200 bg-white p-3 text-left text-sm"
                  onClick={() => choose(name, r.geometry.coordinates)}>
            {name}
          </button>
        )
      })}
    </div>
  )
}