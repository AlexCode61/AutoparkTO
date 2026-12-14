import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

// В режиме разработки запросы /api и /ws проксируются на Spring Boot,
// поэтому CORS настраивать не нужно.
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const backend = env.VITE_BACKEND_URL || 'http://localhost:8080';
  return {
    plugins: [react()],
    server: {
      port: 5173,
      proxy: {
        '/api': { target: backend, changeOrigin: true },
        '/ws': { target: backend.replace(/^http/, 'ws'), ws: true },
        '/swagger-ui': { target: backend, changeOrigin: true },
        '/v3/api-docs': { target: backend, changeOrigin: true },
      },
    },
  };
});
