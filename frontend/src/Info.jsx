const steps = [
  ['1. Find a traveler', 'Search your route and see who is going that way.'],
  ['2. Pay and hand over', 'Pay online, then give your pickup OTP at handover.'],
  ['3. Track and receive', 'Watch the location and share the delivery OTP on arrival.'],
]

const roles = [
  ['Senders', ['Pack items so the traveler can check them.', 'Share the pickup OTP only at handover.', 'Never send cash, liquids or illegal items.']],
  ['Travelers', ['Check the item before accepting it.', 'Enter OTPs only when the parcel changes hands.', 'Cancel early if your plans change.']],
  ['Receivers', ['Log in with the email the sender used.', 'Meet in a safe, public place.', 'Give the delivery OTP only after you get the parcel.']],
]

const faqs = [
  ['Can I cancel?', 'Yes, the sender or traveler can cancel before pickup. A paid booking is refunded.'],
  ['When is the traveler paid?', 'After the delivery OTP is confirmed. Payouts are simulated in this project.'],
  ['Does the receiver need Aadhaar?', 'No. Only senders and travelers need the Aadhaar format check.'],
  ['When can I see the location?', 'After pickup, while the traveler is sharing it.'],
]

const card = 'rounded-2xl bg-white p-5 shadow'
const title = 'text-center text-2xl font-bold text-sky-700'
const colors = ['bg-sky-100', 'bg-amber-100', 'bg-emerald-100']
export default function Info() {
  return (
    <div className="mt-12 space-y-10">
      <section className="space-y-4">
        <h2 className={title}>How DropMate works</h2>
        <div className="grid gap-4 md:grid-cols-3">
          {steps.map(([head, text],i) => (
            <div key={head} className={`rounded-2xl p-5 shadow ${colors[i]}`}><b>{head}</b><p className="text-slate-600">{text}</p></div>          ))}
        </div>
      </section>

      <section className="space-y-4">
        <h2 className={title}>Safety rules for everyone</h2>
        <div className="grid gap-4 md:grid-cols-3">
          {roles.map(([role, rules],i) => (
            <div key={role} className={`rounded-2xl p-5 shadow ${colors[i]}`}>              <b>{role}</b>
              <ul className="list-disc pl-5 text-slate-600">{rules.map(r => <li key={r}>{r}</li>)}</ul>
            </div>
          ))}
        </div>
      </section>

      <section className="space-y-3">
        <h2 className={title}>Questions</h2>
        {faqs.map(([q, a]) => (
          <details key={q} className={card}>
            <summary className="cursor-pointer font-semibold">{q}</summary>
            <p className="mt-2 text-slate-600">{a}</p>
          </details>
        ))}
      </section>

      <footer className="border-t border-slate-200 py-6 text-center text-sm text-slate-500">
        <b className="text-sky-700">DropMate</b> · A student project. Payments run in test mode.
      </footer>
    </div>
  )
}