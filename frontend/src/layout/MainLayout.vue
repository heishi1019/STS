<template>
  <el-container class="main-layout">
    <AppHeader />

    <el-main class="page-main">
      <RouterView />
    </el-main>
  </el-container>
</template>

<script setup>
import AppHeader from '../components/AppHeader.vue'
</script>

<style scoped>
.main-layout {
  min-height: 100vh;
  flex-direction: column;
  background: #f5f7fb;
}

.page-main {
  padding: 22px 28px 36px;
}

@media (max-width: 760px) {
  .page-main { padding: 16px 14px 28px; }
}
</style>
