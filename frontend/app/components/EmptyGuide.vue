<script setup lang="ts">
/** 변환 전 첫 화면: 사용 순서와 노션 링크 복사 방법. */
</script>

<template>
  <section class="empty">
    <h1>노션 페이지를 Tistory HTML로 바꿉니다</h1>
    <p class="empty-sub">
      위 입력란에 페이지 URL을 넣고 변환을 누르세요.
    </p>
    <ol class="steps">
      <li class="card">
        <span class="step-no">1</span>
        <div>
          <strong>변환</strong>
          <p>노션 페이지를 불러와 Tistory에 붙여넣을 HTML을 만듭니다.</p>
        </div>
      </li>
      <li class="card">
        <span class="step-no">2</span>
        <div>
          <strong>편집 후 복사</strong>
          <p>필요하면 HTML을 고치고, Tistory 글쓰기의 HTML 모드에 붙여넣습니다.</p>
        </div>
      </li>
      <li class="card">
        <span class="step-no">3</span>
        <div>
          <strong>이미지 올리기</strong>
          <p>이미지 zip을 받아 번호 순서대로 올리고, Tistory HTML을 붙여넣으면 박스 자리에 넣어 줍니다.</p>
        </div>
      </li>
    </ol>
    <section class="url-guide card">
      <div class="url-guide-text">
        <h2>노션 페이지 URL 복사하기</h2>
        <ol class="url-guide-steps">
          <li>노션에서 변환할 페이지를 엽니다.</li>
          <li>오른쪽 위 <kbd>···</kbd> 메뉴를 누릅니다.</li>
          <li><strong>링크 복사</strong>를 누릅니다. 단축키 <kbd>Ctrl</kbd>+<kbd>L</kbd>, Mac <kbd>⌘</kbd>+<kbd>L</kbd></li>
          <li>위 입력란에 붙여넣고 <strong>변환</strong>을 누릅니다.</li>
        </ol>
        <p class="url-guide-note">
          노션 연결(integration)에 공유된 페이지만 변환됩니다. 같은 <kbd>···</kbd> 메뉴의 <strong>연결</strong>에서 추가할 수 있습니다.
        </p>
      </div>
      <!-- 노션 메뉴 위치를 보여주는 단순화한 그림. 실제 화면 캡처는 쓰지 않는다. -->
      <div
        class="mock"
        aria-hidden="true"
      >
        <div class="mock-bar">
          <span class="mock-line mock-w40" />
          <span class="mock-icons">
            <span class="mock-chip">공유</span>
            <span class="mock-dots">···</span>
          </span>
        </div>
        <div class="mock-menu">
          <div class="mock-item mock-item-active">
            <span>🔗 링크 복사</span>
            <span class="mock-key">Ctrl+L</span>
          </div>
          <div class="mock-item">
            <span class="mock-line mock-w60" />
          </div>
          <div class="mock-item">
            <span class="mock-line mock-w45" />
          </div>
          <div class="mock-item">
            <span class="mock-line mock-w55" />
          </div>
        </div>
      </div>
    </section>
  </section>
</template>

<style scoped>
.empty { margin: auto; max-width: 720px; text-align: center; padding: 24px 0 64px; }
.empty h1 { margin: 0 0 8px; font-size: 24px; letter-spacing: -0.02em; }
.empty-sub { margin: 0 0 32px; color: var(--text-sub); }
.steps { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; margin: 0; padding: 0; list-style: none; text-align: left; }
.steps li { display: flex; gap: 12px; padding: 16px; }
.steps p { margin: 4px 0 0; color: var(--text-sub); font-size: 13px; line-height: 1.5; }
.step-no {
  display: grid; place-items: center; flex: none; width: 24px; height: 24px; border-radius: var(--radius-round);
  background: var(--accent-soft); color: var(--accent); font-size: 12px; font-weight: 700;
}

.url-guide { display: grid; grid-template-columns: 1fr 260px; gap: 24px; align-items: center; margin-top: 16px; padding: 20px 24px; text-align: left; }
.url-guide h2 { margin: 0 0 10px; font-size: 15px; }
.url-guide-steps { margin: 0; padding-left: 20px; font-size: 13px; line-height: 1.9; }
.url-guide-note { margin: 10px 0 0; color: var(--text-sub); font-size: 12px; line-height: 1.6; }

.mock { padding: 10px; border: 1px solid var(--border); border-radius: var(--radius); background: var(--surface-muted); font-size: 12px; }
.mock-bar { display: flex; align-items: center; justify-content: space-between; margin-bottom: 8px; }
.mock-icons { display: flex; align-items: center; gap: 8px; color: var(--text-sub); }
.mock-chip { font-size: 11px; }
.mock-dots {
  padding: 0 6px; border-radius: var(--radius-xs); font-weight: 700; line-height: 20px;
  background: var(--accent-soft); color: var(--accent); box-shadow: var(--focus-ring);
}
.mock-menu { margin-left: 40px; padding: 4px; border: 1px solid var(--border); border-radius: var(--radius-sm); background: var(--surface); box-shadow: var(--shadow); }
.mock-item { display: flex; align-items: center; justify-content: space-between; height: 26px; padding: 0 8px; border-radius: var(--radius-xs); }
.mock-item-active { background: var(--accent-soft); color: var(--accent); font-weight: 600; outline: 1px solid var(--accent-ring); outline-offset: -1px; }
.mock-key { color: var(--text-sub); font-size: 11px; font-weight: 400; }
.mock-line { display: block; height: 6px; border-radius: var(--radius-round); background: var(--border); }
.mock-w40 { width: 40%; }
.mock-w45 { width: 45%; }
.mock-w55 { width: 55%; }
.mock-w60 { width: 60%; }

@media (max-width: 900px) {
  .steps { grid-template-columns: 1fr; }
  .url-guide { grid-template-columns: 1fr; }
}
</style>
