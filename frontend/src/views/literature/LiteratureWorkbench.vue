<template>
  <div class="literature-page">
    <div class="page-heading">
      <div>
        <h1>文献工作台</h1>
        <p>在一个页面完成文献检索、专题筛选、专题维护和文献归类。</p>
      </div>
      <el-button type="primary" @click="openCreateTopicDialog">新增专题</el-button>
    </div>

    <div class="workspace" :class="{ 'sidebar-collapsed': sidebarCollapsed }">
      <aside class="topic-panel" :class="{ collapsed: sidebarCollapsed }">
        <button
          class="topic-panel-toggle"
          type="button"
          :aria-expanded="String(!sidebarCollapsed)"
          :aria-label="sidebarCollapsed ? '展开专题和标签侧栏' : '收起专题和标签侧栏'"
          :title="sidebarCollapsed ? '展开专题和标签侧栏' : '收起专题和标签侧栏'"
          @click="sidebarCollapsed = !sidebarCollapsed"
        >
          <span class="topic-panel-toggle-icon" aria-hidden="true">{{ sidebarCollapsed ? '›' : '‹' }}</span>
          <span class="topic-panel-toggle-label">{{ sidebarCollapsed ? '展开' : '收起' }}</span>
        </button>
        <div class="topic-panel-header">
          <h2>专题</h2>
          <span>{{ topics.length }} 个专题</span>
        </div>

        <button
          class="topic-item"
          :class="{ active: selectedTopicId === null && selectedTagId === null }"
          type="button"
          @click="selectTopic(null)"
        >
          <span>全部文献</span>
          <small>查看数据库中的所有文献</small>
        </button>

        <button
          v-for="topic in topics"
          :key="topic.id"
          class="topic-item"
          :class="{ active: selectedTopicId === topic.id }"
          type="button"
          @click="selectTopic(topic.id)"
        >
          <span>{{ topic.name }}</span>
          <small>{{ topic.description || topic.searchQuery || '暂无说明' }}</small>
        </button>

        <section class="tag-section" aria-labelledby="tag-section-title">
          <div class="topic-panel-header tag-panel-header">
            <h3 id="tag-section-title">标签</h3>
            <el-button link type="primary" @click="openTagDrawer">管理</el-button>
          </div>
          <button
            v-for="tag in tags"
            :key="tag.id"
            class="topic-item tag-item"
            :class="{ active: selectedTagId === tag.id }"
            type="button"
            @click="selectTag(tag.id)"
          >
            <span>
              <i class="tag-color" :style="{ backgroundColor: tag.color || '#409EFF' }" aria-hidden="true"></i>
              {{ tag.name }}
            </span>
            <small>{{ tag.description || '按标签筛选文献' }}</small>
          </button>
          <el-empty v-if="tags.length === 0" :image-size="48" description="暂无标签" />
        </section>
      </aside>

      <main class="paper-panel">
        <el-card shadow="never" class="paper-card">
          <template #header>
            <div class="card-header">
              <div>
                <h2>{{ currentTopicName }}</h2>
                <p>共 {{ pageInfo.total }} 篇文献</p>
              </div>
              <div v-if="currentTopic" class="topic-actions">
                <el-button type="success" plain @click="openReview">智能综述</el-button>
                <el-button @click="openEditTopicDialog(currentTopic)">编辑专题</el-button>
                <el-button type="danger" plain @click="confirmDeleteTopic(currentTopic)">删除专题</el-button>
              </div>
            </div>
          </template>

          <el-form :inline="true" class="search-form" @submit.prevent>
            <el-form-item label="标题">
              <el-input v-model="query.title" clearable placeholder="文献标题" @keyup.enter="handleSearch" />
            </el-form-item>
            <el-form-item label="作者">
              <el-input v-model="query.author" clearable placeholder="作者姓名" @keyup.enter="handleSearch" />
            </el-form-item>
            <el-form-item label="期刊">
              <el-input v-model="query.journal" clearable placeholder="期刊名称" @keyup.enter="handleSearch" />
            </el-form-item>
            <template v-if="advancedSearchVisible">
              <el-form-item label="关键词">
                <el-input v-model="query.keyword" clearable placeholder="关键词" @keyup.enter="handleSearch" />
              </el-form-item>
              <el-form-item label="年份">
                <el-input v-model="query.year" clearable placeholder="例如 2026" @keyup.enter="handleSearch" />
              </el-form-item>
              <el-form-item label="DOI">
                <el-input v-model="query.doi" clearable placeholder="DOI" @keyup.enter="handleSearch" />
              </el-form-item>
              <el-form-item label="PMID">
                <el-input v-model="query.pmid" clearable placeholder="PMID" @keyup.enter="handleSearch" />
              </el-form-item>
              <el-form-item label="标签">
                <el-select v-model="query.tagId" clearable filterable placeholder="全部标签">
                  <el-option v-for="tag in tags" :key="tag.id" :label="tag.name" :value="tag.id" />
                </el-select>
              </el-form-item>
            </template>
            <el-form-item>
              <el-button type="primary" :loading="loading" @click="handleSearch">搜索</el-button>
              <el-button :disabled="loading" @click="resetQuery">重置</el-button>
              <el-button link type="primary" @click="advancedSearchVisible = !advancedSearchVisible">
                {{ advancedSearchVisible ? '收起条件' : '更多条件' }}
              </el-button>
            </el-form-item>
          </el-form>

          <div v-if="selectedTopicId" class="evidence-summary">
            <span><strong>{{ evidenceSummary.total || 0 }}</strong> 全部</span>
            <span><strong>{{ evidenceSummary.pending || 0 }}</strong> 待筛选</span>
            <span class="included"><strong>{{ evidenceSummary.included || 0 }}</strong> 已纳入</span>
            <span class="excluded"><strong>{{ evidenceSummary.excluded || 0 }}</strong> 已排除</span>
            <span><strong>{{ evidenceSummary.cited || 0 }}</strong> 已引用</span>
          </div>

          <el-alert
            v-if="errorMessage"
            class="state-alert"
            type="error"
            :title="errorMessage"
            show-icon
            :closable="false"
          />

          <div v-loading="loading" class="paper-table">
            <div v-if="papers.length > 0" class="paper-table-head" aria-hidden="true">
              <span>文献与基本信息</span>
              <span>专题操作</span>
            </div>

            <el-empty v-if="papers.length === 0 && !loading" description="暂无文献数据" />

            <article
              v-for="row in papers"
              :key="row.id"
              class="paper-row"
              @click="goDetail(row)"
            >
              <div class="paper-main">
                <button
                  class="paper-title-link"
                  type="button"
                  :title="row.title || '未命名文献'"
                  @click.stop="goDetail(row)"
                >
                  {{ row.title || '未命名文献' }}
                </button>
                <div class="paper-meta">
                  <span class="paper-journal">{{ row.journal || '期刊未记录' }}</span>
                  <span v-if="row.publishYear">{{ row.publishYear }} 年</span>
                </div>
                <div v-if="row.pmid || row.doi" class="paper-identifiers">
                  <span v-if="row.pmid">PMID: {{ row.pmid }}</span>
                  <span v-if="row.doi" :title="row.doi">DOI: {{ row.doi }}</span>
                </div>
              </div>

              <div class="paper-topic-action" @click.stop>
                <el-dropdown v-if="selectedTopicId" trigger="click" @command="(status) => changeEvidence(row, status)">
                  <el-button size="small" :type="evidenceType(evidenceOf(row.id))" plain>{{ evidenceLabel(evidenceOf(row.id)) }}</el-button>
                  <template #dropdown><el-dropdown-menu><el-dropdown-item command="PENDING">待筛选</el-dropdown-item><el-dropdown-item command="INCLUDED">纳入证据</el-dropdown-item><el-dropdown-item command="EXCLUDED">排除</el-dropdown-item><el-dropdown-item command="CITED">标记已引用</el-dropdown-item></el-dropdown-menu></template>
                </el-dropdown>
                <el-button
                  v-if="selectedTopicId"
                  link
                  type="danger"
                  title="移出当前专题"
                  @click="removeFromCurrentTopic(row)"
                >
                  移出专题
                </el-button>

                <el-dropdown
                  v-else
                  trigger="click"
                  @command="(topicId) => addToTopic(row, topicId)"
                >
                  <el-button link type="success" title="加入专题">
                    加入专题
                  </el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item
                        v-for="topic in topics"
                        :key="topic.id"
                        :command="topic.id"
                      >
                        {{ topic.name }}
                      </el-dropdown-item>
                      <el-dropdown-item v-if="topics.length === 0" disabled>
                        暂无专题
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </div>
            </article>
          </div>

          <div class="pagination-row">
            <el-pagination
              v-model:current-page="pageInfo.page"
              v-model:page-size="pageInfo.size"
              :page-sizes="[10, 20, 50, 100]"
              :total="pageInfo.total"
              :pager-count="5"
              :disabled="loading"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="handlePageChange"
              @size-change="handleSizeChange"
            />
          </div>
        </el-card>
      </main>
    </div>

    <el-dialog
      v-model="topicDialogVisible"
      :title="topicDialogMode === 'create' ? '新增专题' : '编辑专题'"
      width="540px"
      destroy-on-close
      @closed="resetTopicForm"
    >
      <el-form ref="topicFormRef" :model="topicForm" :rules="topicRules" label-width="90px" @submit.prevent>
        <el-form-item label="专题名称" prop="name">
          <el-input
            v-model="topicForm.name"
            maxlength="255"
            show-word-limit
            placeholder="例如：糖尿病相关研究"
            @blur="fillSlugIfEmpty"
            @keyup.enter="submitTopicForm"
          />
        </el-form-item>
        <el-form-item label="Slug" prop="slug">
          <el-input
            v-model="topicForm.slug"
            maxlength="255"
            show-word-limit
            placeholder="例如：diabetes-research"
            @keyup.enter="submitTopicForm"
          />
        </el-form-item>
        <el-form-item label="专题说明">
          <el-input
            v-model="topicForm.description"
            type="textarea"
            :rows="3"
            maxlength="1000"
            show-word-limit
            placeholder="可填写专题说明"
          />
        </el-form-item>
        <el-form-item label="检索式">
          <el-input
            v-model="topicForm.searchQuery"
            type="textarea"
            :rows="3"
            maxlength="1000"
            show-word-limit
            placeholder="可填写 PubMed 检索式，如 diabetes mellitus[Title/Abstract]"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button :disabled="topicSubmitting" @click="topicDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="topicSubmitting" @click="submitTopicForm">
          保存
        </el-button>
      </template>
    </el-dialog>

    <el-drawer
      v-model="tagDrawerVisible"
      class="tag-drawer"
      title="标签管理"
      size="720px"
      destroy-on-close
      @closed="loadFilters"
    >
      <TagList />
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'

