import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'

// Vite removes the unused entry from each production build.
const entry = import.meta.env.MODE === 'demo' ? import('./Demo.jsx') : import('./App.jsx')

entry.then(({ default: App }) => {
  createRoot(document.getElementById('root')).render(
    <StrictMode>
      <App />
    </StrictMode>,
  )
})
