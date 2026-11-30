import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import { api } from '../api/client'
import { useAuth } from './AuthContext'

const CartContext = createContext(null)

function countItems(cart) {
  return (cart?.items || []).reduce((sum, line) => sum + line.quantity, 0)
}

export function CartProvider({ children }) {
  const { user, loading } = useAuth()
  const [count, setCount] = useState(0)

  const syncCart = useCallback((cart) => setCount(countItems(cart)), [])

  const refreshCart = useCallback(async () => {
    try {
      syncCart(await api.get('/api/cart'))
    } catch {
      setCount(0)
    }
  }, [syncCart])

  // Login merges the guest cart and logout switches carts, so reload on user change.
  useEffect(() => {
    if (!loading) refreshCart()
  }, [user, loading, refreshCart])

  return (
    <CartContext.Provider value={{ count, syncCart, refreshCart }}>
      {children}
    </CartContext.Provider>
  )
}

export function useCart() {
  return useContext(CartContext)
}
