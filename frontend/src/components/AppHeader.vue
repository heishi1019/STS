<template>
  <header class="app-header">
    <div class="app-header-inner">
      <RouterLink class="app-brand" to="/">
        <div class="app-brand-mark" aria-hidden="true">B</div>
        <div>
          <div class="app-brand-title">生物医学文献知识服务平台</div>
          <div class="app-brand-subtitle">Biomedical Literature Knowledge Service</div>
        </div>
      </RouterLink>

      <nav class="app-nav" aria-label="主导航">
        <RouterLink to="/">首页</RouterLink>
        <RouterLink to="/literature">文献工作台</RouterLink>
        <RouterLink to="/crawl">采集任务</RouterLink>
        <RouterLink to="/readiness">演示预检</RouterLink>
      </nav>
    </div>
  </header>
</template>

<style scoped>
.app-header {
  height: 72px;
  background: #ffffff;
  border-bottom: 1px solid #e5e7eb;
}

.app-header-inner {
  width: 100%;
  max-width: 1250px;
  height: 100%;
  margin: 0 auto;
  padding: 0 28px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-sizing: border-box;
}

.app-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  color: inherit;
  text-decoration: none;
  min-width: 0;
}

.app-brand-mark {
  width: 44px;
  height: 44px;
  flex: 0 0 44px;
  display: grid;
  place-items: center;
  border-radius: 12px;
  background: #0f766e;
  color: #ffffff;
  font-size: 20px;
  font-weight: 800;
}

.app-brand-title {
  overflow: hidden;
  color: #0f172a;
  font-size: 18px;
  font-weight: 800;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.app-brand-subtitle {
  margin-top: 3px;
  color: #64748b;
  font-size: 12px;
}

.app-nav {
  display: flex;
  align-items: center;
  gap: 28px;
  margin-left: 24px;
}

.app-nav a {
  color: #334155;
  font-size: 15px;
  font-weight: 700;
  text-decoration: none;
  white-space: nowrap;
}

.app-nav a:hover,
.app-nav a.router-link-active {
  color: #047857;
}

@media (max-width: 760px) {
  .app-header {
    height: auto;
  }

  .app-header-inner {
    align-items: flex-start;
    flex-direction: column;
    gap: 14px;
    padding: 16px 20px;
  }

  .app-nav {
    width: 100%;
    gap: 18px;
    margin-left: 0;
    overflow-x: auto;
    padding-bottom: 2px;
  }
}
</style>
