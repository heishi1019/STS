<template>
  <div class="home-page">
    <AppHeader />

    <section class="hero">
      <div class="network-bg"></div>
      <div class="hero-inner">
        <div class="platform-logo">BioMed Literature</div>
        <h1>生物医学文献智能检索平台</h1>
        <p class="hero-intro">
          输入疾病、基因、药物、症状、关键词、PMID 或 DOI，快速定位真实医学文献。
        </p>

        <div class="search-box">
          <el-autocomplete
            v-model="query.q"
            :fetch-suggestions="fetchSuggestions"
            value-key="name"
            size="large"
            clearable
            placeholder="输入关键词，例如 diabetes、TP53、metformin、Alzheimer、PMID 或 DOI"
            @keyup.enter="handleSearch"
          />
          <el-button size="large" type="success" :loading="loading" @click="handleSearch">
            搜索
          </el-button>
        </div>

        <button class="advanced-link" type="button" @click="advancedVisible = !advancedVisible">
          {{ advancedVisible ? '收起高级检索' : '高级检索' }}
        </button>

        <el-collapse-transition>
          <div v-if="advancedVisible" class="advanced-panel">
            <div class="advanced-title">
              <strong>高级检索</strong>
              <span>先输入关键词，再按实体、文献信息或管理信息缩小范围。</span>
            </div>
            <el-form :inline="true" class="advanced-form" @submit.prevent>
              <div class="filter-group">
                <div class="filter-group-title">医学实体</div>
                <el-form-item label="疾病">
                  <el-select v-model="query.diseaseIds" multiple filterable clearable collapse-tags placeholder="全部疾病">
                    <el-option v-for="item in facets.diseases" :key="item.id" :label="item.name" :value="item.id" />
                  </el-select>
                </el-form-item>
                <el-form-item label="基因">
                  <el-select v-model="query.geneIds" multiple filterable clearable collapse-tags placeholder="全部基因">
                    <el-option v-for="item in facets.genes" :key="item.id" :label="item.name" :value="item.id" />
                  </el-select>
                </el-form-item>
                <el-form-item label="药物">
                  <el-select v-model="query.drugIds" multiple filterable clearable collapse-tags placeholder="全部药物">
                    <el-option v-for="item in facets.drugs" :key="item.id" :label="item.name" :value="item.id" />
                  </el-select>
                </el-form-item>
                <el-form-item label="症状">
                  <el-select v-model="query.symptomIds" multiple filterable clearable collapse-tags placeholder="全部症状">
                    <el-option v-for="item in facets.symptoms" :key="item.id" :label="item.name" :value="item.id" />
                  </el-select>
                </el-form-item>
                <el-form-item v-if="advancedMoreVisible" label="关键词">
                  <el-select v-model="query.keywordIds" multiple filterable clearable collapse-tags placeholder="全部关键词">
                    <el-option v-for="item in facets.keywords" :key="item.id" :label="item.name" :value="item.id" />
                  </el-select>
                </el-form-item>
              </div>

              <div class="filter-group">
                <div class="filter-group-title">文献信息</div>
                <el-form-item label="期刊">
                  <el-select
                    v-model="query.journal"
                    clearable
                    filterable
                    placeholder="全部期刊"
                    popper-class="journal-select-dropdown"
                  >
                    <el-option v-for="item in facets.journals" :key="item" :label="item" :value="item">
                      <span class="journal-option-text" :title="item">{{ item }}</span>
                    </el-option>
                  </el-select>
                </el-form-item>
                <el-form-item label="年份">
                  <el-input-number v-model="query.yearFrom" :min="1500" :max="2100" placeholder="开始" />
                  <span class="range-text">至</span>
                  <el-input-number v-model="query.yearTo" :min="1500" :max="2100" placeholder="结束" />
                </el-form-item>
                <el-form-item>
                  <el-checkbox v-model="query.hasPdf">仅看有 PDF</el-checkbox>
                </el-form-item>
              </div>

              <div v-if="advancedMoreVisible" class="filter-group">
                <div class="filter-group-title">管理信息</div>
                <el-form-item label="专题">
                  <el-select v-model="query.topicId" clearable filterable placeholder="全部专题">
                    <el-option v-for="item in facets.topics" :key="item.id" :label="item.name" :value="item.id" />
                  </el-select>
                </el-form-item>
                <el-form-item label="标签">
                  <el-select v-model="query.tagId" clearable filterable placeholder="全部标签">
                    <el-option v-for="item in facets.tags" :key="item.id" :label="item.name" :value="item.id" />
                  </el-select>
                </el-form-item>
              </div>

              <div class="filter-actions">
                <el-button type="success" :loading="loading" @click="handleSearch">筛选文献</el-button>
                <el-button :disabled="loading" @click="resetQuery">重置条件</el-button>
                <el-button link type="primary" @click="advancedMoreVisible = !advancedMoreVisible">
                  {{ advancedMoreVisible ? '收起更多条件' : '更多条件' }}
                </el-button>
              </div>
            </el-form>
          </div>
        </el-collapse-transition>
      </div>
    </section>

    <section class="quick-entry">
      <button class="entry-card" type="button" @click="scrollToGuide">
        <span class="entry-icon icon-guide" aria-hidden="true">?</span>
        <h3>可信来源</h3>
        <p>使用 PubMed 权威元数据，并由 PMC 补充开放全文入口。</p>
      </button>
      <button class="entry-card" type="button" @click="advancedVisible = true">
        <span class="entry-icon icon-search" aria-hidden="true"></span>
        <h3>透明评分</h3>
        <p>按相关性、时效、完整度、开放获取和引用信息解释价值。</p>
      </button>
      <RouterLink class="entry-card" to="/literature">
        <span class="entry-icon icon-download" aria-hidden="true"></span>
        <h3>证据筛选</h3>
        <p>围绕专题完成待筛选、纳入、排除和引用状态管理。</p>
      </RouterLink>
      <RouterLink class="entry-card" to="/literature">
        <span class="entry-icon icon-workbench" aria-hidden="true"></span>
        <h3>可追溯综述</h3>
        <p>基于已纳入证据生成带引文编号的智能综述。</p>
      </RouterLink>
    </section>

    <main class="content-wrap">
      <el-alert
        v-if="errorMessage"
        class="state-alert"
        type="error"
        :title="errorMessage"
        show-icon
        :closable="false"
      />

      <section v-if="hasSearched" ref="resultsSectionRef" class="results-section">
        <div class="section-heading">
          <div>
            <h2>找到的文献</h2>
            <p>共 {{ pageInfo.total }} 篇文献 · 第 {{ pageInfo.page }} 页。结果默认精简展示，详情页提供完整信息。</p>
          </div>
          <div class="result-tools">
            <span>排序</span>
            <el-select v-model="query.sort" style="width: 150px" @change="handleSearch">
              <el-option label="综合价值" value="score" />
              <el-option label="最新采集" value="latest" />
            </el-select>
            <RouterLink to="/literature">进入文献工作台</RouterLink>
          </div>
        </div>

        <div v-if="activeFilters.length" class="active-filters" aria-label="已启用的筛选条件">
          <span class="active-filters-label">当前筛选</span>
          <el-tag
            v-for="filter in activeFilters"
            :key="filter.key"
            closable
            effect="plain"
            @close="clearFilter(filter.key)"
          >
            {{ filter.label }}
          </el-tag>
          <el-button link type="primary" @click="resetQuery">清除全部</el-button>
        </div>

        <div v-loading="loading" class="result-list">
          <el-empty
            v-if="!loading && papers.length === 0"
            description="暂无匹配文献，请尝试更换关键词或减少筛选条件"
          />

          <article v-for="paper in papers" :key="paper.id" class="paper-card">
            <h3 @click="goDetail(paper)">{{ paper.title || '未命名文献' }}</h3>
            <p v-if="paper.titleZh" class="title-zh">{{ paper.titleZh }}</p>
            <p v-if="authorLabel(paper)" class="paper-authors">{{ authorLabel(paper) }}</p>
            <p class="abstract">{{ paper.abstractText || '暂无英文摘要' }}</p>
            <details v-if="paper.abstractZh" class="translation-details">
              <summary>查看中文摘要</summary>
              <p class="abstract abstract-zh">{{ paper.abstractZh }}</p>
            </details>

            <div class="paper-meta">
              <span>{{ paper.journal || '未知期刊' }}</span>
              <span>{{ paper.publishYear || '-' }}</span>
              <span v-if="paper.pmid">PMID: {{ paper.pmid }}</span>
              <span v-if="paper.doi">DOI: {{ paper.doi }}</span>
              <el-popover placement="top" :width="300" trigger="hover">
                <template #reference><el-tag type="success" effect="plain">价值评分 {{ paper.valueScore ?? '-' }}</el-tag></template>
                <div class="score-breakdown"><strong>透明评分组成</strong><span>相关性 {{ paper.relevanceScore ?? 0 }}/30</span><span>时效性 {{ paper.recencyScore ?? 0 }}/20</span><span>资料完整度 {{ paper.completenessScore ?? 0 }}/20</span><span>开放获取 {{ paper.accessScore ?? 0 }}/20</span><span>引用信息 {{ paper.relationshipScore ?? 0 }}/10</span><small>不使用虚构影响因子或引用次数。</small></div>
              </el-popover>
            </div>

            <el-space wrap class="tag-line">
              <el-tag v-for="entity in displayEntities(paper)" :key="`entity-${entity.id}`" type="warning">
                {{ entity.entityType }}：{{ entity.entityName }}
              </el-tag>
              <el-tag v-for="topic in displayTopics(paper)" :key="`topic-${topic.id}`" type="success" effect="plain">
                {{ topic.name }}
              </el-tag>
              <el-tag v-for="tag in displayTags(paper)" :key="`tag-${tag.id}`" effect="plain">
                {{ tag.tagName }}
              </el-tag>
            </el-space>

            <div class="paper-actions">
              <el-button link type="primary" @click="goDetail(paper)">查看详情</el-button>
              <el-button v-if="paper.pdfUrl" link type="success" @click="openExternal(paper.pdfUrl)">PDF 下载</el-button>
              <el-button v-if="paper.fullTextUrl && paper.fullTextUrl !== paper.pdfUrl" link type="info" @click="openExternal(paper.fullTextUrl)">全文链接</el-button>
              <el-dropdown v-if="!paper.pdfUrl && !paper.fullTextUrl" trigger="click">
                <el-button link type="info">查找来源</el-button>
                <template #dropdown><el-dropdown-menu><el-dropdown-item v-if="paper.doi" @click="openExternal(`https://doi.org/${paper.doi}`)">通过 DOI 查找</el-dropdown-item><el-dropdown-item v-if="paper.pmid" @click="openExternal(`https://pubmed.ncbi.nlm.nih.gov/${paper.pmid}/`)">打开 PubMed</el-dropdown-item><el-dropdown-item @click="openExternal(`https://pmc.ncbi.nlm.nih.gov/?term=${encodeURIComponent(paper.title || '')}`)">在 PMC 检索</el-dropdown-item></el-dropdown-menu></template>
              </el-dropdown>
              <span class="access-label">{{ accessLabel(paper) }}</span>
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
      </section>

      <section v-if="!hasSearched" class="home-panels home-panels-welcome">
        <div class="panel">
          <h2>开始一次有效检索</h2>
          <p class="welcome-copy">从疾病、基因、药物、症状、PMID 或 DOI 开始。搜索后可以继续使用高级条件缩小范围。</p>
          <div class="welcome-hints">
            <span>输入关键词</span>
            <span>按 Enter 搜索</span>
            <span>查看详情和全文</span>
          </div>
        </div>

        <div class="panel">
          <h2>平台更新</h2>
          <div class="update-item">
            <a>综合搜索页面升级为系统首页</a>
            <p>支持疾病、基因、药物、症状、关键词和专题联合筛选。</p>
          </div>
          <div class="update-item">
            <a>文献工作台合并文献和专题管理</a>
            <p>后续可以在一个页面完成专题组织、文献筛选和关联管理。</p>
          </div>
          <div class="update-item">
            <a>可追溯智能综述</a>
            <p>在专题中纳入证据后生成带文献编号的综述，点击引文可回到来源文献。</p>
          </div>
        </div>
      </section>

      <section id="guide" class="guide-section">
        <h2>平台资源</h2>
        <div class="guide-grid">
          <div>
            <h3>数据来源</h3>
            <p>PubMed 提供权威元数据，PMC 补充可公开访问的全文入口；不采集来源不明的全文。</p>
          </div>
          <div>
            <h3>知识索引</h3>
            <p>通过疾病、基因、药物、症状、关键词等实体建立文献索引。</p>
          </div>
          <div>
            <h3>免责声明</h3>
            <p>本系统用于毕业设计和科研辅助，不替代医学诊断、治疗或正式临床决策。</p>
          </div>
        </div>
      </section>
    </main>

    <footer class="site-footer">
      <span>NCBI 文献资源</span>
      <span>PubMed</span>
      <span>PMC</span>
      <span>Europe PMC</span>
      <span>Semantic Scholar</span>
    </footer>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

