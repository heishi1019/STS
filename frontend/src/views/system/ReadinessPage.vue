<template>
  <main class="readiness-page">
    <header>
      <div><p class="eyebrow">DEMO READINESS</p><h1>演示前一键预检</h1><p>在录屏或答辩前确认关键服务、数据与模型配置。</p></div>
      <el-button type="primary" :loading="loading" @click="load">重新检查</el-button>
    </header>
    <div class="check-grid" v-loading="loading">
      <article v-for="(item, key) in checks" :key="key" class="check-card">
        <span class="status-dot" :class="item.status.toLowerCase()" />
        <div><h2>{{ labels[key] || key }}</h2><p>{{ item.message }}</p></div>
        <el-tag :type="tagType(item.status)">{{ item.status }}</el-tag>
      </article>
    </div>
    <el-alert class="demo-tip" title="建议在正式演示前 10 分钟完成预检，并提前执行一次搜索与采集任务。" type="info" show-icon :closable="false" />
  </main>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { getSystemReadiness } from '../../api/paper'
const checks=ref({}); const loading=ref(false)
const labels={backend:'前端与后端',database:'MySQL 数据库',pubmed:'PubMed / PMC 采集',reviewModel:'智能综述模型'}
async function load(){loading.value=true;try{checks.value=(await getSystemReadiness())?.data||{}}finally{loading.value=false}}
function tagType(status){return status==='UP'?'success':status==='WARN'?'warning':'danger'}
onMounted(load)
</script>
<style scoped>
.readiness-page{max-width:1120px;margin:0 auto}.readiness-page header{display:flex;justify-content:space-between;align-items:flex-end;margin-bottom:22px}.eyebrow{margin:0;color:#0f766e;font-size:12px;font-weight:800;letter-spacing:.12em}h1{margin:6px 0;font-size:32px}header p:last-child{margin:0;color:#64748b}.check-grid{display:grid;grid-template-columns:repeat(2,1fr);gap:14px}.check-card{display:grid;grid-template-columns:auto 1fr auto;gap:14px;align-items:center;padding:20px;background:#fff;border:1px solid #e2e8f0;border-radius:14px}.check-card h2{margin:0 0 5px;font-size:17px}.check-card p{margin:0;color:#64748b}.status-dot{width:12px;height:12px;border-radius:50%;background:#ef4444}.status-dot.up{background:#10b981}.status-dot.warn{background:#f59e0b}.demo-tip{margin-top:18px}@media(max-width:760px){.check-grid{grid-template-columns:1fr}.readiness-page header{align-items:flex-start;flex-direction:column;gap:14px}}
</style>
