import { useEffect, useRef } from 'react'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { Client } from '@stomp/stompjs'

export default function LiveMap({ id, onStatus }) {
  const box = useRef(null)

  useEffect(() => {
    const map = L.map(box.current).setView([21, 79], 4)   // India
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',
      { attribution: '&copy; OpenStreetMap contributors' }).addTo(map)
    let dot

    const client = new Client({ brokerURL: `${location.protocol === "https:" ? "wss" : "ws"}://${location.host}/ws` })
    client.onConnect = () => client.subscribe(`/topic/parcel/${id}`, message => {
      const data = JSON.parse(message.body)
      if (data.status) return onStatus()
      const point = [data.lat, data.lng]
      if (dot) dot.setLatLng(point)
      else dot = L.circleMarker(point, { radius: 9 }).addTo(map)
      map.setView(point, 11)
    }, { token: localStorage.getItem('token') })
    client.activate()

    return () => { client.deactivate(); map.remove() }
  }, [id])

  return <div ref={box} className="relative z-0 h-64 rounded-xl" />
}