import { getSearchFacets, getSearchSuggestions, searchPapers, showRequestError } from '../../api/paper'
import AppHeader from '../../components/AppHeader.vue'

const router = useRouter()

const loading = ref(false)
const advancedVisible = ref(false)
const advancedMoreVisible = ref(false)
const hasSearched = ref(false)
const errorMessage = ref('')
const papers = ref([])
const resultsSectionRef = ref(null)
const facets = reactive({
  diseases: [],
  genes: [],
  drugs: [],
  symptoms: [],
  keywords: [],
  tags: [],
  topics: [],
  journals: [],
  years: [],
})
const query = reactive({
  q: '',
  diseaseIds: [],
  geneIds: [],
  drugIds: [],
  symptomIds: [],
  keywordIds: [],
  tagId: null,
  topicId: null,
  journal: '',
  yearFrom: null,
  yearTo: null,
  hasPdf: false,
  sort: 'score',
})
const pageInfo = reactive({
  page: 1,
  size: 10,
  total: 0,
  pages: 0,
})

let active = true
let requestSeq = 0

const activeFilters = computed(() => {
  const filters = []
  if (cleanText(query.q)) filters.push({ key: 'q', label: `关键词：${query.q}` })
  if (query.journal) filters.push({ key: 'journal', label: `期刊：${query.journal}` })
  if (query.yearFrom || query.yearTo) {
    filters.push({
      key: 'year',
      label: `年份：${query.yearFrom || '不限'}–${query.yearTo || '不限'}`,
    })
  }
  if (query.hasPdf) filters.push({ key: 'hasPdf', label: '仅 PDF' })
  if (query.tagId) filters.push({ key: 'tagId', label: '已选标签' })
  if (query.topicId) filters.push({ key: 'topicId', label: '已选专题' })

  const addEntityFilters = (field, label, items) => {
    query[field].forEach((id) => {
      const item = items.find((entry) => entry.id === id)
      filters.push({ key: `${field}:${id}`, label: `${label}：${item?.name || id}` })
    })
  }
  addEntityFilters('diseaseIds', '疾病', facets.diseases)
  addEntityFilters('geneIds', '基因', facets.genes)
  addEntityFilters('drugIds', '药物', facets.drugs)
  addEntityFilters('symptomIds', '症状', facets.symptoms)
  addEntityFilters('keywordIds', '关键词', facets.keywords)
  return filters
})