import TagList from '../tag/TagList.vue'
import {
  addPaperTopic,
  createTopic,
  deleteTopic,
  getPapers,
  getTags,
  getTopics,
  getEvidenceRelations,
  getEvidenceSummary,
  removePaperTopic,
  showRequestError,
  updateTopic,
  updateEvidence,
} from '../../api/paper'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const errorMessage = ref('')
const papers = ref([])
const tags = ref([])
const topics = ref([])
const selectedTopicId = ref(null)
const selectedTagId = ref(null)
const sidebarCollapsed = ref(false)
const topicDialogVisible = ref(false)
const topicDialogMode = ref('create')
const topicSubmitting = ref(false)
const advancedSearchVisible = ref(false)
const tagDrawerVisible = ref(false)
const editingTopicId = ref(null)
const evidenceSummary = ref({})
const evidenceRelations = ref({})
const topicFormRef = ref(null)

const query = reactive({
  title: '',
  author: '',
  keyword: '',
  journal: '',
  doi: '',
  pmid: '',
  year: '',
  tagId: null,
})
const pageInfo = reactive({
  page: 1,
  size: 20,
  total: 0,
  pages: 0,
})
const topicForm = reactive({
  name: '',
  slug: '',
  description: '',
  searchQuery: '',
})

const topicRules = {
  name: [
    { required: true, message: '专题名称不能为空', trigger: 'blur' },
    { max: 255, message: '专题名称不能超过 255 个字符', trigger: 'blur' },
  ],
  slug: [
    { required: true, message: '专题 slug 不能为空', trigger: 'blur' },
    {
      pattern: /^[a-zA-Z0-9][a-zA-Z0-9_-]*$/,
      message: 'Slug 只能包含字母、数字、下划线和中划线',
      trigger: 'blur',
    },
  ],
}

