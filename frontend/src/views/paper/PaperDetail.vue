<template>
  <el-card shadow="never" class="page-card">
    <template #header>
      <div class="card-header">
        <span>文献详情</span>
        <el-button @click="$router.back()">返回</el-button>
      </div>
    </template>

    <div v-loading="loading">
      <el-alert
        v-if="errorMessage"
        class="state-alert"
        type="error"
        :title="errorMessage"
        show-icon
        :closable="false"
      />

      <el-empty v-if="!loading && !paper" description="未找到这篇文献" />

      <template v-if="paper">
        <article class="paper-article-head">
          <p class="source-kicker">{{ sourceLabel(paper.dataSource) }} · {{ accessLabel(paper.accessStatus) }}</p>
          <h1>{{ paper.title || '未命名文献' }}</h1>
          <p v-if="paper.titleZh" class="paper-title-zh">{{ paper.titleZh }}</p>
          <div class="article-meta">
            <span>{{ paper.journal || '期刊未记录' }}</span><span>{{ paper.publishYear || '年份未记录' }}</span><span v-if="paper.pmid">PMID {{ paper.pmid }}</span><span v-if="paper.pmcid">{{ paper.pmcid }}</span><span v-if="paper.doi">DOI {{ paper.doi }}</span><el-tag type="success" effect="plain">价值评分 {{ paper.valueScore ?? '-' }}</el-tag>
          </div>
          <div class="source-actions">
            <el-button v-if="paper.pdfUrl" type="success" @click="openExternal(paper.pdfUrl)">PDF 下载</el-button>
            <el-button v-if="paper.fullTextUrl && paper.fullTextUrl !== paper.pdfUrl" type="primary" plain @click="openExternal(paper.fullTextUrl)">全文链接</el-button>
            <el-button v-if="paper.sourceUrl" @click="openExternal(paper.sourceUrl)">来源记录</el-button>
            <el-button v-if="!paper.pdfUrl && !paper.fullTextUrl && paper.doi" @click="openExternal(`https://doi.org/${paper.doi}`)">通过 DOI 查找</el-button>
            <el-button v-if="!paper.pdfUrl && !paper.fullTextUrl && paper.pmid" @click="openExternal(`https://pubmed.ncbi.nlm.nih.gov/${paper.pmid}/`)">打开 PubMed</el-button>
            <el-button v-if="!paper.pdfUrl && !paper.fullTextUrl" @click="openExternal(`https://pmc.ncbi.nlm.nih.gov/?term=${encodeURIComponent(paper.title || '')}`)">在 PMC 检索</el-button>
          </div>
          <p class="provenance">最近采集/更新：{{ formatDate(paper.collectedAt) }}。{{ paper.pdfUrl || paper.fullTextUrl ? '已发现可访问入口。' : '当前仅保存元数据和摘要，未发现开放全文。' }}</p>
        </article>

        <section class="detail-section abstract-section"><h2>摘要</h2><p>{{ paper.abstractText || '暂无英文摘要' }}</p><details v-if="paper.abstractZh"><summary>查看中文摘要</summary><p>{{ paper.abstractZh }}</p></details></section>

        <section class="detail-section">
          <h3>作者</h3>
          <el-space wrap>
            <el-tag v-for="author in authors" :key="author.id || author.name" type="info">
              {{ author.name || '未知作者' }}
            </el-tag>
            <span v-if="authors.length === 0" class="empty-text">暂无作者信息</span>
          </el-space>
        </section>

        <section class="detail-section">
          <h3>关键词</h3>
          <el-space wrap>
            <el-tag v-for="keyword in keywords" :key="keyword.id || keyword.keyword">
              {{ keyword.keyword || '-' }}
            </el-tag>
            <span v-if="keywords.length === 0" class="empty-text">暂无关键词</span>
          </el-space>
        </section>

        <section class="detail-section">
          <h3>生物医学知识实体</h3>
          <el-space wrap>
            <el-tag v-for="entity in entities" :key="entity.id" type="warning">
              {{ entity.entityType }}：{{ entity.entityName }}
            </el-tag>
            <span v-if="entities.length === 0" class="empty-text">
              暂无疾病、基因、药物或症状索引
            </span>
          </el-space>
        </section>

        <section class="detail-section">
          <div class="section-header">
            <h3>标签</h3>
            <el-button size="small" type="primary" @click="openTagDialog">管理标签</el-button>
          </div>
          <el-space wrap>
            <el-tag
              v-for="tag in tags"
              :key="tag.id || tag.tagName"
              :color="tag.color || undefined"
              effect="dark"
            >
              {{ tag.tagName || '-' }}
            </el-tag>
            <span v-if="tags.length === 0" class="empty-text">暂无标签</span>
          </el-space>
        </section>

        <section class="detail-section">
          <div class="section-header">
            <h3>专题</h3>
            <el-button
              size="small"
              type="primary"
              :loading="topicLoading"
              @click="openTopicDialog"
            >
              管理专题
            </el-button>
          </div>
          <el-space wrap>
            <el-tag
              v-for="topic in paperTopics"
              :key="topic.id || topic.name"
              type="success"
            >
              {{ topic.name || '-' }}
            </el-tag>
            <span v-if="paperTopics.length === 0" class="empty-text">暂无专题</span>
          </el-space>
        </section>

        <section class="detail-section">
          <h3>参考文献</h3>
          <el-empty v-if="references.length === 0" description="暂无参考文献链接" />
          <div v-for="reference in references" :key="reference.id" class="reference-item">
            <div class="reference-title">
              {{ reference.citedTitle || reference.citationText || '未命名参考文献' }}
            </div>
            <div class="reference-meta">
              <span v-if="reference.citedPmid">PMID: {{ reference.citedPmid }}</span>
              <span v-if="reference.citedDoi">DOI: {{ reference.citedDoi }}</span>
            </div>
            <el-space>
              <el-button
                v-if="reference.citedPaperId"
                link
                type="primary"
                @click="goInternalReference(reference.citedPaperId)"
              >
                查看本地文献
              </el-button>
              <el-button
                v-if="reference.citedPmid"
                link
                type="primary"
                @click="openExternal(`https://pubmed.ncbi.nlm.nih.gov/${reference.citedPmid}/`)"
              >
                打开 PubMed
              </el-button>
              <el-button
                v-if="reference.citedDoi"
                link
                type="primary"
                @click="openExternal(`https://doi.org/${reference.citedDoi}`)"
              >
                打开 DOI
              </el-button>
            </el-space>
          </div>
        </section>

        <section v-if="citedBy.length || relatedPapers.length" class="detail-section relation-section">
          <h3>文献联系</h3>
          <div class="relation-grid">
            <div v-if="citedBy.length"><h4>本地引用这篇文献</h4><button v-for="item in citedBy" :key="item.id" type="button" class="relation-link" @click="goInternalReference(item.id)">{{ item.title }}</button></div>
            <div v-if="relatedPapers.length"><h4>同专题文献</h4><button v-for="item in relatedPapers" :key="item.id" type="button" class="relation-link" @click="goInternalReference(item.id)">{{ item.title }}</button></div>
          </div>
        </section>
      </template>
    </div>

    <el-dialog
      v-model="tagDialogVisible"
      title="管理文献标签"
      width="520px"
      destroy-on-close
      @closed="resetTagDialog"
    >
      <el-alert
        v-if="allTags.length === 0"
        class="state-alert"
        type="info"
        title="当前还没有可选标签，请先到标签管理页面新增标签。"
        show-icon
        :closable="false"
      />

      <el-form label-width="90px" @submit.prevent>
        <el-form-item label="当前标签">
          <el-select
            v-model="selectedTagIds"
            multiple
            filterable
            clearable
            collapse-tags
            collapse-tags-tooltip
            placeholder="请选择一个或多个标签"
            style="width: 100%"
          >
            <el-option
              v-for="tag in allTags"
              :key="tag.id"
              :label="tag.name"
              :value="tag.id"
            />
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button :disabled="tagSaving" @click="tagDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="tagSaving" @click="savePaperTags">
          保存
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="topicDialogVisible"
      title="管理文献专题"
      width="520px"
      destroy-on-close
      @closed="resetTopicDialog"
    >
      <el-alert
        v-if="allTopics.length === 0"
        class="state-alert"
        type="info"
        title="当前还没有可选专题，请先到专题管理页面新增专题。"
        show-icon
        :closable="false"
      />

      <el-form label-width="90px" @submit.prevent>
        <el-form-item label="当前专题">
          <el-select
            v-model="selectedTopicIds"
            multiple
            filterable
            clearable
            collapse-tags
            collapse-tags-tooltip
            placeholder="请选择一个或多个专题"
            style="width: 100%"
          >
            <el-option
              v-for="topic in allTopics"
              :key="topic.id"
              :label="topic.name"
              :value="topic.id"
            />
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button :disabled="topicSaving" @click="topicDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="topicSaving" @click="savePaperTopics">
          保存
        </el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

