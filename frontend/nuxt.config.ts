// https://nuxt.com/docs/api/configuration/nuxt-config
export default defineNuxtConfig({
  modules: ['@nuxt/eslint'],
  ssr: false,
  devtools: { enabled: true },
  app: {
    head: {
      title: 'Notion CLI',
      // 헤더 로고와 같은 파란 NC 아이콘. SVG를 못 쓰는 환경은 favicon.ico를 쓴다.
      link: [
        { rel: 'icon', type: 'image/svg+xml', href: '/favicon.svg' },
        { rel: 'icon', href: '/favicon.ico', sizes: '16x16 32x32 48x48' },
      ],
    },
  },
  // 색 변수와 버튼, 배지, 배너, 카드 같은 공통 스타일
  css: ['~/assets/css/main.css'],
  compatibilityDate: '2025-07-15',
  nitro: {
    // 개발 중 /api 요청을 Spring(8080)으로 넘긴다.
    devProxy: {
      '/api': { target: 'http://localhost:8080/api', changeOrigin: true },
    },
  },
  vite: {
    // 개발 서버가 처음 열릴 때 편집기 라이브러리 때문에 페이지가 다시 로드되지 않도록 미리 번들링한다.
    optimizeDeps: { include: ['codemirror', '@codemirror/lang-html'] },
  },
  typescript: { strict: true },
  // 코드 스타일도 ESLint가 맞춘다. 고치기: npm run lint:fix
  eslint: { config: { stylistic: true } },
})
