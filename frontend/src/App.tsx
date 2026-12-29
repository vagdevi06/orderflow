import { useEffect, useState } from 'react'
import { createOrder, getOrders, getProducts } from './api'
import type { Order, OrderStatus, Product } from './api'

const money = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' })

const STATUS_LABEL: Record<OrderStatus, string> = {
  PENDING: 'Pending',
  STOCK_RESERVED: 'Stock reserved',
  CONFIRMED: 'Confirmed',
  CANCELLED: 'Cancelled',
}

const STEPS: { status: OrderStatus; label: string }[] = [
  { status: 'PENDING', label: 'Placed' },
  { status: 'STOCK_RESERVED', label: 'Stock reserved' },
  { status: 'CONFIRMED', label: 'Paid' },
]

export default function App() {
  const [products, setProducts] = useState<Product[]>([])
  const [orders, setOrders] = useState<Order[]>([])
  const [cart, setCart] = useState<Record<number, number>>({})
  const [email, setEmail] = useState('demo@example.com')
  const [error, setError] = useState('')
  const [placing, setPlacing] = useState(false)
  const [offline, setOffline] = useState(false)

  useEffect(() => {
    let active = true
    let timer = 0

    async function load() {
      try {
        const [latestProducts, latestOrders] = await Promise.all([getProducts(), getOrders()])
        if (!active) return
        setProducts(latestProducts)
        setOrders(latestOrders)
        setOffline(false)
      } catch {
        if (active) setOffline(true)
      }
      if (active) timer = window.setTimeout(load, 1500)
    }

    void load()
    return () => {
      active = false
      window.clearTimeout(timer)
    }
  }, [])

  const cartLines = products
    .filter((product) => (cart[product.id] ?? 0) > 0)
    .map((product) => ({ product, quantity: cart[product.id] }))
  const total = cartLines.reduce((sum, line) => sum + line.product.price * line.quantity, 0)

  function changeQuantity(productId: number, change: number) {
    setCart((current) => ({
      ...current,
      [productId]: Math.min(100, Math.max(0, (current[productId] ?? 0) + change)),
    }))
  }

  async function placeOrder() {
    setPlacing(true)
    setError('')
    try {
      const order = await createOrder(
        email,
        cartLines.map((line) => ({ productId: line.product.id, quantity: line.quantity })),
      )
      setOrders((current) => [order, ...current.filter((o) => o.id !== order.id)])
      setCart({})
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Could not place the order')
    } finally {
      setPlacing(false)
    }
  }

  return (
    <div className="page">
      <header>
        <h1>OrderFlow</h1>
        <p>Three services, one order, connected by Kafka events</p>
      </header>

      {offline && (
        <p className="banner" role="alert">
          Can't reach the backend services. Retrying…
        </p>
      )}

      <main>
        <section>
          <h2>Products</h2>
          <ul className="products">
            {products.map((product) => {
              const quantity = cart[product.id] ?? 0
              return (
                <li key={product.id}>
                  <div>
                    <strong>{product.name}</strong>
                    <span className="muted">
                      {money.format(product.price)} · {product.available} in stock
                    </span>
                    {quantity > product.available && (
                      <span className="warning">More than we have: this order will be cancelled</span>
                    )}
                  </div>
                  <div className="stepper">
                    <button
                      onClick={() => changeQuantity(product.id, -1)}
                      disabled={quantity === 0}
                      aria-label={`Remove one ${product.name}`}
                    >
                      −
                    </button>
                    <span>{quantity}</span>
                    <button
                      onClick={() => changeQuantity(product.id, 1)}
                      aria-label={`Add one ${product.name}`}
                    >
                      +
                    </button>
                  </div>
                </li>
              )
            })}
          </ul>

          <form
            className="checkout"
            onSubmit={(event) => {
              event.preventDefault()
              void placeOrder()
            }}
          >
            <label>
              Email
              <input
                type="email"
                required
                value={email}
                onChange={(event) => setEmail(event.target.value)}
              />
            </label>
            <div className="total">
              <span>Total</span>
              <strong>{money.format(total)}</strong>
            </div>
            <button className="primary" disabled={cartLines.length === 0 || placing}>
              {placing ? 'Placing order…' : 'Place order'}
            </button>
            <p className="muted">Simulated payments: orders over $1,000 are declined.</p>
            {error && (
              <p className="warning" role="alert">
                {error}
              </p>
            )}
          </form>
        </section>

        <section>
          <h2>Orders</h2>
          {orders.length === 0 && <p className="muted">No orders yet. Place one to see it here.</p>}
          <ul className="orders">
            {orders.map((order) => (
              <OrderCard key={order.id} order={order} />
            ))}
          </ul>
        </section>
      </main>
    </div>
  )
}

function OrderCard({ order }: { order: Order }) {
  const currentStep = STEPS.findIndex((step) => step.status === order.status)

  return (
    <li>
      <div className="order-top">
        <code>{order.id.slice(0, 8)}</code>
        <span className="muted">{new Date(order.createdAt).toLocaleTimeString()}</span>
        <span className={`badge ${order.status.toLowerCase()}`}>{STATUS_LABEL[order.status]}</span>
      </div>
      <p>
        {order.items.map((item) => `${item.quantity} × ${item.productName}`).join(', ')}
        <strong> {money.format(order.totalAmount)}</strong>
      </p>
      {order.status === 'CANCELLED' ? (
        <p className="warning">{order.failureReason}</p>
      ) : (
        <ol className="steps">
          {STEPS.map((step, index) => (
            <li key={step.status} className={index <= currentStep ? 'reached' : ''}>
              {step.label}
            </li>
          ))}
        </ol>
      )}
    </li>
  )
}
