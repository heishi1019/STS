<template>
  <main class="crawl-page">
    <header class="page-heading">
      <div><p class="eyebrow">TRUSTED COLLECTION</p><h1>采集任务与数据质量</h1><p>数据来自 PubMed，开放全文由 PMC 补充；采集顺序不等于学术价值。</p></div>
      <el-button type="primary" @click="drawerVisible=true">新建采集任务</el-button>
    </header>
    <section class="metric-grid">
      <article><strong>{{ summary.taskCount || 0 }}</strong><span>累计任务</span></article><article><strong>{{ summary.successCount || 0 }}</strong><span>成功写入</span></article><article><strong>{{ summary.failedCount || 0 }}</strong><span>失败记录</span></article><article><strong>{{ openRate }}%</strong><span>全文链接覆盖率</span></article>
    </section>
    <section class="dashboard-grid">
      <div class="panel"><h2>最近 14 日采集趋势</h2><div ref="trendRef" class="chart" /></div>
      <div class="panel"><h2>文献访问状态</h2><div ref="accessRef" class="chart" /></div>
    </section>
    <section class="panel task-panel">
      <div class="panel-heading"><div><h2>任务历史</h2><p>保留每次查询、处理进度和失败原因。</p></div><el-button :loading="loading" @click="load">刷新</el-button></div>
      <el-table :data="tasks" v-loading="loading" stripe>
        <el-table-column prop="id" label="任务" width="76" /><el-table-column prop="queryText" label="检索式" min-width="240" show-overflow-tooltip /><el-table-column prop="dataSource" label="来源" width="110" />
        <el-table-column label="进度" min-width="180"><template #default="{row}"><el-progress :percentage="progress(row)" :status="row.taskStatus==='failed'?'exception':row.taskStatus==='success'?'success':''" /></template></el-table-column>
        <el-table-column prop="successCount" label="成功" width="80" /><el-table-column prop="failedCount" label="失败" width="80" />
        <el-table-column label="状态" width="100"><template #default="{row}"><el-tag :type="statusType(row.taskStatus)">{{ statusLabel(row.taskStatus) }}</el-tag></template></el-table-column>
        <el-table-column label="创建时间" width="180"><template #default="{row}">{{ formatDate(row.createdAt) }}</template></el-table-column>
      </el-table>
    </section>
    <el-drawer v-model="drawerVisible" title="新建 PubMed + PMC 采集任务" size="440px">
      <el-alert title="PubMed 提供权威元数据；存在 PMCID 时自动补充 PMC 开放全文入口。" type="info" show-icon :closable="false" />
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="task-form">
        <el-form-item label="规范检索词" prop="query"><el-autocomplete v-model="form.query" :fetch-suggestions="suggest" value-key="name" clearable placeholder="输入疾病、基因、药物或 MeSH 关键词" style="width:100%" @keyup.enter="submit" /></el-form-item>
        <el-form-item label="最大采集数量" prop="retmax"><el-input-number v-model="form.retmax" :min="1" :max="100" controls-position="right" /></el-form-item>
        <el-form-item><el-button type="primary" :loading="submitting" @click="submit">提交后台任务</el-button></el-form-item>
      </el-form>
    </el-drawer>
  </main>