import {
  addPaperTopic,
  addPaperTag,
  getPaperById,
  getPaperTopics,
  getPaperTags,
  getTags,
  getTopics,
  removePaperTopic,
  removePaperTag,
  showRequestError,
} from '../../api/paper'

const route = useRoute()
const router = useRouter()

const paper = ref(null)
const loading = ref(false)
const errorMessage = ref('')
const tagDialogVisible = ref(false)
const tagSaving = ref(false)
const allTags = ref([])
const selectedTagIds = ref([])
const originalTagIds = ref([])
const paperTopics = ref([])
const topicLoading = ref(false)
const topicDialogVisible = ref(false)
const topicSaving = ref(false)
const allTopics = ref([])
const selectedTopicIds = ref([])
const originalTopicIds = ref([])

let active = true

const authors = computed(() => (Array.isArray(paper.value?.authors) ? paper.value.authors : []))
const keywords = computed(() => (Array.isArray(paper.value?.keywords) ? paper.value.keywords : []))
const tags = computed(() => (Array.isArray(paper.value?.tags) ? paper.value.tags : []))
const entities = computed(() => (Array.isArray(paper.value?.entities) ? paper.value.entities : []))
const references = computed(() => (Array.isArray(paper.value?.references) ? paper.value.references : []))
const citedBy = computed(() => (Array.isArray(paper.value?.citedBy) ? paper.value.citedBy : []))
const relatedPapers = computed(() => (Array.isArray(paper.value?.relatedPapers) ? paper.value.relatedPapers : []))

