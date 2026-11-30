import { resolve } from 'node:path'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

export default defineConfig({
  plugins: [react()],
  server: { port: 5173 },
  test: {
    environment: 'jsdom',
    // Absolute path built from the working directory: on Windows, a drive letter written
    // in another case ("d:" and "D:") would otherwise load Vitest twice.
    setupFiles: [resolve(process.cwd(), 'src/test/setup.ts')],
  },
})
