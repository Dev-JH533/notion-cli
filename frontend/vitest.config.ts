import { defineConfig } from 'vitest/config'

// 컴포넌트가 아닌 로직(composables)만 테스트한다. Nuxt 런타임 없이 빠르게 돈다.
export default defineConfig({
  test: {
    include: ['tests/**/*.test.ts'],
    environment: 'node',
  },
})