let active = true
let requestSeq = 0

const currentTopic = computed(() => topics.value.find((topic) => topic.id === selectedTopicId.value) || null)
const currentTag = computed(() => tags.value.find((tag) => tag.id === selectedTagId.value) || null)
const currentTopicName = computed(() => {
  const filters = []
  if (currentTopic.value) filters.push(`专题：${currentTopic.value.name}`)
  if (currentTag.value) filters.push(`标签：${currentTag.value.name}`)
  return filters.join(' · ') || '全部文献'
})

function cleanText(value) {
  const text = String(value || '').trim()
  return text || undefined
}

function buildParams() {
  const yearText = cleanText(query.year)
  return {
    page: pageInfo.page,
    size: pageInfo.size,
    title: cleanText(query.title),
    author: cleanText(query.author),
    keyword: cleanText(query.keyword),
    journal: cleanText(query.journal),
    doi: cleanText(query.doi),
    pmid: cleanText(query.pmid),
    year: yearText ? Number(yearText) : undefined,
    tagId: selectedTagId.value || query.tagId || undefined,
    topicId: selectedTopicId.value || undefined,
  }
}

async function loadPapers() {
  if (loading.value) return
  const seq = ++requestSeq
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getPapers(buildParams())
    if (!active || seq !== requestSeq) return
    const pageData = result?.data || {}
    papers.value = Array.isArray(pageData.records) ? pageData.records : []
    pageInfo.total = Number(pageData.total || 0)
    pageInfo.pages = Number(pageData.pages || 0)
    pageInfo.page = Number(pageData.current || pageInfo.page)
    pageInfo.size = Number(pageData.size || pageInfo.size)
    if (selectedTopicId.value) await loadEvidence()
  } catch (error) {
    if (!active || seq !== requestSeq) return
    errorMessage.value = error?.message || '文献列表加载失败'
    papers.value = []
    showRequestError(error, '文献列表加载失败')
  } finally {
    if (active && seq === requestSeq) {
      loading.value = false
    }
  }
}

