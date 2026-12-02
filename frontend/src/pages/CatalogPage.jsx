import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import { useCart } from '../context/CartContext'

export default function CatalogPage() {
  const { syncCart } = useCart()
  const [items, setItems] = useState([])
  const [meta, setMeta] = useState({ categories: [], brands: [], genres: [] })
  const [category, setCategory] = useState('')
  const [brand, setBrand] = useState('')
  const [genre, setGenre] = useState('')
  const [players, setPlayers] = useState('')
  const [q, setQ] = useState('')
  const [sort, setSort] = useState('name_asc')
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [loading, setLoading] = useState(true)

  async function load() {
    setError('')
    setLoading(true)
    try {
      const params = new URLSearchParams()
      if (category) params.set('category', category)
      if (brand) params.set('brand', brand)
      if (genre) params.set('genre', genre)
      if (players) params.set('players', players)
      if (q) params.set('q', q)
      params.set('sort', sort)
      const data = await api.get(`/api/catalog/items?${params}`)
      setItems(data)
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    api.get('/api/catalog/meta').then(setMeta).catch(() => {})
  }, [])

  useEffect(() => {
    load()
  }, [category, brand, genre, players, sort])

  async function addToCart(itemId) {
    setMessage('')
    setError('')
    try {
      syncCart(await api.post('/api/cart/items', { itemId, quantity: 1 }))
      setMessage('Added to cart')
    } catch (err) {
      setError(err.message)
    }
  }

  function scrollToCatalog() {
    document.getElementById('catalog')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }

  return (
    <div>
      <section className="catalog-hero" aria-label="Welcome">
        <div className="catalog-hero-inner">
          <h1 className="hero-brand">Tabletop Vault</h1>
          <p className="hero-lead">
            Board games, card games, and party nights — filtered by genre, players, and publisher.
          </p>
          <div className="hero-actions">
            <button type="button" onClick={scrollToCatalog}>
              Browse games
            </button>
            <a className="button-ghost" href="#catalog">
              Jump to catalog
            </a>
          </div>
        </div>
      </section>

      <section id="catalog" className="catalog-section">
        <div className="catalog-toolbar">
          <p className="catalog-toolbar-title">Find a game</p>
          <div className="filters">
            <input
              placeholder="Search games…"
              value={q}
              onChange={(e) => setQ(e.target.value)}
              onKeyDown={(e) => e.key === 'Enter' && load()}
              aria-label="Search games"
            />
            <select value={genre} onChange={(e) => setGenre(e.target.value)} aria-label="Genre">
              <option value="">All genres</option>
              {(meta.genres || []).map((g) => (
                <option key={g} value={g}>{g}</option>
              ))}
            </select>
            <select value={players} onChange={(e) => setPlayers(e.target.value)} aria-label="Players">
              <option value="">Any player count</option>
              {[1, 2, 3, 4, 5, 6, 7, 8].map((n) => (
                <option key={n} value={n}>{n} players</option>
              ))}
            </select>
            <select value={category} onChange={(e) => setCategory(e.target.value)} aria-label="Type">
              <option value="">All types</option>
              {(meta.categories || []).map((c) => (
                <option key={c} value={c}>{c}</option>
              ))}
            </select>
            <select value={brand} onChange={(e) => setBrand(e.target.value)} aria-label="Publisher">
              <option value="">All publishers</option>
              {(meta.brands || []).map((b) => (
                <option key={b} value={b}>{b}</option>
              ))}
            </select>
            <select value={sort} onChange={(e) => setSort(e.target.value)} aria-label="Sort">
              <option value="name_asc">Name A–Z</option>
              <option value="name_desc">Name Z–A</option>
              <option value="price_asc">Price ↑</option>
              <option value="price_desc">Price ↓</option>
              <option value="players_asc">Players ↑</option>
            </select>
            <button type="button" onClick={load}>Search</button>
          </div>
        </div>

        {error && <p className="toast error">{error}</p>}
        {message && <p className="toast ok">{message}</p>}

        {loading ? (
          <div className="empty-state">Loading games…</div>
        ) : items.length === 0 ? (
          <div className="empty-state">No games match those filters.</div>
        ) : (
          <div className="grid">
            {items.map((item) => (
              <article key={item.itemId} className="product">
                <Link to={`/items/${item.itemId}`} className="product-media">
                  <img src={item.imageUrl} alt={item.name} />
                </Link>
                <div className="product-body">
                  <Link to={`/items/${item.itemId}`}>
                    <h2>{item.name}</h2>
                  </Link>
                  <p className="product-meta">{item.genre} · {item.brand}</p>
                  <p className="product-meta">
                    {item.minPlayers}–{item.maxPlayers} players
                    {item.playTimeMinutes ? ` · ~${item.playTimeMinutes} min` : ''}
                  </p>
                  {item.quantity <= 0 ? (
                    <p className="sold-out">Sold out</p>
                  ) : item.lowStock ? (
                    <p className="warn">Almost gone</p>
                  ) : null}
                  <div className="product-footer">
                    <p className="price">${Number(item.price).toFixed(2)}</p>
                    {item.quantity <= 0 ? (
                      <button type="button" disabled>Sold out</button>
                    ) : (
                      <button type="button" onClick={() => addToCart(item.itemId)}>
                        Add to cart
                      </button>
                    )}
                  </div>
                </div>
              </article>
            ))}
          </div>
        )}
      </section>
    </div>
  )
}
