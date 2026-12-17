# 生物医学文献知识服务与智能综述平台

本项目是一个面向科研选题、文献调研与综述撰写的毕业设计。它将 PubMed 检索和本地文献管理串联起来，让使用者能按专题筛选证据、记录排除理由，并从综述中的引文返回对应文献。

## 项目组成

- `frontend/` 使用 Vue 3、Vite、Element Plus、Axios 和 ECharts，提供综合检索、文献工作台、采集看板和演示预检。
- `backend/` 使用 Spring Boot、Java 17、MyBatis-Plus，提供检索、专题、采集和综述接口。
- `collector/` 提供 Python PubMed 采集和 MySQL 入库脚本。存在 PMCID 时提供 PMC 全文入口。
- `database/` 包含 MySQL 8 初始化脚本和增量迁移。`docs/` 保留项目设计资料，以本页的运行说明为准。

## 本地运行

1. 安装 JDK 17、MySQL 8.4、Python 3 和支持当前 Vite 版本的 Node.js。新数据库执行 `database/schema.sql`。已有数据库请先备份，后端启动时会检查并补齐证据工作流所需的字段和表。
2. 从项目根目录安装采集依赖：`python -m pip install -r collector/requirements.txt`。
3. 在后端启动环境设置 `DB_USERNAME`、`DB_PASSWORD`。数据库连接默认使用本机的 `biomed_literature`，可通过 `DB_URL` 覆盖。进入 `backend` 后执行 `.\mvnw.cmd spring-boot:run`。
4. 在另一终端进入 `frontend`，执行 `npm.cmd ci` 和 `npm.cmd run dev`。打开 [首页](http://127.0.0.1:5173/) 或 [演示预检](http://127.0.0.1:5173/readiness)。
5. 采集需要设置 `NCBI_EMAIL`，可选设置 `NCBI_API_KEY`。实际生成综述需要设置 `REVIEW_API_BASE_URL`、`REVIEW_MODEL` 和 `REVIEW_API_KEY`。模型地址须支持 `/chat/completions`。凭据仅保存在本机环境中。

## 交接状态

演示流程：搜索一个主题 → 打开详情核对来源 → 将文献加入专题 → 标记纳入或排除 → 打开专题智能综述 → 点击引文回看文献。采集任务页可查看任务历史和文献访问状态。

- 最近一次验证中前端构建、后端 9 项测试和采集器 2 项测试通过。搜索、详情、专题证据统计和采集统计已在本地 MySQL 验证。仓库提供建表脚本，演示文献可通过采集生成。
- 真实模型尚未配置和验收。当前综述接口提供引文编号校验，生成后的事实仍需人工核对。
- 待完成或验收包括采集失败回传、独立 PMC 补查、跨来源去重、批量证据筛选、返回滚动位置恢复，以及多尺寸浏览器检查。
- 当前按单用户工作台运行，专题、标签和综述使用共享数据库。评分用于解释检索排序，不代表研究质量或临床证据等级。

测试命令：前端 `npm.cmd run build`，后端 `.\mvnw.cmd test`，采集器 `python -m unittest discover -s collector/tests -v`（项目根目录）。