async function loadEvidence() {
  if (!selectedTopicId.value) { evidenceSummary.value = {}; evidenceRelations.value = {}; return }
  const [summaryResult, relationResult] = await Promise.all([getEvidenceSummary(selectedTopicId.value), getEvidenceRelations(selectedTopicId.value)])
  evidenceSummary.value = summaryResult?.data || {}
  evidenceRelations.value = Object.fromEntries((relationResult?.data || []).map(item => [item.paperId, item]))
}

async function loadFilters() {
  try {
    const [tagResult, topicResult] = await Promise.all([getTags(), getTopics()])
    if (!active) return
    tags.value = Array.isArray(tagResult?.data) ? tagResult.data : []
    topics.value = Array.isArray(topicResult?.data) ? topicResult.data : []
  } catch (error) {
    if (!active) return
    showRequestError(error, '筛选项加载失败')
  }
}

function selectTopic(topicId) {
  if (topicId === null) {
    selectedTopicId.value = null
    selectedTagId.value = null
    query.tagId = null
  } else {
    selectedTopicId.value = selectedTopicId.value === topicId ? null : topicId
  }
  pageInfo.page = 1
  loadPapers()
}

function selectTag(tagId) {
  selectedTagId.value = selectedTagId.value === tagId ? null : tagId
  query.tagId = null
  pageInfo.page = 1
  loadPapers()
}

function openTagDrawer() {
  tagDrawerVisible.value = true
}

function handleSearch() {
  pageInfo.page = 1
  loadPapers()
}

function resetQuery() {
  query.title = ''
  query.author = ''
  query.keyword = ''
  query.journal = ''
  query.doi = ''
  query.pmid = ''
  query.year = ''
  query.tagId = null
  pageInfo.page = 1
  loadPapers()
}

function handlePageChange(page) {
  pageInfo.page = page
  loadPapers()
}

function handleSizeChange(size) {
  pageInfo.size = size
  pageInfo.page = 1
  loadPapers()
}

