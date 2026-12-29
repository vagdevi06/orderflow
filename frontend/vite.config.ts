import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    // Send API calls to the right backend service.
    proxy: {
      '/api/orders': 'http://localhost:8081',
      '/api/products': 'http://localhost:8082',
    },
  },
})