function currentPaperId() {
  return route.params.id
}

async function loadPaperDetail() {
  const id = currentPaperId()
  if (!id) {
    paper.value = null
    errorMessage.value = '缺少文献 id'
    return
  }

  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getPaperById(id)
    if (!active) return
    paper.value = result?.data || null
    if (!paper.value) {
      errorMessage.value = '文献不存在'
      paperTopics.value = []
    } else {
      paperTopics.value = Array.isArray(paper.value.topics) ? paper.value.topics : []
      await loadPaperTopics(id)
    }
  } catch (error) {
    if (!active) return
    paper.value = null
    paperTopics.value = []
    errorMessage.value = error?.message || '文献详情加载失败'
    showRequestError(error, '文献详情加载失败')
  } finally {
    if (active) {
      loading.value = false
    }
  }
}

async function loadPaperTopics(paperId = currentPaperId()) {
  if (!paperId) {
    paperTopics.value = []
    return
  }

  topicLoading.value = true
  try {
    const result = await getPaperTopics(paperId)
    if (!active) return
    paperTopics.value = Array.isArray(result?.data) ? result.data : []
  } catch (error) {
    if (!active) return
    showRequestError(error, '文献专题加载失败')
  } finally {
    if (active) {
      topicLoading.value = false
    }
  }
}

