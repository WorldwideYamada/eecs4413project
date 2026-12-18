import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api } from '../api/client'
import { useAuth } from '../context/AuthContext'
import { useCart } from '../context/CartContext'

const emptyAddress = {
  street: '',
  city: '',
  province: '',
  country: 'Canada',
  zip: '',
  phone: '',
}

export default function CheckoutPage() {
  const { user, refresh } = useAuth()
  const { refreshCart } = useCart()
  const navigate = useNavigate()
  const [cart, setCart] = useState(null)
  const [useSaved, setUseSaved] = useState(true)
  const [shipping, setShipping] = useState(emptyAddress)
  const [cardNumber, setCardNumber] = useState('')
  const [cardExpiry, setCardExpiry] = useState('')
  const [cardCvv, setCardCvv] = useState('')
  const [error, setError] = useState('')
  const [order, setOrder] = useState(null)

  useEffect(() => {
    api.get('/api/cart').then(setCart).catch((err) => setError(err.message))
  }, [])

  useEffect(() => {
    if (user?.shippingAddress) setShipping(user.shippingAddress)
    if (user?.cardNumber) {
      setCardNumber(user.cardNumber)
      setCardExpiry(user.cardExpiry || '')
      setCardCvv(user.cardCvv || '')
    }
  }, [user])

  if (!user) {
    return (
      <div className="page-wrap">
        <div className="form-card">
          <h1>Checkout</h1>
          <p>Please <Link to="/login" state={{ from: '/checkout' }}>sign in</Link> or <Link to="/register" state={{ from: '/checkout' }}>create an account</Link> to checkout. Your cart will be kept.</p>
        </div>
      </div>
    )
  }

  if (order) {
    return (
      <div className="page-wrap">
        <div className="form-card">
          <h1>Order summary</h1>
          <p className="ok">Payment approved. Order #{order.id}</p>
          <p>Total: <strong>${Number(order.totalAmount).toFixed(2)}</strong></p>
          <p>Payment ref: {order.paymentRef}</p>
          <ul>
            {order.items.map((i) => (
              <li key={i.itemId}>{i.itemName} × {i.quantity} — ${Number(i.unitPrice).toFixed(2)}</li>
            ))}
          </ul>
          <Link to="/profile" className="button">View purchase history</Link>
        </div>
      </div>
    )
  }

  async function confirm(e) {
    e.preventDefault()
    setError('')
    try {
      const result = await api.post('/api/orders/checkout', {
        useSavedInfo: useSaved,
        shippingAddress: useSaved ? null : shipping,
        cardNumber: useSaved ? null : cardNumber,
        cardExpiry: useSaved ? null : cardExpiry,
        cardCvv: useSaved ? null : cardCvv,
      })
      setOrder(result)
      refreshCart()
      try {
        await refresh()
      } catch {
        /* order succeeded; profile can reload history on visit */
      }
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <div className="page-wrap">
    <div className="form-card wide">
      <h1>Checkout</h1>
      {cart && (
        <p>Cart total: <strong>${Number(cart.total).toFixed(2)}</strong> ({cart.items.length} lines)</p>
      )}

      <label className="row">
        <input type="checkbox" checked={useSaved} onChange={(e) => setUseSaved(e.target.checked)} />
        Use saved shipping & card info
      </label>

      {!useSaved && (
        <form id="checkout-form" onSubmit={confirm} className="stack">
          <h2>Temporary shipping</h2>
          <div className="two-col">
            {Object.keys(emptyAddress).map((key) => (
              <label key={key}>
                {key}
                <input
                  value={shipping[key] || ''}
                  onChange={(e) => setShipping((s) => ({ ...s, [key]: e.target.value }))}
                  required
                />
              </label>
            ))}
          </div>
          <h2>Temporary card</h2>
          <div className="two-col">
            <label>Card number<input value={cardNumber} onChange={(e) => setCardNumber(e.target.value)} required /></label>
            <label>Expiry<input value={cardExpiry} onChange={(e) => setCardExpiry(e.target.value)} required /></label>
            <label>CVV<input value={cardCvv} onChange={(e) => setCardCvv(e.target.value)} required /></label>
          </div>
        </form>
      )}

      {error && <p className="error">{error}</p>}
      <div className="row">
        <button type="button" className="secondary" onClick={() => navigate('/cart')}>Back to cart</button>
        <button type="button" onClick={confirm}>Confirm order</button>
      </div>
      <p className="muted">Mock payment denies every 3rd attempt with “Credit Card Authorization Failed.”</p>
    </div>
    </div>
  )
}