function goDetail(row) {
  if (!row?.id) return
  sessionStorage.setItem('literature-page-state', JSON.stringify({ query: { ...query }, page: pageInfo.page, size: pageInfo.size, topicId: selectedTopicId.value, tagId: selectedTagId.value, sidebarCollapsed: sidebarCollapsed.value }))
  router.push({ name: 'paper-detail', params: { id: row.id } })
}

function openReview() { if (selectedTopicId.value) router.push(`/topics/${selectedTopicId.value}/reviews`) }
function evidenceOf(paperId) { return evidenceRelations.value[paperId]?.evidenceStatus || 'PENDING' }
function evidenceLabel(status) { return ({PENDING:'待筛选',INCLUDED:'已纳入',EXCLUDED:'已排除',CITED:'已引用'})[status] || '待筛选' }
function evidenceType(status) { return status==='INCLUDED'?'success':status==='EXCLUDED'?'danger':status==='CITED'?'primary':'info' }
async function changeEvidence(row, status) {
  let exclusionReason
  if (status === 'EXCLUDED') {
    try { exclusionReason = (await ElMessageBox.prompt('请填写排除原因，便于答辩时说明筛选依据。','排除文献',{inputPattern:/\S+/,inputErrorMessage:'排除原因不能为空'})).value } catch { return }
  }
  try { await updateEvidence(selectedTopicId.value,row.id,{status,exclusionReason}); ElMessage.success('证据状态已更新'); await loadEvidence() } catch(error) { showRequestError(error,'更新证据状态失败') }
}

function openCreateTopicDialog() {
  topicDialogMode.value = 'create'
  editingTopicId.value = null
  resetTopicForm()
  topicDialogVisible.value = true
}

function openEditTopicDialog(topic) {
  topicDialogMode.value = 'edit'
  editingTopicId.value = topic.id
  topicForm.name = topic.name || ''
  topicForm.slug = topic.slug || ''
  topicForm.description = topic.description || ''
  topicForm.searchQuery = topic.searchQuery || ''
  topicDialogVisible.value = true
  nextTick(() => topicFormRef.value?.clearValidate())
}

function fillSlugIfEmpty() {
  if (topicForm.slug.trim()) return
  const generated = topicForm.name
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
  topicForm.slug = generated || `topic-${Date.now()}`
}

async function submitTopicForm() {
  if (topicSubmitting.value) return
  fillSlugIfEmpty()
  const valid = await topicFormRef.value?.validate().catch(() => false)
  if (!valid) return

  topicSubmitting.value = true
  try {
    const payload = {
      name: topicForm.name.trim(),
      slug: topicForm.slug.trim(),
      description: topicForm.description?.trim() || null,
      searchQuery: topicForm.searchQuery?.trim() || null,
    }
    const result = topicDialogMode.value === 'create'
      ? await createTopic(payload)
      : await updateTopic(editingTopicId.value, payload)
    ElMessage.success(result?.message || '专题保存成功')
    topicDialogVisible.value = false
    await loadFilters()
  } catch (error) {
    showRequestError(error, '专题保存失败')
  } finally {
    topicSubmitting.value = false
  }
}

async function confirmDeleteTopic(topic) {
  try {
    await ElMessageBox.confirm(
      `确定删除专题“${topic.name}”吗？删除后该专题与文献的关联也会被清理。`,
      '删除确认',
      {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        confirmButtonClass: 'el-button--danger',
      },
    )
  } catch {
    return
  }

  loading.value = true
  try {
    const result = await deleteTopic(topic.id)
    ElMessage.success(result?.message || '专题删除成功')
    selectedTopicId.value = null
    await loadFilters()
    await loadPapers()
  } catch (error) {
    showRequestError(error, '专题删除失败')
  } finally {
    loading.value = false
  }
}

async function addToTopic(row, topicId) {
  if (!row?.id || !topicId) return
  try {
    const result = await addPaperTopic(row.id, topicId)
    ElMessage.success(result?.message || '已加入专题')
  } catch (error) {
    showRequestError(error, '加入专题失败')
  }
}

