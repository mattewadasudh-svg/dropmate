import { useState } from 'react'
import Search from './Search'
import PostTrip from './PostTrip'
import Activity from './Activity'
import Profile from './Profile'

const tabs = ['Search', 'Post Trip', 'Activity', 'Profile']

export default function Home() {
  const [tab, setTab] = useState('Search')

  const buttons = style => tabs.map(t => (
    <button key={t} onClick={() => setTab(t)}
            className={`${style} ${tab === t ? 'font-bold text-sky-600' : 'text-slate-500'}`}>{t}</button>
  ))

  return (
    <main className="min-h-dvh">
      <header className="sticky top-0 z-10 border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-5xl items-center justify-between px-5 py-4">
          <b className="text-2xl text-sky-700">DropMate</b>
          <nav className="hidden gap-8 md:flex">{buttons('')}</nav>
        </div>
      </header>

      <div className={`mx-auto p-5 pb-24 md:pb-10 ${tab === 'Search' ? 'max-w-5xl' : 'max-w-xl'}`}>
        <div hidden={tab !== 'Search'}><Search /></div>
        <div hidden={tab !== 'Post Trip'}><PostTrip /></div>
        {tab === 'Activity' && <Activity />}
        <div hidden={tab !== 'Profile'}><Profile /></div>
      </div>

      <nav className="fixed inset-x-0 bottom-0 flex border-t border-slate-200 bg-white md:hidden">
        {buttons('flex-1 py-4 text-sm')}
      </nav>
    </main>
  )
}