function cleanText(value) {
  const text = String(value || '').trim()
  return text || undefined
}

function buildParams() {
  return {
    page: pageInfo.page,
    size: pageInfo.size,
    q: cleanText(query.q),
    diseaseIds: query.diseaseIds,
    geneIds: query.geneIds,
    drugIds: query.drugIds,
    symptomIds: query.symptomIds,
    keywordIds: query.keywordIds,
    tagId: query.tagId || undefined,
    topicId: query.topicId || undefined,
    journal: cleanText(query.journal),
    yearFrom: query.yearFrom || undefined,
    yearTo: query.yearTo || undefined,
    hasPdf: query.hasPdf ? true : undefined,
    sort: query.sort,
  }
}

async function loadFacets() {
  try {
    const result = await getSearchFacets()
    if (!active) return
    const data = result?.data || {}
    facets.diseases = Array.isArray(data.diseases) ? data.diseases : []
    facets.genes = Array.isArray(data.genes) ? data.genes : []
    facets.drugs = Array.isArray(data.drugs) ? data.drugs : []
    facets.symptoms = Array.isArray(data.symptoms) ? data.symptoms : []
    facets.keywords = Array.isArray(data.keywords) ? data.keywords : []
    facets.tags = Array.isArray(data.tags) ? data.tags : []
    facets.topics = Array.isArray(data.topics) ? data.topics : []
    facets.journals = Array.isArray(data.journals) ? data.journals : []
    facets.years = Array.isArray(data.years) ? data.years : []
  } catch (error) {
    if (!active) return
    showRequestError(error, '筛选项加载失败')
  }
}

