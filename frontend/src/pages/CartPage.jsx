import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import { useCart } from '../context/CartContext'

export default function CartPage() {
  const { syncCart } = useCart()
  const [cart, setCartState] = useState({ items: [], total: 0 })

  function setCart(data) {
    setCartState(data)
    syncCart(data)
  }
  const [error, setError] = useState('')

  async function load() {
    try {
      const data = await api.get('/api/cart')
      setCart(data)
    } catch (err) {
      setError(err.message)
    }
  }

  useEffect(() => {
    load()
  }, [])

  async function updateQty(itemId, quantity) {
    setError('')
    try {
      const data = await api.put(`/api/cart/items/${itemId}`, { itemId, quantity: Number(quantity) })
      setCart(data)
    } catch (err) {
      setError(err.message)
      load()
    }
  }

  async function remove(itemId) {
    const data = await api.del(`/api/cart/items/${itemId}`)
    setCart(data)
  }

  return (
    <div className="page-wrap">
      <div className="page-header">
        <h1>Shopping cart</h1>
        <p>Edit quantities — total updates immediately.</p>
      </div>
      {error && <p className="error">{error}</p>}
      {cart.items.length === 0 ? (
        <p>Your cart is empty. <Link to="/">Continue shopping</Link></p>
      ) : (
        <>
          <table className="table">
            <thead>
              <tr>
                <th>Item</th>
                <th>Price</th>
                <th>Qty</th>
                <th>Line</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {cart.items.map((line) => (
                <tr key={line.itemId}>
                  <td>
                    <Link to={`/items/${line.itemId}`}>{line.name}</Link>
                    <div className="muted">Available: {line.available}</div>
                  </td>
                  <td>${Number(line.unitPrice).toFixed(2)}</td>
                  <td>
                    <input
                      type="number"
                      min="1"
                      max={line.available}
                      value={line.quantity}
                      onChange={(e) => updateQty(line.itemId, e.target.value)}
                    />
                  </td>
                  <td>${Number(line.lineTotal).toFixed(2)}</td>
                  <td>
                    <button type="button" className="danger" onClick={() => remove(line.itemId)}>
                      Remove
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <div className="cart-footer">
            <p className="price">Total: ${Number(cart.total).toFixed(2)}</p>
            <div className="row">
              <Link to="/" className="button secondary">Continue shopping</Link>
              <Link to="/checkout" className="button">Checkout</Link>
            </div>
          </div>
        </>
      )}
    </div>
  )
}
