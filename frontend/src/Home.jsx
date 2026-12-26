import { useState } from 'react'
import Search from './Search'
import PostTrip from './PostTrip'
import Activity from './Activity'
import Profile from './Profile'

const tabs = ['Search', 'Post Trip', 'Activity', 'Profile']

export default function Home() {
  const [tab, setTab] = useState('Search')

  return (
    <main className="min-h-dvh bg-slate-50">
      <div className="mx-auto max-w-md p-6 pb-24">
        <div hidden={tab !== 'Search'}><Search /></div>
        <div hidden={tab !== 'Post Trip'}><PostTrip /></div>
        {tab === 'Activity' && <Activity />}
        <div hidden={tab !== 'Profile'}><Profile /></div>
      </div>
      <nav className="fixed inset-x-0 bottom-0 mx-auto flex max-w-md border-t border-slate-200 bg-white">
        {tabs.map(t => (
          <button key={t} onClick={() => setTab(t)}
                  className={`flex-1 py-4 text-sm ${tab === t ? 'font-bold text-sky-600' : 'text-slate-500'}`}>
            {t}
          </button>
        ))}
      </nav>
    </main>
  )
}