async function loadPapers(shouldScroll = false) {
  if (loading.value) return
  const seq = ++requestSeq
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await searchPapers(buildParams())
    if (!active || seq !== requestSeq) return
    const pageData = result?.data || {}
    papers.value = Array.isArray(pageData.records) ? pageData.records : []
    pageInfo.total = Number(pageData.total || 0)
    pageInfo.pages = Number(pageData.pages || 0)
    pageInfo.page = Number(pageData.current || pageInfo.page)
    pageInfo.size = Number(pageData.size || pageInfo.size)
    if (shouldScroll) {
      await nextTick()
      scrollToResults()
    }
  } catch (error) {
    if (!active || seq !== requestSeq) return
    errorMessage.value = error?.message || '综合搜索失败'
    showRequestError(error, '综合搜索失败')
    if (shouldScroll) {
      await nextTick()
      scrollToResults()
    }
  } finally {
    if (active && seq === requestSeq) {
      loading.value = false
    }
  }
}

function handleSearch() {
  hasSearched.value = true
  pageInfo.page = 1
  loadPapers(true)
}

async function fetchSuggestions(text, callback) {
  if (!text || text.trim().length < 2) return callback([])
  try { callback((await getSearchSuggestions(text.trim()))?.data || []) } catch { callback([]) }
}