async function removeFromCurrentTopic(row) {
  if (!row?.id || !selectedTopicId.value) return
  try {
    const result = await removePaperTopic(row.id, selectedTopicId.value)
    ElMessage.success(result?.message || '已移出专题')
    await loadPapers()
  } catch (error) {
    showRequestError(error, '移出专题失败')
  }
}

function resetTopicForm() {
  topicForm.name = ''
  topicForm.slug = ''
  topicForm.description = ''
  topicForm.searchQuery = ''
  editingTopicId.value = null
  nextTick(() => topicFormRef.value?.clearValidate())
}

onMounted(() => {
  let saved = null
  try { saved = JSON.parse(sessionStorage.getItem('literature-page-state') || 'null') } catch { sessionStorage.removeItem('literature-page-state') }
  const initialTopicId = Number(route.query.topicId)
  const initialTagId = Number(route.query.tagId)
  selectedTopicId.value = Number.isFinite(initialTopicId) && initialTopicId > 0 ? initialTopicId : null
  selectedTagId.value = Number.isFinite(initialTagId) && initialTagId > 0 ? initialTagId : null
  if (!selectedTopicId.value && !selectedTagId.value && saved) {
    Object.assign(query, saved.query || {})
    pageInfo.page = Number(saved.page || 1)
    pageInfo.size = Number(saved.size || 20)
    selectedTopicId.value = saved.topicId || null
    selectedTagId.value = saved.tagId || null
    sidebarCollapsed.value = Boolean(saved.sidebarCollapsed)
  }
  loadFilters()
  loadPapers()
  if (route.query.panel === 'tags') {
    nextTick(() => openTagDrawer())
  }
})

onBeforeUnmount(() => {
  active = false
  requestSeq += 1
})
</script>

<style scoped>
.literature-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.page-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
}

.page-heading h1 {
  margin: 0 0 6px;
  color: #0f172a;
}

.page-heading p {
  margin: 0;
  color: #64748b;
}

.workspace {
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr);
  gap: 18px;
}

.workspace.sidebar-collapsed {
  grid-template-columns: 48px minmax(0, 1fr);
}

.topic-panel {
  align-self: start;
  position: sticky;
  top: 20px;
  padding: 16px;
  border-radius: 14px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
}

.topic-panel-toggle {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  width: 100%;
  min-height: 28px;
  padding: 0 2px;
  margin-bottom: 8px;
  border: 0;
  background: transparent;
  color: #64748b;
  cursor: pointer;
  font: inherit;
}

.topic-panel-toggle:hover,
.topic-panel-toggle:focus-visible {
  color: #0f766e;
  outline: none;
}

.topic-panel-toggle-icon {
  font-size: 24px;
  line-height: 1;
}

.topic-panel-toggle-label {
  margin-left: 4px;
  font-size: 12px;
}

.topic-panel.collapsed {
  padding: 8px;
}

.topic-panel.collapsed > :not(.topic-panel-toggle) {
  display: none;
}

.topic-panel.collapsed .topic-panel-toggle {
  justify-content: center;
  min-height: 32px;
  padding: 0;
  margin: 0;
}

.topic-panel.collapsed .topic-panel-toggle-label {
  display: none;
}

.topic-panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.topic-panel-header h2 {
  margin: 0;
  font-size: 18px;
}

.topic-panel-header span {
  color: #64748b;
  font-size: 13px;
}

.topic-item {
  width: 100%;
  border: 1px solid transparent;
  border-radius: 12px;
  background: transparent;
  padding: 12px;
  margin-bottom: 8px;
  text-align: left;
  cursor: pointer;
  transition: all 0.2s ease;
}

