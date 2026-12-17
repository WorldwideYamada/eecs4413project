import { Link, NavLink, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { useCart } from '../context/CartContext'
import ChatWidget from './ChatWidget'

export default function Layout() {
  const { user, logout } = useAuth()
  const { count } = useCart()
  const { pathname } = useLocation()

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
        </nav>
      </header>
      <main className="main">
        <Outlet />
      </main>
      {pathname === '/' && <ChatWidget />}
    </div>
  )
}