</template>
<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { createCrawlTask, getCrawlStatistics, getCrawlTasks, getSearchSuggestions } from '../../api/paper'
const tasks=ref([]),statistics=ref({}),loading=ref(false),submitting=ref(false),drawerVisible=ref(false),formRef=ref(),trendRef=ref(),accessRef=ref();let trendChart,accessChart
const form=reactive({query:'',retmax:20}),rules={query:[{required:true,message:'请输入检索词',trigger:'blur'}]}
const summary=computed(()=>statistics.value.summary||{}),openRate=computed(()=>{const rows=statistics.value.accessDistribution||[],total=rows.reduce((s,x)=>s+Number(x.count||0),0),open=rows.filter(x=>x.status!=='ABSTRACT_ONLY').reduce((s,x)=>s+Number(x.count||0),0);return total?Math.round(open/total*100):0})
async function load(){loading.value=true;try{const[t,s]=await Promise.all([getCrawlTasks(),getCrawlStatistics()]);tasks.value=t?.data||[];statistics.value=s?.data||{};await nextTick();draw()}finally{loading.value=false}}
async function suggest(query,callback){if(!query||query.length<2)return callback([]);try{callback((await getSearchSuggestions(query))?.data||[])}catch{callback([])}}
async function submit(){if(!await formRef.value?.validate().catch(()=>false))return;submitting.value=true;try{await createCrawlTask({source:'pubmed_pmc',...form});ElMessage.success('任务已提交，可在历史列表查看进度');drawerVisible.value=false;setTimeout(load,900)}catch(e){ElMessage.error(e.message)}finally{submitting.value=false}}
function draw(){trendChart?.dispose();accessChart?.dispose();trendChart=echarts.init(trendRef.value);accessChart=echarts.init(accessRef.value);const trend=[...(statistics.value.taskTrend||[])].reverse();trendChart.setOption({grid:{left:42,right:16,top:20,bottom:32},tooltip:{trigger:'axis'},xAxis:{type:'category',data:trend.map(x=>x.day)},yAxis:{type:'value'},series:[{type:'line',smooth:true,data:trend.map(x=>x.successCount),areaStyle:{color:'rgba(15,118,110,.13)'},lineStyle:{color:'#0f766e'}}]});accessChart.setOption({tooltip:{trigger:'item'},legend:{bottom:0},series:[{type:'pie',radius:['45%','70%'],data:(statistics.value.accessDistribution||[]).map(x=>({name:accessLabel(x.status),value:x.count})),color:['#10b981','#3b82f6','#cbd5e1']}]})}
function progress(r){return r.totalCount?Math.min(100,Math.round(Number(r.processedCount||0)/Number(r.totalCount)*100)):r.taskStatus==='success'?100:0}function statusLabel(v){return({pending:'等待中',running:'采集中',success:'已完成',failed:'失败',cancelled:'已取消'})[v]||v}function statusType(v){return v==='success'?'success':v==='failed'?'danger':v==='running'?'primary':'info'}function accessLabel(v){return({OPEN_FULL_TEXT:'开放全文',PUBLISHER_LINK:'出版社链接',ABSTRACT_ONLY:'仅摘要'})[v]||v}function formatDate(v){return v?new Date(v).toLocaleString('zh-CN'):'-'}
function resize(){trendChart?.resize();accessChart?.resize()}onMounted(()=>{load();window.addEventListener('resize',resize)});onBeforeUnmount(()=>{window.removeEventListener('resize',resize);trendChart?.dispose();accessChart?.dispose()})
</script>
<style scoped>
.crawl-page{max-width:1240px;margin:0 auto;color:#172033}.page-heading{display:flex;justify-content:space-between;align-items:flex-end;margin-bottom:20px}.eyebrow{margin:0;color:#0f766e;font-size:12px;font-weight:800;letter-spacing:.12em}.page-heading h1{margin:6px 0;font-size:30px}.page-heading p:last-child,.panel-heading p{margin:0;color:#64748b}.metric-grid{display:grid;grid-template-columns:repeat(4,1fr);gap:12px;margin-bottom:14px}.metric-grid article,.panel{background:#fff;border:1px solid #e2e8f0;border-radius:14px}.metric-grid article{padding:18px 20px}.metric-grid strong,.metric-grid span{display:block}.metric-grid strong{font-size:27px;color:#0f3d5e}.metric-grid span{margin-top:4px;color:#64748b}.dashboard-grid{display:grid;grid-template-columns:1.4fr 1fr;gap:14px}.panel{padding:18px}.panel h2{margin:0 0 12px;font-size:17px}.chart{height:240px}.task-panel{margin-top:14px}.panel-heading{display:flex;justify-content:space-between;align-items:flex-start;margin-bottom:12px}.task-form{margin-top:22px}@media(max-width:900px){.metric-grid{grid-template-columns:repeat(2,1fr)}.dashboard-grid{grid-template-columns:1fr}.page-heading{align-items:flex-start;flex-direction:column;gap:14px}}@media(max-width:560px){.metric-grid{grid-template-columns:1fr}}
</style>