function resetQuery() {
  query.q = ''
  query.diseaseIds = []
  query.geneIds = []
  query.drugIds = []
  query.symptomIds = []
  query.keywordIds = []
  query.tagId = null
  query.topicId = null
  query.journal = ''
  query.yearFrom = null
  query.yearTo = null
  query.hasPdf = false
  query.sort = 'score'
  advancedMoreVisible.value = false
  pageInfo.page = 1
  if (hasSearched.value) {
    loadPapers(true)
  } else {
    papers.value = []
    pageInfo.total = 0
  }
}

function clearFilter(key) {
  if (key === 'q') query.q = ''
  if (key === 'journal') query.journal = ''
  if (key === 'year') {
    query.yearFrom = null
    query.yearTo = null
  }
  if (key === 'hasPdf') query.hasPdf = false
  if (key === 'tagId') query.tagId = null
  if (key === 'topicId') query.topicId = null
  const [field, id] = key.split(':')
  if (id && Array.isArray(query[field])) {
    query[field] = query[field].filter((value) => String(value) !== id)
  }
  pageInfo.page = 1
  loadPapers(true)
}

function handlePageChange(page) {
  pageInfo.page = page
  loadPapers(true)
}

function handleSizeChange(size) {
  pageInfo.size = size
  pageInfo.page = 1
  loadPapers(true)
}

function goDetail(paper) {
  if (!paper?.id) return
  sessionStorage.setItem('search-page-state', JSON.stringify({ query: { ...query }, page: pageInfo.page, size: pageInfo.size, hasSearched: hasSearched.value }))
  router.push({ name: 'paper-detail', params: { id: paper.id } })
}

function openExternal(url) {
  if (!url) return
  window.open(url, '_blank', 'noopener,noreferrer')
}

function accessLabel(paper) {
  if (paper.pdfUrl) return '开放全文'
  if (paper.fullTextUrl) return '出版社链接'
  return '仅摘要'
}

function displayEntities(paper) {
  if (!Array.isArray(paper?.entities)) return []
  return paper.entities.filter((entity) => entity.entityType !== 'KEYWORD').slice(0, 2)
}

function displayTopics(paper) {
  return Array.isArray(paper?.topics) ? paper.topics.slice(0, 1) : []
}

function displayTags(paper) {
  if (!Array.isArray(paper?.tags)) return []
  // PDF availability is already represented by the PDF 下载 action below;
  // hide the legacy status tag so the same information is not shown twice.
  return paper.tags
    .filter((tag) => !['有 PDF', '有PDF'].includes(String(tag?.tagName || '').trim()))
    .slice(0, 2)
}

function authorLabel(paper) {
  if (!Array.isArray(paper?.authors)) return ''
  const names = paper.authors.map((author) => author?.name).filter(Boolean)
  if (!names.length) return ''
  return `${names.slice(0, 3).join(', ')}${names.length > 3 ? ', et al.' : ''}`
}

