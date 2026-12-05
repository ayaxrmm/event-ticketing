import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

// The gateway allows CORS only for http://localhost:3000, so the dev server runs on 3000.
// /api is also proxied to the gateway, so the browser talks to one origin.
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, '.', '');
  return {
    plugins: [react()],
    server: {
      port: 3000,
      strictPort: true,
      proxy: {
        '/api': {
          target: env.VITE_GATEWAY_URL || 'http://localhost:8080',
          changeOrigin: true,
        },
      },
    },
  };
});
