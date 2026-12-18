import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import AddressFields, { emptyAddress } from '../components/AddressFields'
import { useAuth } from '../context/AuthContext'

export default function ProfilePage() {
  const { user, refresh } = useAuth()
  const [form, setForm] = useState(null)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    if (!user) return undefined
    let cancelled = false
    refresh().catch((err) => {
      if (!cancelled) setError(err.message)
    })
    return () => {
      cancelled = true
    }
  }, [user?.id, refresh])

  useEffect(() => {
    if (user) {
      setForm({
        firstName: user.firstName || '',
        lastName: user.lastName || '',
        email: user.email || '',
        cardNumber: user.cardNumber || '',
        cardExpiry: user.cardExpiry || '',
        cardCvv: user.cardCvv || '',
        shippingAddress: { ...emptyAddress(), ...(user.shippingAddress || {}) },
        billingAddress: { ...emptyAddress(), ...(user.billingAddress || {}) },
      })
    }
  }, [user])

  if (!user) {
    return (
      <div className="page-wrap">
        <p>Please <Link to="/login">sign in</Link> to view your profile.</p>
      </div>
    )
  }
  if (!form) return <div className="page-wrap"><p>Loading…</p></div>

  function setAddress(kind, key, value) {
    setForm((f) => ({ ...f, [kind]: { ...f[kind], [key]: value } }))
  }

  async function save(e) {
    e.preventDefault()
    setMessage('')
    setError('')
    try {
      await api.put('/api/auth/me', form)
      await refresh()
      setMessage('Profile updated')
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <div className="page-wrap">
      <div className="page-header">
        <h1>Profile</h1>
        <p>Account info and purchase history for {user.username}</p>
      </div>

      <form onSubmit={save} className="form-card wide stack">
        <h2>Personal info</h2>
        <div className="two-col">
          <label>First name<input value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} /></label>
          <label>Last name<input value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} /></label>
          <label>Email<input value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></label>
          <label>Card number<input value={form.cardNumber} onChange={(e) => setForm({ ...form, cardNumber: e.target.value })} /></label>
          <label>Expiry<input value={form.cardExpiry} onChange={(e) => setForm({ ...form, cardExpiry: e.target.value })} /></label>
          <label>CVV<input value={form.cardCvv} onChange={(e) => setForm({ ...form, cardCvv: e.target.value })} /></label>
        </div>

        <h2>Shipping address</h2>
        <AddressFields
          value={form.shippingAddress}
          onChange={(key, value) => setAddress('shippingAddress', key, value)}
        />

        <h2>Billing address</h2>
        <AddressFields
          value={form.billingAddress}
          onChange={(key, value) => setAddress('billingAddress', key, value)}
        />

        {message && <p className="ok">{message}</p>}
        {error && <p className="error">{error}</p>}
        <button type="submit">Save changes</button>
      </form>

      <h2>Purchase history</h2>
      {(user.purchaseHistory || []).length === 0 ? (
        <p className="muted">No orders yet.</p>
      ) : (
        <div className="stack">
          {user.purchaseHistory.map((order) => (
            <article key={order.id} className="panel">
              <strong>Order #{order.id}</strong> — {new Date(order.orderDate).toLocaleString()} — ${Number(order.totalAmount).toFixed(2)}
              <ul>
                {order.items.map((i) => (
                  <li key={`${order.id}-${i.itemId}`}>{i.itemName} × {i.quantity}</li>
                ))}
              </ul>
            </article>
          ))}
        </div>
      )}
    </div>
  )
}
