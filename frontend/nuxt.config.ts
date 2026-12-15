// https://nuxt.com/docs/api/configuration/nuxt-config
export default defineNuxtConfig({
  compatibilityDate: '2025-07-15',
  devtools: { enabled: true },
  ssr: false,
  typescript: { strict: true },
  app: { head: { title: 'Notion → Tistory' } },
  nitro: {
    // 개발 중 /api 요청을 Spring(8080)으로 넘긴다.
    devProxy: {
      '/api': { target: 'http://localhost:8080/api', changeOrigin: true },
    },
  },
})