function scrollToGuide() {
  document.getElementById('guide')?.scrollIntoView({ behavior: 'smooth' })
}

function scrollToResults() {
  resultsSectionRef.value?.scrollIntoView({
    behavior: 'smooth',
    block: 'start',
  })
}

onMounted(() => {
  loadFacets()
  try {
    const saved = JSON.parse(sessionStorage.getItem('search-page-state') || 'null')
    if (saved?.hasSearched) {
      Object.assign(query, saved.query || {})
      pageInfo.page = Number(saved.page || 1)
      pageInfo.size = Number(saved.size || 10)
      hasSearched.value = true
      loadPapers(false)
    }
  } catch { sessionStorage.removeItem('search-page-state') }
})

onBeforeUnmount(() => {
  active = false
  requestSeq += 1
})
</script>

<style scoped>
.home-page {
  min-height: 100vh;
  background: #ffffff;
  color: #111827;
}

.site-header {
  height: 72px;
  max-width: 1250px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  color: inherit;
  text-decoration: none;
}

.brand-mark {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  background: #0f766e;
  color: #ffffff;
  font-weight: 800;
  font-size: 20px;
}

.brand-title {
  font-weight: 800;
  color: #0f172a;
}

.brand-subtitle {
  margin-top: 3px;
  font-size: 12px;
  color: #64748b;
}

.top-links {
  display: flex;
  gap: 24px;
}

.top-links a {
  color: #334155;
  font-weight: 700;
  text-decoration: none;
}

.top-links a:hover {
  color: #047857;
}

.hero {
  position: relative;
  overflow: hidden;
  background: linear-gradient(145deg, #12365c, #075985 55%, #0f766e);
  color: #ffffff;
}

.network-bg {
  position: absolute;
  inset: 0;
  opacity: 0.24;
  background-image:
    radial-gradient(circle at 12% 18%, rgba(255,255,255,0.55) 0 14px, transparent 15px),
    radial-gradient(circle at 46% 8%, rgba(255,255,255,0.4) 0 18px, transparent 19px),
    radial-gradient(circle at 70% 38%, rgba(255,255,255,0.35) 0 21px, transparent 22px),
    radial-gradient(circle at 84% 72%, rgba(255,255,255,0.28) 0 28px, transparent 29px),
    linear-gradient(35deg, transparent 0 48%, rgba(255,255,255,0.18) 49% 50%, transparent 51%),
    linear-gradient(145deg, transparent 0 58%, rgba(255,255,255,0.16) 59% 60%, transparent 61%);
}

.hero-inner {
  position: relative;
  max-width: 1250px;
  margin: 0 auto;
  padding: 76px 28px 88px;
}

.platform-logo {
  font-size: 42px;
  font-weight: 900;
  letter-spacing: -0.04em;
}

.hero h1 {
  margin: 18px 0 10px;
  font-size: 32px;
}

.hero-intro {
  max-width: 780px;
  margin: 0 0 26px;
  line-height: 1.8;
  color: #dbeafe;
}

.search-box {
  display: flex;
  align-items: stretch;
  max-width: 960px;
  height: 74px;
  gap: 0;
  overflow: hidden;
  border: 2px solid #dbeafe;
  border-radius: 4px;
  background: #ffffff;
  box-shadow: 0 20px 45px rgba(15, 23, 42, 0.22);
}

.search-box :deep(.el-input) {
  flex: 1;
  min-width: 0;
  height: 100%;
}

.search-box :deep(.el-input__wrapper) {
  height: 100%;
  border-radius: 0;
  padding: 0 26px;
  box-shadow: none;
}

.search-box :deep(.el-input__inner) {
  height: 100%;
  font-size: 18px;
}

.search-box .el-button {
  width: 145px;
  height: 100%;
  border: none;
  border-radius: 0;
  font-size: 18px;
  font-weight: 800;
}

.advanced-link {
  margin-top: 12px;
  border: none;
  background: transparent;
  color: #ffffff;
  font-weight: 700;
  cursor: pointer;
  padding: 0;
}

.advanced-panel {
  max-width: 1050px;
  margin-top: 18px;
  padding: 18px 18px 14px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.96);
  color: #111827;
}