async function openTagDialog() {
  const paperId = currentPaperId()
  if (!paperId) {
    errorMessage.value = '缺少文献 id'
    return
  }

  tagSaving.value = true
  try {
    const [tagResult, paperTagResult] = await Promise.all([
      getTags(),
      getPaperTags(paperId),
    ])
    if (!active) return

    allTags.value = Array.isArray(tagResult?.data) ? tagResult.data : []
    const currentTags = Array.isArray(paperTagResult?.data) ? paperTagResult.data : []
    originalTagIds.value = currentTags.map((tag) => tag.id)
    selectedTagIds.value = [...originalTagIds.value]
    tagDialogVisible.value = true
  } catch (error) {
    showRequestError(error, '文献标签加载失败')
  } finally {
    if (active) {
      tagSaving.value = false
    }
  }
}

async function savePaperTags() {
  if (tagSaving.value) return
  const paperId = currentPaperId()
  if (!paperId) {
    errorMessage.value = '缺少文献 id'
    return
  }

  const selectedSet = new Set(selectedTagIds.value)
  const originalSet = new Set(originalTagIds.value)
  const toAdd = [...selectedSet].filter((tagId) => !originalSet.has(tagId))
  const toRemove = [...originalSet].filter((tagId) => !selectedSet.has(tagId))

  if (toAdd.length === 0 && toRemove.length === 0) {
    ElMessage.info('标签没有变化')
    tagDialogVisible.value = false
    return
  }

  tagSaving.value = true
  try {
    await Promise.all([
      ...toAdd.map((tagId) => addPaperTag(paperId, tagId)),
      ...toRemove.map((tagId) => removePaperTag(paperId, tagId)),
    ])
    if (!active) return
    ElMessage.success('文献标签保存成功')
    tagDialogVisible.value = false
    await loadPaperDetail()
  } catch (error) {
    showRequestError(error, '文献标签保存失败')
  } finally {
    if (active) {
      tagSaving.value = false
    }
  }
}

function resetTagDialog() {
  selectedTagIds.value = []
  originalTagIds.value = []
  allTags.value = []
}

async function openTopicDialog() {
  const paperId = currentPaperId()
  if (!paperId) {
    errorMessage.value = '缺少文献 id'
    return
  }

  topicSaving.value = true
  try {
    const [topicResult, paperTopicResult] = await Promise.all([
      getTopics(),
      getPaperTopics(paperId),
    ])
    if (!active) return

    allTopics.value = Array.isArray(topicResult?.data) ? topicResult.data : []
    const currentTopics = Array.isArray(paperTopicResult?.data) ? paperTopicResult.data : []
    originalTopicIds.value = currentTopics.map((topic) => topic.id)
    selectedTopicIds.value = [...originalTopicIds.value]
    topicDialogVisible.value = true
  } catch (error) {
    showRequestError(error, '文献专题加载失败')
  } finally {
    if (active) {
      topicSaving.value = false
    }
  }
}

async function savePaperTopics() {
  if (topicSaving.value) return
  const paperId = currentPaperId()
  if (!paperId) {
    errorMessage.value = '缺少文献 id'
    return
  }

  const selectedSet = new Set(selectedTopicIds.value)
  const originalSet = new Set(originalTopicIds.value)
  const toAdd = [...selectedSet].filter((topicId) => !originalSet.has(topicId))
  const toRemove = [...originalSet].filter((topicId) => !selectedSet.has(topicId))

  if (toAdd.length === 0 && toRemove.length === 0) {
    ElMessage.info('专题没有变化')
    topicDialogVisible.value = false
    return
  }

  topicSaving.value = true
  try {
    await Promise.all([
      ...toAdd.map((topicId) => addPaperTopic(paperId, topicId)),
      ...toRemove.map((topicId) => removePaperTopic(paperId, topicId)),
    ])
    if (!active) return
    ElMessage.success('文献专题保存成功')
    topicDialogVisible.value = false
    await loadPaperDetail()
  } catch (error) {
    showRequestError(error, '文献专题保存失败')
  } finally {
    if (active) {
      topicSaving.value = false
    }
  }
}

