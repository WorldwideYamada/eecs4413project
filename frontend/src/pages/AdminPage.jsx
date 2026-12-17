import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import AddressFields, { emptyAddress } from '../components/AddressFields'
import { useAuth } from '../context/AuthContext'

const emptyItem = {
  itemId: '',
  name: '',
  description: '',
  category: 'Board Game',
  brand: '',
  genre: 'Strategy',
  model: '',
  minPlayers: '2',
  maxPlayers: '4',
  playTimeMinutes: '60',
  price: '',
  quantity: '',
  imageUrl: '/images/catan.jpg',
}

function toInstantStart(dateStr) {
  return dateStr ? `${dateStr}T00:00:00Z` : ''
}

function toInstantEnd(dateStr) {
  return dateStr ? `${dateStr}T23:59:59Z` : ''
}

export default function AdminPage() {
  const { user } = useAuth()
  const [tab, setTab] = useState('sales')
  const [sales, setSales] = useState([])
  const [inventory, setInventory] = useState([])
  const [users, setUsers] = useState([])
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [newItem, setNewItem] = useState(emptyItem)
  const [salesFilter, setSalesFilter] = useState({
    customerId: '',
    itemId: '',
    from: '',
    to: '',
  })
  const [editingUser, setEditingUser] = useState(null)

  async function loadBase() {
    setError('')
    try {
      const [inv, u] = await Promise.all([
        api.get('/api/admin/inventory'),
        api.get('/api/admin/users'),
      ])
      setInventory(inv)
      setUsers(u)
    } catch (err) {
      setError(err.message)
    }
  }

  async function loadSales(filters = salesFilter) {
    setError('')
    try {
      const params = new URLSearchParams()
      if (filters.customerId) params.set('customerId', filters.customerId)
      if (filters.itemId) params.set('itemId', filters.itemId)
      if (filters.from) params.set('from', toInstantStart(filters.from))
      if (filters.to) params.set('to', toInstantEnd(filters.to))
      const query = params.toString()
      const s = await api.get(`/api/admin/sales${query ? `?${query}` : ''}`)
      setSales(s)
    } catch (err) {
      setError(err.message)
    }
  }

  useEffect(() => {
    if (user?.role === 'ADMIN') {
      loadBase()
      loadSales()
    }
  }, [user])

  if (!user) return <p>Please <Link to="/login">sign in</Link>.</p>
  if (user.role !== 'ADMIN') return <p className="error">Admin access required.</p>

  async function saveQty(itemId, quantity) {
    await api.put(`/api/admin/inventory/${itemId}`, { quantity: Number(quantity) })
    loadBase()
  }

  async function createItem(e) {
    e.preventDefault()
    setError('')
    setMessage('')
    try {
      await api.post('/api/admin/inventory', {
        ...newItem,
        minPlayers: Number(newItem.minPlayers),
        maxPlayers: Number(newItem.maxPlayers),
        playTimeMinutes: Number(newItem.playTimeMinutes),
        price: Number(newItem.price),
        quantity: Number(newItem.quantity),
      })
      setNewItem({ ...emptyItem, imageUrl: newItem.imageUrl })
      setMessage('Game added')
      loadBase()
    } catch (err) {
      setError(err.message)
    }
  }

  function startEditUser(u) {
    setEditingUser({
      id: u.id,
      username: u.username,
      firstName: u.firstName || '',
      lastName: u.lastName || '',
      email: u.email || '',
      cardNumber: u.cardNumber || '',
      cardExpiry: u.cardExpiry || '',
      cardCvv: u.cardCvv || '',
      shippingAddress: { ...emptyAddress(), ...(u.shippingAddress || {}) },
      billingAddress: { ...emptyAddress(), ...(u.billingAddress || {}) },
      purchaseHistory: u.purchaseHistory || [],
    })
    setMessage('')
    setError('')
  }

  function setEditAddress(kind, key, value) {
    setEditingUser((u) => ({ ...u, [kind]: { ...u[kind], [key]: value } }))
  }

  async function saveUser(e) {
    e.preventDefault()
    setError('')
    setMessage('')
    try {
      await api.put(`/api/admin/users/${editingUser.id}`, {
        firstName: editingUser.firstName,
        lastName: editingUser.lastName,
        email: editingUser.email,
        cardNumber: editingUser.cardNumber,
        cardExpiry: editingUser.cardExpiry,
        cardCvv: editingUser.cardCvv,
        shippingAddress: editingUser.shippingAddress,
        billingAddress: editingUser.billingAddress,
      })
      setMessage(`Updated ${editingUser.username}`)
      setEditingUser(null)
      loadBase()
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <div className="page-wrap">
      <div className="page-header">
        <h1>Admin</h1>
        <p>Sales history, game inventory, and customer accounts.</p>
      </div>
      {error && <p className="error">{error}</p>}
      {message && <p className="ok">{message}</p>}

      <div className="tabs">
        <button type="button" className={tab === 'sales' ? 'active' : ''} onClick={() => setTab('sales')}>Sales</button>
        <button type="button" className={tab === 'inventory' ? 'active' : ''} onClick={() => setTab('inventory')}>Inventory</button>
        <button type="button" className={tab === 'users' ? 'active' : ''} onClick={() => setTab('users')}>Users</button>
      </div>

      {tab === 'sales' && (
        <div className="stack">
          <form
            className="filters"
            onSubmit={(e) => {
              e.preventDefault()
              loadSales(salesFilter)
            }}
          >
            <select
              value={salesFilter.customerId}
              onChange={(e) => setSalesFilter({ ...salesFilter, customerId: e.target.value })}
            >
              <option value="">All customers</option>
              {users.filter((u) => u.role === 'CUSTOMER').map((u) => (
                <option key={u.id} value={u.id}>{u.username}</option>
              ))}
            </select>
            <select
              value={salesFilter.itemId}
              onChange={(e) => setSalesFilter({ ...salesFilter, itemId: e.target.value })}
            >
              <option value="">All products</option>
              {inventory.map((item) => (
                <option key={item.itemId} value={item.itemId}>{item.name}</option>
              ))}
            </select>
            <label className="inline-label">
              From
              <input
                type="date"
                value={salesFilter.from}
                onChange={(e) => setSalesFilter({ ...salesFilter, from: e.target.value })}
              />
            </label>
            <label className="inline-label">
              To
              <input
                type="date"
                value={salesFilter.to}
                onChange={(e) => setSalesFilter({ ...salesFilter, to: e.target.value })}
              />
            </label>
            <button type="submit">Filter</button>
            <button
              type="button"
              className="secondary"
              onClick={() => {
                const cleared = { customerId: '', itemId: '', from: '', to: '' }
                setSalesFilter(cleared)
                loadSales(cleared)
              }}
            >
              Clear
            </button>
          </form>

          <table className="table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Customer</th>
                <th>Date</th>
                <th>Total</th>
                <th>Items</th>
              </tr>
            </thead>
            <tbody>
              {sales.length === 0 ? (
                <tr><td colSpan="5">No matching sales.</td></tr>
              ) : (
                sales.map((o) => (
                  <tr key={o.id}>
                    <td>{o.id}</td>
                    <td>{o.customerUsername}</td>
                    <td>{new Date(o.orderDate).toLocaleString()}</td>
                    <td>${Number(o.totalAmount).toFixed(2)}</td>
                    <td>
                      {o.items.map((i) => (
                        <div key={i.itemId}>
                          {i.itemName} × {i.quantity} — ${Number(i.unitPrice).toFixed(2)} each
                        </div>
                      ))}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      )}

      {tab === 'inventory' && (
        <div className="stack">
          <table className="table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Name</th>
                <th>Genre</th>
                <th>Players</th>
                <th>Qty</th>
                <th>Price</th>
                <th>Update qty</th>
              </tr>
            </thead>
            <tbody>
              {inventory.map((item) => (
                <tr key={item.itemId}>
                  <td>{item.itemId}</td>
                  <td>{item.name}</td>
                  <td>{item.genre}</td>
                  <td>{item.minPlayers}–{item.maxPlayers}</td>
                  <td>{item.quantity}</td>
                  <td>${Number(item.price).toFixed(2)}</td>
                  <td>
                    <form
                      className="row"
                      onSubmit={(e) => {
                        e.preventDefault()
                        const qty = new FormData(e.target).get('qty')
                        saveQty(item.itemId, qty)
                      }}
                    >
                      <input name="qty" type="number" min="0" defaultValue={item.quantity} />
                      <button type="submit">Save</button>
                    </form>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>

          <form className="form-card stack" onSubmit={createItem}>
            <h2>Add game</h2>
            <div className="two-col">
              {Object.keys(emptyItem).map((key) => (
                <label key={key}>
                  {key}
                  <input
                    value={newItem[key]}
                    onChange={(e) => setNewItem({ ...newItem, [key]: e.target.value })}
                    required={key !== 'model'}
                  />
                </label>
              ))}
            </div>
            <button type="submit">Add game</button>
          </form>
        </div>
      )}

      {tab === 'users' && (
        <div className="stack">
          <table className="table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Username</th>
                <th>Name</th>
                <th>Email</th>
                <th>Role</th>
                <th>Orders</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.id}>
                  <td>{u.id}</td>
                  <td>{u.username}</td>
                  <td>{u.firstName} {u.lastName}</td>
                  <td>{u.email}</td>
                  <td>{u.role}</td>
                  <td>{(u.purchaseHistory || []).length}</td>
                  <td>
                    <button type="button" onClick={() => startEditUser(u)}>Edit</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>

          {editingUser && (
            <form className="form-card wide stack" onSubmit={saveUser}>
              <h2>Edit account: {editingUser.username}</h2>
              <div className="two-col">
                <label>First name<input value={editingUser.firstName} onChange={(e) => setEditingUser({ ...editingUser, firstName: e.target.value })} /></label>
                <label>Last name<input value={editingUser.lastName} onChange={(e) => setEditingUser({ ...editingUser, lastName: e.target.value })} /></label>
                <label>Email<input value={editingUser.email} onChange={(e) => setEditingUser({ ...editingUser, email: e.target.value })} /></label>
                <label>Card number<input value={editingUser.cardNumber} onChange={(e) => setEditingUser({ ...editingUser, cardNumber: e.target.value })} /></label>
                <label>Expiry<input value={editingUser.cardExpiry} onChange={(e) => setEditingUser({ ...editingUser, cardExpiry: e.target.value })} /></label>
                <label>CVV<input value={editingUser.cardCvv} onChange={(e) => setEditingUser({ ...editingUser, cardCvv: e.target.value })} /></label>
              </div>

              <h3>Shipping address</h3>
              <AddressFields
                value={editingUser.shippingAddress}
                onChange={(key, value) => setEditAddress('shippingAddress', key, value)}
              />

              <h3>Billing address</h3>
              <AddressFields
                value={editingUser.billingAddress}
                onChange={(key, value) => setEditAddress('billingAddress', key, value)}
              />

              <h3>Purchase history</h3>
              {(editingUser.purchaseHistory || []).length === 0 ? (
                <p className="muted">No orders.</p>
              ) : (
                <ul>
                  {editingUser.purchaseHistory.map((o) => (
                    <li key={o.id}>
                      Order #{o.id} — {new Date(o.orderDate).toLocaleString()} — ${Number(o.totalAmount).toFixed(2)}
                    </li>
                  ))}
                </ul>
              )}

              <div className="row">
                <button type="submit">Save user</button>
                <button type="button" className="secondary" onClick={() => setEditingUser(null)}>Cancel</button>
              </div>
            </form>
          )}
        </div>
      )}
    </div>
  )
}