.advanced-title {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 14px;
  padding-bottom: 12px;
  border-bottom: 1px solid #e5e7eb;
}

.advanced-title strong {
  color: #0f172a;
  font-size: 16px;
}

.advanced-title span {
  color: #64748b;
  font-size: 13px;
}

.advanced-form :deep(.el-select) {
  width: 210px;
}

:global(.journal-select-dropdown) {
  max-width: 420px;
}

:global(.journal-select-dropdown .el-select-dropdown__item) {
  max-width: 420px;
}

:global(.journal-option-text) {
  display: block;
  max-width: 360px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.filter-group {
  margin-bottom: 12px;
  padding: 12px 12px 0;
  border-radius: 10px;
  background: #f8fafc;
}

.filter-group-title {
  margin-bottom: 10px;
  color: #075985;
  font-size: 13px;
  font-weight: 800;
}

.filter-actions {
  padding: 4px 12px 0;
  display: flex;
  align-items: center;
  gap: 8px;
}

.range-text {
  margin: 0 8px;
  color: #64748b;
}

.quick-entry {
  max-width: 1120px;
  margin: 34px auto;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
  padding: 0 20px;
}

.entry-card {
  min-width: 0;
  border: 1px solid #e5e7eb;
  border-radius: 18px;
  padding: 22px 18px;
  background: #ffffff;
  text-align: center;
  text-decoration: none;
  color: inherit;
  cursor: pointer;
  transition: all 0.2s ease;
}

.entry-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 18px 40px rgba(15, 23, 42, 0.12);
}

.entry-icon {
  width: 64px;
  height: 64px;
  margin: 0 auto 14px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: #eff6ff;
  color: #075985;
  border: 1px solid #dbeafe;
  position: relative;
}

.entry-icon::before,
.entry-icon::after {
  content: "";
  position: absolute;
  box-sizing: border-box;
}

.icon-guide {
  font-size: 34px;
  font-weight: 600;
  line-height: 1;
}

.icon-search::before {
  width: 25px;
  height: 25px;
  border: 3px solid #075985;
  border-radius: 50%;
  left: 50%;
  top: 50%;
  transform: translate(-60%, -60%);
}

.icon-search::after {
  width: 13px;
  height: 3px;
  border-radius: 999px;
  background: #075985;
  transform: rotate(45deg);
  left: 38px;
  top: 40px;
  transform-origin: left center;
}

.icon-download::before {
  width: 3px;
  height: 26px;
  border-radius: 999px;
  background: #075985;
  top: 15px;
}

.icon-download::after {
  width: 18px;
  height: 18px;
  border-right: 3px solid #075985;
  border-bottom: 3px solid #075985;
  transform: rotate(45deg);
  top: 27px;
}

.icon-workbench::before {
  width: 28px;
  height: 34px;
  border: 3px solid #075985;
  border-radius: 4px;
  top: 15px;
}

.icon-workbench::after {
  width: 16px;
  height: 3px;
  border-radius: 999px;
  background: #075985;
  top: 25px;
  box-shadow: 0 8px 0 #075985, 0 16px 0 #075985;
}

.entry-card h3 {
  min-height: 26px;
  margin: 0 0 8px;
  overflow: hidden;
  color: #0f172a;
  font-size: 18px;
  line-height: 26px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.entry-card p {
  margin: 0;
  color: #64748b;
  font-size: 14px;
  line-height: 1.5;
}

.content-wrap {
  max-width: 1250px;
  margin: 0 auto;
  padding: 0 28px 48px;
}

.state-alert {
  margin-bottom: 16px;
}

.section-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  border-top: 1px solid #cbd5e1;
  padding-top: 28px;
  margin-bottom: 18px;
}

.section-heading h2 {
  margin: 0 0 8px;
  font-size: 26px;
}

.section-heading p {
  margin: 0;
  color: #64748b;
}

.section-heading a {
  color: #0369a1;
  font-weight: 700;
  text-decoration: none;
}

.result-list {
  min-height: 160px;
}

.active-filters {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin: 16px 0 4px;
  padding: 10px 12px;
  border: 1px solid #dbeafe;
  border-radius: 10px;
  background: #f8fbff;
}

.active-filters-label {
  color: #475569;
  font-size: 13px;
  font-weight: 700;
}

.paper-card {
  padding: 18px 0;
  border-bottom: 1px solid #e5e7eb;
}

