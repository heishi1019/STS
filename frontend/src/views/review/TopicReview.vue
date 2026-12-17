<template>
  <main class="review-page">
    <header class="review-header">
      <div>
        <p class="eyebrow">TRACEABLE EVIDENCE REVIEW</p>
        <h1>专题智能综述</h1>
        <p>只使用已纳入或已引用的文献，生成内容必须带可定位引文。</p>
      </div>
      <div class="header-actions">
        <el-button @click="$router.push('/literature')">返回工作台</el-button>
        <el-button type="primary" :loading="generating" @click="generate">生成新综述</el-button>
      </div>
    </header>

    <el-alert v-if="error" type="warning" :title="error" show-icon :closable="false" />
    <div class="review-layout">
      <aside class="history-panel">
        <h2>生成记录</h2>
        <button v-for="item in reviews" :key="item.id" class="history-item" :class="{ active: current?.id === item.id }" @click="current = item">
          <strong>{{ item.title }}</strong>
          <span>{{ formatDate(item.createdAt) }} · {{ item.paperCount }} 篇</span>
        </button>
        <el-empty v-if="!loading && reviews.length === 0" description="尚未生成综述" :image-size="64" />
      </aside>

      <article class="review-content" v-loading="loading">
        <template v-if="current">
          <div class="review-meta">
            <el-tag type="success">{{ current.paperCount }} 篇证据</el-tag>
            <span>模型：{{ current.modelName }}</span>
            <span>{{ formatDate(current.createdAt) }}</span>
          </div>
          <div class="markdown-body" v-html="renderMarkdown(current.contentMarkdown)" @click="handleCitationClick" />
        </template>
        <el-empty v-else description="选择记录或生成第一份可追溯综述" />
      </article>

      <aside class="evidence-panel">
        <h2>引文证据</h2>
        <div v-for="(item, number) in citationMap" :id="`citation-${number}`" :key="number" class="evidence-card" :class="{ highlighted: highlighted === String(number) }">
          <span class="citation-number">[{{ number }}]</span>
          <RouterLink :to="`/papers/${item.paperId}`">{{ item.title }}</RouterLink>
          <small v-if="item.pmid">PMID {{ item.pmid }}</small>
          <small v-else-if="item.doi">DOI {{ item.doi }}</small>
        </div>
      </aside>
    </div>
  </main>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { generateTopicReview, getTopicReviews } from '../../api/paper'

const route = useRoute()
const reviews = ref([])
const current = ref(null)
const loading = ref(false)
const generating = ref(false)
const error = ref('')
const highlighted = ref('')
const citationMap = computed(() => {
  try { return JSON.parse(current.value?.citationMap || '{}') } catch { return {} }
})

async function load() {
  loading.value = true
  try {
    const response = await getTopicReviews(route.params.topicId)
    reviews.value = response?.data || []
    current.value = reviews.value[0] || null
  } catch (e) { error.value = e.message } finally { loading.value = false }
}

async function generate() {
  generating.value = true
  error.value = ''
  try {
    const response = await generateTopicReview(route.params.topicId)
    reviews.value.unshift(response.data)
    current.value = response.data
    ElMessage.success('智能综述生成成功')
  } catch (e) { error.value = e.message } finally { generating.value = false }
}

function renderMarkdown(value = '') {
  const escaped = value.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
  return escaped.split('\n').map(line => {
    if (line.startsWith('### ')) return `<h3>${line.slice(4)}</h3>`
    if (line.startsWith('## ')) return `<h2>${line.slice(3)}</h2>`
    if (line.startsWith('# ')) return `<h1>${line.slice(2)}</h1>`
    const linked = line.replace(/\[(\d+)\]/g, '<button class="citation-link" data-citation="$1">[$1]</button>')
    return line.trim() ? `<p>${linked}</p>` : ''
  }).join('')
}
function handleCitationClick(event) {
  const number = event.target?.dataset?.citation
  if (!number) return
  highlighted.value = number
  document.getElementById(`citation-${number}`)?.scrollIntoView({ behavior: 'smooth', block: 'center' })
}
function formatDate(value) { return value ? new Date(value).toLocaleString('zh-CN') : '-' }
onMounted(load)
</script>

<style scoped>
.review-page { max-width: 1440px; margin: 0 auto; color: #172033; }
.review-header { display:flex; justify-content:space-between; align-items:flex-end; gap:24px; margin-bottom:20px; }
.eyebrow { margin:0 0 6px; color:#0f766e; font-size:12px; font-weight:800; letter-spacing:.12em; }
h1 { margin:0; font-size:32px; } .review-header p:last-child { margin:8px 0 0; color:#64748b; }
.header-actions { display:flex; gap:10px; }
.review-layout { display:grid; grid-template-columns:220px minmax(0,1fr) 300px; gap:16px; margin-top:16px; align-items:start; }
.history-panel,.review-content,.evidence-panel { background:#fff; border:1px solid #e2e8f0; border-radius:14px; padding:18px; }
.history-panel h2,.evidence-panel h2 { margin:0 0 14px; font-size:16px; }
.history-item { width:100%; border:0; border-left:3px solid transparent; background:transparent; padding:11px 10px; text-align:left; cursor:pointer; }
.history-item.active { border-left-color:#0f766e; background:#ecfdf5; }
.history-item strong,.history-item span { display:block; } .history-item span { margin-top:4px; color:#64748b; font-size:12px; }
.review-content { min-height:560px; padding:28px 34px; }
.review-meta { display:flex; gap:14px; align-items:center; padding-bottom:16px; border-bottom:1px solid #e2e8f0; color:#64748b; font-size:13px; }
.markdown-body :deep(h2) { margin:28px 0 10px; font-size:22px; color:#0f3d5e; }
.markdown-body :deep(p) { line-height:1.9; color:#334155; }
.markdown-body :deep(.citation-link) { border:0; padding:0 2px; background:transparent; color:#047857; font-weight:800; cursor:pointer; }
.evidence-card { margin-bottom:10px; padding:12px; border:1px solid #e2e8f0; border-radius:10px; transition:.2s; }
.evidence-card.highlighted { border-color:#10b981; background:#ecfdf5; }
.evidence-card a,.evidence-card small { display:block; } .evidence-card a { margin:5px 0; color:#075985; font-size:13px; line-height:1.45; text-decoration:none; }
.evidence-card small { color:#64748b; } .citation-number { color:#047857; font-weight:800; }
@media(max-width:1100px){.review-layout{grid-template-columns:190px 1fr}.evidence-panel{grid-column:1/-1}.review-header{align-items:flex-start;flex-direction:column}}
@media(max-width:760px){.review-layout{grid-template-columns:1fr}.review-content{padding:20px}.header-actions{width:100%}}
</style>
