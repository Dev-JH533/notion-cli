// https://nuxt.com/docs/api/configuration/nuxt-config
export default defineNuxtConfig({
  modules: ['@nuxt/eslint'],
  ssr: false,
  devtools: { enabled: true },
  app: { head: { title: 'Notion → Tistory' } },
  compatibilityDate: '2025-07-15',
  nitro: {
    // 개발 중 /api 요청을 Spring(8080)으로 넘긴다.
    devProxy: {
      '/api': { target: 'http://localhost:8080/api', changeOrigin: true },
    },
  },
  typescript: { strict: true },
  // 코드 스타일도 ESLint가 맞춘다. 고치기: npm run lint:fix
  eslint: { config: { stylistic: true } },
})