.paper-card h3 {
  margin: 0 0 6px;
  color: #0065a8;
  cursor: pointer;
  font-size: 19px;
}

.paper-card h3:hover {
  text-decoration: underline;
}

.title-zh {
  margin: 0 0 8px;
  color: #374151;
  font-weight: 700;
}

.abstract {
  margin: 6px 0;
  color: #334155;
  line-height: 1.7;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.paper-authors {
  margin: 0 0 4px;
  color: #475569;
  font-size: 14px;
}

.abstract-zh {
  color: #64748b;
}

.translation-details {
  margin-top: 8px;
  color: #0369a1;
  font-size: 14px;
}

.translation-details summary {
  cursor: pointer;
  font-weight: 700;
}

.paper-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 10px;
  color: #37613b;
  font-size: 14px;
}

.tag-line {
  margin-top: 12px;
}

.paper-actions {
  display: flex;
  gap: 8px;
  margin-top: 10px;
}

.pagination-row {
  display: flex;
  justify-content: center;
  min-width: 0;
  overflow-x: auto;
  margin-top: 18px;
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

.home-panels {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 36px;
  margin-top: 56px;
  padding-top: 34px;
  border-top: 1px solid #cbd5e1;
}

.home-panels-welcome {
  margin-top: 42px;
}

.welcome-copy {
  max-width: 520px;
  margin: 0;
  color: #475569;
  line-height: 1.7;
}

.welcome-hints {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 18px;
}

.welcome-hints span {
  padding: 6px 10px;
  border-radius: 999px;
  background: #ecfdf5;
  color: #047857;
  font-size: 13px;
}

.panel {
  padding: 0 28px;
}

.panel + .panel {
  border-left: 1px solid #94a3b8;
}

.panel h2 {
  margin: 0 0 20px;
}

.compact-paper,
.update-item {
  margin-bottom: 18px;
  cursor: pointer;
}

.compact-paper a,
.update-item a {
  color: #0065a8;
  font-size: 16px;
  font-weight: 700;
}

.compact-paper p,
.update-item p {
  margin: 5px 0 0;
  color: #475569;
  line-height: 1.6;
}

.guide-section {
  margin-top: 48px;
  padding: 28px;
  border-radius: 18px;
  background: #f8fafc;
}

.guide-section h2 {
  margin: 0 0 18px;
}

.guide-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px;
}

.guide-grid h3 {
  margin: 0 0 8px;
}

.guide-grid p {
  margin: 0;
  color: #64748b;
  line-height: 1.7;
}

.site-footer {
  min-height: 76px;
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 28px;
  background: #e5e7eb;
  color: #0f172a;
}

.result-tools { display:flex; align-items:center; gap:10px; color:#64748b; font-size:13px; }
.score-breakdown { display:grid; gap:6px; color:#475569; }
.score-breakdown strong { color:#0f172a; margin-bottom:3px; }
.score-breakdown small { margin-top:4px; color:#64748b; }
.access-label { color:#64748b; font-size:13px; }

@media (max-width: 760px) {
  .result-tools { width:100%; flex-wrap:wrap; }
}

@media (max-width: 900px) {
  .site-header,
  .top-links,
  .section-heading {
    flex-direction: column;
    align-items: flex-start;
  }

  .site-header {
    height: auto;
    gap: 12px;
    padding: 18px 28px;
  }

  .search-box {
    width: 100%;
    height: 62px;
  }

  .search-box :deep(.el-input) {
    min-width: 0;
  }

  .search-box .el-button {
    width: 120px;
    min-width: 120px;
  }

  .filter-actions {
    flex-wrap: wrap;
  }

  .quick-entry {
    gap: 14px;
    padding: 0 16px;
  }

  .home-panels,
  .guide-grid {
    grid-template-columns: 1fr;
  }

  .panel + .panel {
    border-left: none;
    border-top: 1px solid #cbd5e1;
    padding-top: 24px;
  }
}

@media (max-width: 560px) {
  .search-box {
    height: auto;
    flex-direction: column;
  }

  .search-box :deep(.el-input),
  .search-box .el-button {
    width: 100%;
    min-width: 0;
    min-height: 58px;
  }

  .quick-entry {
    grid-template-columns: 1fr;
  }
}
</style>
