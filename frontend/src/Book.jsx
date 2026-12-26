import { useState } from 'react'

const fields = { itemDescription: 'What are you sending?', receiverName: 'Receiver name',
  receiverPhone: 'Receiver phone', receiverEmail: 'Receiver email' }

export default function Book({ trip, weight }) {
  const [form, setForm] = useState({})
  const [booking, setBooking] = useState(null)
  const [paid, setPaid] = useState(false)
  const [message, setMessage] = useState('')
  const headers = { Authorization: `Bearer ${localStorage.getItem('token')}` }

  async function bookAndPay() {
    setMessage('')
    let b = booking
    if (!b) {
      const res = await fetch('/api/bookings', {
        method: 'POST',
        headers: { ...headers, 'Content-Type': 'application/json' },
        body: JSON.stringify({ ...form, tripId: trip.id, weightKg: weight, itemCategory: 'General' }),
      })
      if (!res.ok) return setMessage('Could not book. Check the fields, your Aadhaar, and that this is not your own trip.')
      b = await res.json()
      setBooking(b)
    }
    const res = await fetch(`/api/payments/order/${b.id}`, { method: 'POST', headers })
    if (!res.ok) return setMessage('Could not start payment')
    const order = await res.json()
    new window.Razorpay({
      key: order.key, order_id: order.orderId, name: 'DropMate',
      handler: async r => {
        const q = new URLSearchParams({ paymentId: r.razorpay_payment_id, signature: r.razorpay_signature })
        const v = await fetch(`/api/payments/verify/${b.id}?${q}`, { method: 'POST', headers })
        if (v.ok) setPaid(true)
        else setMessage('Payment verification failed')
      },
    }).open()
  }

  return (
    <div className="space-y-2 rounded-2xl bg-white p-4 shadow">
      {!booking && Object.entries(fields).map(([name, label]) => (
        <input key={name} placeholder={label}
               className="w-full rounded-xl border border-slate-300 p-3 text-base"
               onChange={e => setForm({ ...form, [name]: e.target.value })} />
      ))}
      {booking && <p>Booking #{booking.id} · Pickup OTP: <b>{booking.pickupOtp}</b></p>}
      {paid ? (
        <p className="font-semibold text-emerald-600">Payment held. The receiver got the delivery OTP by email.</p>
      ) : (
        <button className="w-full rounded-xl bg-sky-600 p-3 font-semibold text-white" onClick={bookAndPay}>
          Pay ₹{booking ? booking.amount : weight * trip.pricePerKg}
        </button>
      )}
      <p className="text-red-600">{message}</p>
    </div>
  )
}