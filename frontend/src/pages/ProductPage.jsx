import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../api/client'
import { useCart } from '../context/CartContext'

export default function ProductPage() {
  const { syncCart } = useCart()
  const { itemId } = useParams()
  const [item, setItem] = useState(null)
  const [qty, setQty] = useState(1)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')

  useEffect(() => {
    api.get(`/api/catalog/items/${itemId}`)
      .then(setItem)
      .catch((err) => setError(err.message))
  }, [itemId])

  async function addToCart() {
    setError('')
    setMessage('')
    try {
      syncCart(await api.post('/api/cart/items', { itemId, quantity: Number(qty) }))
      setMessage('Added to cart')
    } catch (err) {
      setError(err.message)
    }
  }

  if (error && !item) return <p className="error">{error}</p>
  if (!item) return <p>Loading…</p>

  return (
    <div className="detail page-wrap">
      <Link to="/" className="muted">← Back to catalog</Link>
      <div className="detail-grid">
        <img src={item.imageUrl} alt={item.name} />
        <div>
          <h1>{item.name}</h1>
          <p className="muted">
            {item.brand}
            {item.model ? ` · ${item.model}` : ''} · {item.category} · {item.genre}
          </p>
          <p>{item.description}</p>
          <ul className="specs">
            <li><strong>Players:</strong> {item.minPlayers}–{item.maxPlayers}</li>
            {item.playTimeMinutes && (
              <li><strong>Play time:</strong> ~{item.playTimeMinutes} minutes</li>
            )}
            <li><strong>Publisher:</strong> {item.brand}</li>
            <li><strong>Genre:</strong> {item.genre}</li>
          </ul>
          <p className="price">${Number(item.price).toFixed(2)}</p>
          {item.quantity <= 0 ? (
            <p className="sold-out">Sold out</p>
          ) : (
            <>
              <p>In stock: <strong>{item.quantity}</strong></p>
              {item.lowStock && <p className="warn">Almost gone…</p>}
              <div className="row">
                <input
                  type="number"
                  min="1"
                  max={item.quantity}
                  value={qty}
                  onChange={(e) => setQty(e.target.value)}
                />
                <button type="button" onClick={addToCart}>Add to cart</button>
              </div>
            </>
          )}
          {error && <p className="error">{error}</p>}
          {message && <p className="ok">{message}</p>}
        </div>
      </div>
    </div>
  )
}
