import { useState } from 'react'
import { toast } from 'react-toastify'
import { parseError } from './api'
import Customers from './pages/Customers'
import Dashboard from './pages/Dashboard'
import Menu from './pages/Menu'
import Orders from './pages/Orders'
import Receipts from './pages/Receipts'
import Locations from './pages/Locations'
import Users from './pages/Users'
import { FaBars, FaTimes } from 'react-icons/fa'

const MANAGER_ONLY = ['Users', 'Locations']
const CASHIER_AND_MANAGER = ['Receipts']

const NAV = ['Dashboard', 'Orders', 'Menu', 'Customers', 'Receipts', 'Locations', 'Users']

function App() {
  const [isAuthLoading, setIsAuthLoading] = useState(false)
  const [currentUser, setCurrentUser] = useState(() => {
    const s = sessionStorage.getItem('authenticatedUser')
    if (!s) return null
    try { return JSON.parse(s) } catch { return null }
  })
  const [loginForm, setLoginForm] = useState({ username: '', password: '' })
  const [activePage, setActivePage] = useState('Dashboard')
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)

  const isManager = currentUser?.role === 'MANAGER'
  const isCashier = currentUser?.role === 'CASHIER'
  const visibleNav = NAV.filter(n => {
    if (MANAGER_ONLY.includes(n)) return isManager
    if (CASHIER_AND_MANAGER.includes(n)) return isManager || isCashier
    return true
  })

  const unwrap = (payload) => (payload && 'data' in payload ? payload.data : payload)

  const handleLogin = async (e) => {
    e.preventDefault()
    setIsAuthLoading(true)
    try {
      const res = await fetch('/api/users/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username: loginForm.username.trim(), password: loginForm.password }),
      })
      const contentType = res.headers.get('content-type') || ''
      let payload
      if (contentType.includes('application/json')) {
        try { payload = await res.json() } catch { payload = {} }
      } else {
        payload = await res.text()
      }
      if (!res.ok) throw new Error(parseError(payload))
      const user = unwrap(payload)
      setCurrentUser(user)
      sessionStorage.setItem('authenticatedUser', JSON.stringify(user))
      if (user.token) sessionStorage.setItem('token', user.token)
      setActivePage('Dashboard')
      setMobileMenuOpen(false)
      toast.success(`Welcome back, ${user.fullName}!`)
    } catch (e) { toast.error(e.message) } finally { setIsAuthLoading(false) }
  }

  const logout = () => {
    setCurrentUser(null)
    sessionStorage.clear()
    setMobileMenuOpen(false)
    toast.info('Signed out.')
  }

  if (!currentUser) {
    return (
      <main className="flex min-h-screen items-center justify-center px-4 py-10">
        <section className="w-full max-w-md rounded-3xl border border-emerald-200/80 bg-emerald-50 p-7 shadow-xl sm:p-9">
          <header className="mb-6 flex items-center gap-2">
            <img src="/logo.svg" alt="Yummy Kitchen Logo" className="w-10 h-10" />
            <div>
              <p className="mb-1 inline-block rounded-full bg-emerald-950 px-3 py-1 text-[10px] font-semibold tracking-[0.2em] text-emerald-50 uppercase">Yummy Kitchen</p>
              <h1 className="text-3xl font-bold tracking-tight text-emerald-950">User Authentication</h1>
            </div>
          </header>

          <form className="grid gap-3" onSubmit={handleLogin}>
            <input type="text" placeholder="Username" value={loginForm.username} onChange={e => setLoginForm(p => ({ ...p, username: e.target.value }))} className="input" required />
            <input type="password" placeholder="Password" value={loginForm.password} onChange={e => setLoginForm(p => ({ ...p, password: e.target.value }))} className="input" required />
            <button type="submit" disabled={isAuthLoading} className="btn-primary">{isAuthLoading ? 'Signing in...' : 'Sign In'}</button>
          </form>
          <p className="text-[11px] text-emerald-700 text-center mt-2">Users can only be created from the admin dashboard.</p>
        </section>
      </main>
    )
  }

  const pages = {
    Orders: <Orders currentUser={currentUser} />,
    Menu: <Menu currentUser={currentUser} />,
    Customers: <Customers currentUser={currentUser} />,
    Receipts: <Receipts currentUser={currentUser} />,
    Locations: <Locations currentUser={currentUser} />,
    Dashboard: <Dashboard onNavigate={setActivePage} currentUser={currentUser} />,
    Users: <Users currentUser={currentUser} />
  }

  return (
    <div className="min-h-screen bg-emerald-50">
      <nav className="sticky top-0 z-20 border-b border-emerald-200 bg-white/90 backdrop-blur">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-3">
          <div className="flex items-center gap-2">
            <img src="/logo.svg" alt="Yummy Kitchen Logo" className="w-8 h-8" />
            <span className="mr-4 rounded-full bg-emerald-950 px-3 py-1 text-[10px] font-semibold tracking-widest text-emerald-50 uppercase">Yummy Kitchen</span>
          </div>

          {/* Desktop nav */}
          <div className="hidden md:flex items-center gap-3">
            {visibleNav.map(n => (
              <button key={n} onClick={() => { setActivePage(n); setMobileMenuOpen(false) }}
                className={`rounded-lg px-3 py-1.5 text-sm font-semibold transition ${activePage === n ? 'bg-emerald-800 text-emerald-50' : 'text-emerald-900 hover:bg-emerald-100'}`}>
                {n}
              </button>
            ))}
            <button onClick={logout} className="btn-secondary text-sm">Logout</button>
          </div>

          {/* Mobile hamburger */}
          <button onClick={() => setMobileMenuOpen(!mobileMenuOpen)} className="md:hidden text-emerald-900 focus:outline-none">
            {mobileMenuOpen ? <FaTimes size={20} /> : <FaBars size={20} />}
          </button>
        </div>

        {/* Mobile dropdown */}
        {mobileMenuOpen && (
          <div className="md:hidden px-6 py-4 border-t border-emerald-100 bg-white/90">
            <div className="space-y-2">
              {visibleNav.map(n => (
                <button key={n} onClick={() => { setActivePage(n); setMobileMenuOpen(false) }}
                  className="block w-full rounded-lg px-4 py-2 text-left text-sm font-semibold transition hover:bg-emerald-100 text-emerald-900">
                  {n}
                </button>
              ))}
              <button onClick={logout} className="block w-full rounded-lg px-4 py-2 text-left text-sm font-semibold transition hover:bg-emerald-100 text-emerald-900">Logout</button>
            </div>
          </div>
        )}
      </nav>

      <main className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:px-8">
        {pages[activePage]}
      </main>
    </div>
  )
}

export default App
