import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

const emptyAddress = {
  street: '',
  city: '',
  province: '',
  country: 'Canada',
  zip: '',
  phone: '',
}

export default function RegisterPage() {
  const { register } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const fromCheckout = location.state?.from === '/checkout'
  const [form, setForm] = useState({
    username: '',
    password: '',
    firstName: '',
    lastName: '',
    email: '',
    cardNumber: '',
    cardExpiry: '',
    cardCvv: '',
    shippingAddress: { ...emptyAddress },
    billingAddress: { ...emptyAddress },
  })
  const [error, setError] = useState('')

  function setField(key, value) {
    setForm((f) => ({ ...f, [key]: value }))
  }

  function setAddress(kind, key, value) {
    setForm((f) => ({ ...f, [kind]: { ...f[kind], [key]: value } }))
  }

  async function onSubmit(e) {
    e.preventDefault()
    setError('')
    try {
      await register(form)
      navigate(fromCheckout ? '/checkout' : '/', { replace: fromCheckout })
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <div className="page-wrap">
    <div className="form-card wide">
      <h1>Register</h1>
      <form onSubmit={onSubmit} className="stack">
        <div className="two-col">
          <label>Username<input value={form.username} onChange={(e) => setField('username', e.target.value)} required /></label>
          <label>Password<input type="password" value={form.password} onChange={(e) => setField('password', e.target.value)} required /></label>
          <label>First name<input value={form.firstName} onChange={(e) => setField('firstName', e.target.value)} required /></label>
          <label>Last name<input value={form.lastName} onChange={(e) => setField('lastName', e.target.value)} required /></label>
          <label>Email<input type="email" value={form.email} onChange={(e) => setField('email', e.target.value)} required /></label>
        </div>

        <h2>Shipping address</h2>
        <AddressFields value={form.shippingAddress} onChange={(k, v) => setAddress('shippingAddress', k, v)} />

        <h2>Billing address</h2>
        <AddressFields value={form.billingAddress} onChange={(k, v) => setAddress('billingAddress', k, v)} />

        <h2>Payment card</h2>
        <div className="two-col">
          <label>Card number<input value={form.cardNumber} onChange={(e) => setField('cardNumber', e.target.value)} required /></label>
          <label>Expiry<input value={form.cardExpiry} onChange={(e) => setField('cardExpiry', e.target.value)} placeholder="MM/YY" required /></label>
          <label>CVV<input value={form.cardCvv} onChange={(e) => setField('cardCvv', e.target.value)} required /></label>
        </div>

        {error && <p className="error">{error}</p>}
        <button type="submit">Create account</button>
      </form>
      <p>Already registered? <Link to="/login" state={location.state}>Sign in</Link></p>
    </div>
    </div>
  )
}

function AddressFields({ value, onChange }) {
  return (
    <div className="two-col">
      <label>Street<input value={value.street} onChange={(e) => onChange('street', e.target.value)} required /></label>
      <label>City<input value={value.city} onChange={(e) => onChange('city', e.target.value)} required /></label>
      <label>Province<input value={value.province} onChange={(e) => onChange('province', e.target.value)} required /></label>
      <label>Country<input value={value.country} onChange={(e) => onChange('country', e.target.value)} required /></label>
      <label>Zip<input value={value.zip} onChange={(e) => onChange('zip', e.target.value)} required /></label>
      <label>Phone<input value={value.phone} onChange={(e) => onChange('phone', e.target.value)} /></label>
    </div>
  )
}