.topic-item span {
  display: block;
  color: #0f172a;
  font-weight: 700;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.topic-item small {
  display: block;
  margin-top: 4px;
  color: #64748b;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.topic-item:hover,
.topic-item.active {
  border-color: #99f6e4;
  background: #ecfdf5;
}

.tag-section {
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid #e5e7eb;
}

.tag-panel-header {
  margin-bottom: 10px;
}

.tag-panel-header h3 {
  margin: 0;
  color: #334155;
  font-size: 15px;
}

.tag-color {
  display: inline-block;
  width: 8px;
  height: 8px;
  margin-right: 6px;
  border-radius: 50%;
  vertical-align: 1px;
}

.tag-section :deep(.el-empty) {
  padding: 10px 0;
}

.tag-drawer :deep(.el-drawer__body) {
  padding: 0 20px 20px;
}

.tag-drawer :deep(.page-card) {
  border: 0;
  box-shadow: none;
}

.paper-panel {
  min-width: 0;
}

.paper-card {
  border-radius: 14px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.card-header h2 {
  margin: 0 0 4px;
}

.card-header p {
  margin: 0;
  color: #64748b;
}

.topic-actions {
  display: flex;
  gap: 8px;
}

.search-form {
  margin-bottom: 8px;
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 0 8px;
}

.search-form :deep(.el-input) {
  width: 180px;
}

.search-form :deep(.el-select) {
  width: 180px;
}

.state-alert {
  margin-bottom: 12px;
}

.pagination-row {
  display: flex;
  min-width: 0;
  overflow-x: auto;
  justify-content: center;
  margin-top: 16px;
  padding: 4px 0 8px;
  white-space: nowrap;
}

.pagination-row :deep(.el-pagination) {
  width: max-content;
  min-width: 0;
  justify-content: center;
  flex-wrap: nowrap;
}

@media (max-width: 760px) {
  .pagination-row {
    justify-content: flex-start;
  }

  .pagination-row :deep(.el-pagination) {
    justify-content: flex-start;
  }
}

.paper-table {
  overflow: hidden;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  background: #ffffff;
}

.evidence-summary { display:flex; gap:10px; flex-wrap:wrap; margin:0 0 14px; padding:12px 14px; border-radius:10px; background:#f8fafc; color:#64748b; font-size:13px; }
.evidence-summary span { padding-right:10px; border-right:1px solid #e2e8f0; }
.evidence-summary span:last-child { border-right:0; }
.evidence-summary strong { margin-right:3px; color:#334155; font-size:16px; }
.evidence-summary .included strong { color:#047857; }
.evidence-summary .excluded strong { color:#dc2626; }

.paper-table-head,
.paper-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 132px;
  gap: 18px;
  align-items: center;
}

.paper-table-head {
  padding: 12px 18px;
  border-bottom: 1px solid #e2e8f0;
  background: #f8fafc;
  color: #64748b;
  font-size: 13px;
  font-weight: 700;
}

.paper-table-head span:last-child {
  text-align: center;
}

.paper-row {
  min-height: 104px;
  padding: 16px 18px;
  border-bottom: 1px solid #e5e7eb;
  cursor: pointer;
  transition: background-color 0.2s ease;
}

.paper-row:last-child {
  border-bottom: 0;
}

.paper-row:hover {
  background: #f8fbff;
}

.paper-main {
  min-width: 0;
}

.paper-title-link {
  display: block;
  width: 100%;
  max-width: 100%;
  padding: 0;
  border: 0;
  background: transparent;
  color: #2563eb;
  cursor: pointer;
  font: inherit;
  font-size: 16px;
  font-weight: 700;
  line-height: 1.45;
  text-align: left;
  white-space: normal;
  overflow-wrap: anywhere;
  word-break: break-word;
}

.paper-title-link:hover,
.paper-title-link:focus-visible {
  font-weight: 800;
  outline: none;
}

.paper-meta,
.paper-identifiers {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 16px;
  margin-top: 8px;
  color: #64748b;
  font-size: 13px;
  line-height: 1.5;
}

.paper-journal {
  max-width: 100%;
  white-space: normal;
  overflow-wrap: anywhere;
}

.paper-identifiers {
  margin-top: 4px;
  color: #94a3b8;
}

.paper-identifiers span {
  overflow-wrap: anywhere;
}

.paper-topic-action {
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: 0;
  white-space: nowrap;
}

.paper-topic-action :deep(.el-button) {
  margin: 0;
}

@media (max-width: 1000px) {
  .workspace {
    grid-template-columns: 1fr;
  }

  .topic-panel {
    position: static;
  }
}

@media (max-width: 680px) {
  .paper-table-head {
    display: none;
  }

  .paper-row {
    grid-template-columns: 1fr;
    gap: 10px;
    align-items: start;
  }

  .paper-topic-action {
    justify-content: flex-start;
  }
}
</style>
