import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const apiBaseUrl = env.VITE_API_BASE_URL || '/api'
  const proxyTarget = env.VITE_PROXY_TARGET || 'http://localhost:8080'

  return {
    plugins: [vue()],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
    server: {
      port: 5173,
      proxy: {
        // 后端接口路径本身已含 /api 前缀（见 api.yaml 与 Controller @RequestMapping），
        // 因此这里只做转发、不做 rewrite，避免把 /api/admin/login 误改成 /admin/login。
        [apiBaseUrl]: {
          target: proxyTarget,
          changeOrigin: true,
        },
      },
    },
  }
})
