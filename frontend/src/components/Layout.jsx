import { useEffect, useState } from 'react'
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { useCart } from '../context/CartContext'
import ChatWidget from './ChatWidget'

const THEME_KEY = 'estore_theme'

function SunIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="12" cy="12" r="4" fill="none" stroke="currentColor" strokeWidth="2" />
      <path
        fill="none"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        d="M12 2.5v2.2M12 19.3v2.2M4.8 4.8l1.6 1.6M17.6 17.6l1.6 1.6M2.5 12h2.2M19.3 12h2.2M4.8 19.2l1.6-1.6M17.6 6.4l1.6-1.6"
      />
    </svg>
  )
}

function MoonIcon() {
  return (
    <svg viewBox="0 0 24 24" aria-hidden="true">
      <path
        fill="currentColor"
        d="M15.5 2.7a8.8 8.8 0 1 0 5.8 14.6A8.2 8.2 0 0 1 15.5 2.7z"
      />
    </svg>
  )
}

export default function Layout() {
  const { user, logout } = useAuth()
  const { count } = useCart()
  const { pathname } = useLocation()
  const [theme, setTheme] = useState(() => (localStorage.getItem(THEME_KEY) === 'dark' ? 'dark' : 'light'))
  const dark = theme === 'dark'

  useEffect(() => {
    document.documentElement.dataset.theme = theme
    localStorage.setItem(THEME_KEY, theme)
  }, [theme])

  return (
    <div className="app-shell">
      <header className="topbar">
        <Link to="/" className="brand">
          <span className="brand-mark" aria-hidden="true" />
          Tabletop Vault
        </Link>
        <nav className="nav">
          <NavLink to="/" end>
            Games
          </NavLink>
          <NavLink to="/cart" className="cart-link">
            Cart
            {count > 0 && (
              <span key={count} className="cart-badge" aria-label={`${count} items in cart`}>
                {count > 99 ? '99+' : count}
              </span>
            )}
          </NavLink>
          {user ? (
            <>
              <NavLink to="/profile">Profile</NavLink>
              {user.role === 'ADMIN' && <NavLink to="/admin">Admin</NavLink>}
              <button type="button" className="linkish" onClick={logout}>
                Sign out
              </button>
            </>
          ) : (
            <>
              <NavLink to="/login">Sign in</NavLink>
              <NavLink to="/register">Register</NavLink>
            </>
          )}
          <button
            type="button"
            className="theme-toggle"
            aria-pressed={dark}
            aria-label={dark ? 'Switch to light mode' : 'Switch to dark mode'}
            onClick={() => setTheme(dark ? 'light' : 'dark')}
          >
            {dark ? <MoonIcon /> : <SunIcon />}
          </button>
        </nav>
      </header>
      <main className="main">
        <Outlet />
      </main>
      {pathname === '/' && <ChatWidget />}
    </div>
  )
}