function resetTopicDialog() {
  selectedTopicIds.value = []
  originalTopicIds.value = []
  allTopics.value = []
}

function openExternal(url) {
  if (!url) return
  window.open(url, '_blank', 'noopener,noreferrer')
}

function sourceLabel(value) {
  return value === 'pubmed' ? 'PubMed / PMC' : value || '来源未记录'
}

function accessLabel(value) {
  return ({
    OPEN_FULL_TEXT: '开放全文',
    PUBLISHER_LINK: '出版社全文入口',
    ABSTRACT_ONLY: '仅摘要',
  })[value] || '访问状态未记录'
}

function formatDate(value) {
  return value ? new Date(value).toLocaleString('zh-CN') : '未记录'
}

function goInternalReference(paperId) {
  if (!paperId) return
  router.push({ name: 'paper-detail', params: { id: paperId } })
}

onMounted(loadPaperDetail)

watch(
  () => route.params.id,
  () => {
    loadPaperDetail()
  },
)

onBeforeUnmount(() => {
  active = false
})
</script>

<style scoped>
.page-card {
  border-radius: 12px;
  max-width: 1180px;
  margin: 0 auto;
}

.paper-article-head {
  padding: 14px 4px 24px;
  border-bottom: 1px solid #e2e8f0;
}

.source-kicker {
  margin: 0 0 10px;
  color: #0f766e;
  font-size: 13px;
  font-weight: 800;
  letter-spacing: 0.05em;
}

.paper-article-head h1 {
  max-width: 980px;
  margin: 0;
  color: #0f172a;
  font-size: 30px;
  line-height: 1.3;
}

.paper-title-zh {
  margin: 12px 0 0;
  color: #475569;
  font-size: 18px;
}

.article-meta,
.source-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
}

.article-meta {
  margin: 18px 0;
  color: #64748b;
  font-size: 14px;
}

.provenance {
  margin: 14px 0 0;
  color: #64748b;
  font-size: 13px;
}

.abstract-section h2 {
  margin: 0 0 12px;
  font-size: 22px;
}

.abstract-section p {
  margin: 0;
  color: #334155;
  line-height: 1.9;
}

.abstract-section details {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid #e2e8f0;
}

.abstract-section summary {
  color: #047857;
  cursor: pointer;
  font-weight: 700;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.state-alert {
  margin-bottom: 12px;
}

.detail-section {
  margin-top: 20px;
}

.detail-section h3 {
  margin: 0 0 12px;
  font-size: 16px;
  color: #111827;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.section-header h3 {
  margin: 0;
}

.empty-text {
  color: #909399;
  font-size: 14px;
}

.reference-item {
  padding: 12px 0;
  border-bottom: 1px solid #e5e7eb;
}

.reference-item:last-child {
  border-bottom: none;
}

.reference-title {
  color: #111827;
  line-height: 1.6;
}

.reference-meta {
  display: flex;
  gap: 12px;
  margin: 6px 0;
  color: #6b7280;
  font-size: 13px;
}

.relation-grid { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:16px; }
.relation-grid > div { padding:16px; border:1px solid #e2e8f0; border-radius:12px; background:#f8fafc; }
.relation-grid h4 { margin:0 0 10px; color:#0f3d5e; }
.relation-link { display:block; width:100%; padding:8px 0; border:0; border-bottom:1px solid #e2e8f0; background:transparent; color:#075985; text-align:left; line-height:1.45; cursor:pointer; }
.relation-link:last-child { border-bottom:0; }
@media(max-width:760px){.paper-article-head h1{font-size:24px}.relation-grid{grid-template-columns:1fr}}
</style>
