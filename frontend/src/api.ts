export type Product = {
  id: number
  name: string
  price: number
  available: number
}

export type OrderStatus = 'PENDING' | 'STOCK_RESERVED' | 'CONFIRMED' | 'CANCELLED'

export type Order = {
  id: string
  customerEmail: string
  status: OrderStatus
  totalAmount: number
  failureReason: string | null
  createdAt: string
  items: { productId: number; productName: string; unitPrice: number; quantity: number }[]
}

async function request<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, init)
  if (!response.ok) {
    const problem = await response.json().catch(() => null)
    throw new Error(problem?.detail ?? `Request failed (HTTP ${response.status})`)
  }
  return response.json()
}

export const getProducts = () => request<Product[]>('/api/products')

export const getOrders = () => request<Order[]>('/api/orders')

export const createOrder = (
  customerEmail: string,
  items: { productId: number; quantity: number }[],
) =>
  request<Order>('/api/orders', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ customerEmail, items }),
  })
