<template>
  <div class="app-runtime-page">
    <!-- 应用身份条：运行态属于“这个应用”，而不是平台级公共页面 -->
    <section class="art-card ar-identity">
      <div class="ari-left">
        <div class="ari-title">
          <h2>{{ app?.name || '应用运行态' }}</h2>
          <el-tag size="small" effect="plain" type="info">{{ app?.category || '未分类' }}</el-tag>
          <el-tag size="small" :type="app?.status === '已发布' ? 'success' : 'warning'">
            {{ app?.version }} · {{ app?.status }}
          </el-tag>
        </div>
        <div class="ari-sub">{{ app?.scenario || app?.desc }}</div>
        <div class="ari-meta">
          <span>负责人 {{ app?.owner || '—' }}</span>
          <span>访问权限 {{ app?.permission || '—' }}</span>
          <span>绑定模型 {{ app?.boundModel || '—' }}</span>
          <span>数据源 {{ selectedDataset?.name || '—' }}</span>
        </div>
      </div>
      <div class="ari-right">
        <!-- <el-button size="small" class="btn-outline-primary" @click="openResultPage">查看完整结果页</el-button> -->
        <el-button size="small" @click="openConfig">配置该应用</el-button>
      </div>
    </section>

    <!-- 操作向导：把应用配置好的「表单页 → 步骤页 → 结果页」串成一条引导链（招标 7.2.2.3.2） -->
    <section v-if="app" class="art-card ar-wizard-card">
      <PageFlowBar :items="wizardItems" :active="wizardActive" :reachable="wizardReachable" @select="onWizardSelect" />
      <div class="ar-guide">
        <el-tag size="small" effect="plain" class="arg-tag">{{ currentStage.pageLabel }}</el-tag>
        <span class="arg-text">{{ currentStage.desc }}</span>
        <span class="arg-step">第 {{ currentPos }} / {{ visibleStages.length }} 步</span>
      </div>
    </section>

    <section v-if="!app" class="h-panel">
      <div class="h-panel-body ar-empty">该应用不存在或已下架，请回到智慧应用重新进入。</div>
    </section>

    <section v-else-if="app.status === '已停用'" class="h-panel">
      <div class="h-panel-body ar-empty">
        该应用已停用，当前不可访问。如需继续使用，请在「应用与页面配置」中启用后重试。
      </div>
    </section>

    <!-- 业务引导步骤：每一步展示该步骤配置的表单字段与口径预估；最后一步提交后原位展示执行进度 -->
    <div v-else-if="currentStage.kind === 'step'">
      <section v-if="jobRunning" class="h-panel">
        <div class="h-panel-header">
          <h3 class="h-panel-title">{{ isRdReportApp || isPageFlowApp ? '正在执行数据编排' : '正在执行分析并生成结果页' }}</h3>
          <span v-if="isRdReportApp || isPageFlowApp" class="ar-hint">{{ jobNo }} · {{ reportRuns.length }} 条编排</span>
          <span v-else class="ar-hint">{{ jobNo }} · 扫描 {{ estimatedRows }} · {{ selectedDataset?.partitions ?? '-' }}
            分区</span>
        </div>
        <div class="h-panel-body">
          <RdFlowProgress v-if="isRdReportApp || isPageFlowApp" :runs="reportRuns" :progress="jobProgress"
            :logs="jobLogs" :title="isPageFlowApp ? '页面编排流程执行' : undefined"
            :subtitle="isPageFlowApp ? '查询数据源 → 复杂规则计算 → 写入分析结果表，完成后自动加载分析结果' : undefined"
            :hint="isPageFlowApp ? '编排完成后结果页将自动加载页面编排流程产出的分析结果。' : undefined" />
          <template v-else>
            <el-progress :percentage="jobProgress" :stroke-width="10" color="#36B4BD" />
            <div class="ar-console">
              <div v-for="(line, idx) in jobLogs" :key="idx">{{ line }}</div>
            </div>
            <div class="ar-step-ctx" style="margin-top: 10px;">系统正自动调用结果页各区块绑定的模型、规则与数据集，完成后自动进入结果页</div>
          </template>
        </div>
      </section>

      <div v-else class="ar-step-single">
        <section class="h-panel">
          <div class="h-panel-header">
            <h3 class="h-panel-title">步骤 {{ currentStage.stepIndex + 1 }} · {{ currentStage.title }}</h3>
            <span class="ar-step-no">第 {{ currentStage.stepIndex + 1 }} / {{ steps.length }} 步</span>
          </div>
          <div class="h-panel-body">
            <div class="ar-step-tip">{{ currentStage.desc }}</div>

            <el-form :model="form" label-width="118px" size="small">
              <el-form-item v-for="f in currentStepFields" :key="f.key" :label="f.label" :required="!!f.required">
                <el-checkbox-group v-if="f.type === 'checkbox'" v-model="form[f.key]">
                  <el-checkbox v-for="o in f.options" :key="o.value" :value="o.value">{{ o.label }}</el-checkbox>
                </el-checkbox-group>

                <el-radio-group v-else-if="f.type === 'radio'" v-model="form[f.key]">
                  <el-radio-button v-for="o in f.options" :key="o.value" :value="o.value">{{ o.label }}</el-radio-button>
                </el-radio-group>

                <el-select v-else-if="f.type === 'select'" v-model="form[f.key]" style="width: 100%" placeholder="请选择">
                  <el-option v-for="o in f.options" :key="o.value" :label="o.label" :value="o.value" />
                </el-select>

                <el-input v-else-if="f.type === 'input'" v-model="form[f.key]" placeholder="请输入" clearable />

                <el-slider v-else-if="f.type === 'slider'" v-model="form[f.key]" :min="f.min" :max="f.max"
                  :step="f.step || 1" show-input style="max-width: 420px" />

                <el-select v-else-if="f.type === 'metadata'" v-model="form.metadata" multiple collapse-tags
                  style="width: 100%">
                  <el-option v-for="key in fieldOptions" :key="key" :label="key" :value="key" />
                </el-select>
              </el-form-item>
            </el-form>

            <div v-if="!currentStepFields.length" class="ar-step-ctx" style="margin-top: 8px;">
              <span>当前已选数据源：{{ selectedDataset?.name || '—' }}</span>
              <span>分析口径：{{ scopeText }}</span>
              <span>结果页区块数：{{ resultSlots.length || '专属页' }}</span>
            </div>

            <div class="ar-footer">
              <el-button v-if="currentStage.stepIndex > 0" size="small" @click="prevStage">上一步</el-button>
              <el-button v-if="currentStage.step?.skippable" size="small" @click="skipStep">跳过此步</el-button>
              <el-button v-if="isLastStep" size="small" type="primary" @click="nextStage">开始分析并查看结果</el-button>
              <el-button v-else size="small" type="primary" @click="nextStage">下一步：{{ nextStageTitle }}</el-button>
            </div>
          </div>
        </section>
      </div>
    </div>

    <!-- 结果页：先按配置装配的模板槽位呈现区块，再以看板 / 接口 / 报告三种形态输出 -->
    <section v-else class="h-panel">
      <div class="h-panel-header">
        <div style="display:flex; align-items:center; gap:10px;">
          <h3 class="h-panel-title">结果页 · {{ app?.name }}</h3>
          <el-tag v-if="isRdReportApp && jobNo" size="small" type="success" effect="plain">
            数据编排 · {{ jobNo }}
          </el-tag>
          <el-radio-group v-if="!isRdReportApp" v-model="artifactTab" size="small">
            <el-radio-button value="看板">看板与明细</el-radio-button>
            <el-radio-button value="接口">数据接口</el-radio-button>
            <el-radio-button value="报告">分析报告</el-radio-button>
          </el-radio-group>
        </div>
        <div class="ar-head-ops">
          <template v-if="!isRdReportApp">
            <el-button size="small" class="btn-outline-primary" @click="exportCsv">导出 CSV</el-button>
            <el-button size="small" type="primary" @click="recDialogVisible = true">
              查看建议（{{ appRecommendations.length }}）
            </el-button>
          </template>
          <el-button size="small" @click="goStage(0)">重新配置</el-button>
        </div>
      </div>

      <div class="h-panel-body">
        <!-- 研发报告：结果只查询 4 张报告表，首次进入为空态，执行数据编排后自动加载 -->
        <RdReportResult v-if="isRdReportApp" ref="rdReportRef" :slots="resultSlots" />
        <template v-else>
        <!-- 产物 1：看板（与页面配置台装配的结果页 100% 一致；无槽位的专项应用则呈现默认图表与明细） -->
        <template v-if="artifactTab === '看板'">
          <div v-if="resultSlots.length" class="ar-slot-grid">
            <div v-for="slot in resultSlots" :key="slot.slotKey" :class="slot.span === 12 ? 'ar-slot-12' : 'ar-slot-24'">
              <AnalysisWidgetRenderer
                :slot-config="runtimeSlotOf(slot)"
                :preview-mode="false"
                :enabled-insight-types="enabledInsightTypes"
                :active-dataset-id="slotDatasetIdOf(slot)"
                :selected-metadata="slotMetadataOf(slot)"
                :time-range="slotTimeRangeOf(slot)"
                :runtime-filters="slotRuntimeFiltersOf(slot)"
                :runtime-result="slotRunResults[slot.slotKey]?.result || null"
                @inspect-basis="openBasisModal"
                @view-all-risks="allRiskDialogVisible = true"
                @open-decision="decisionDialogVisible = true"
                @open-insight-config="insightConfigDialogVisible = true"
                @jump-to-risk="jumpToRiskObj"
                @solidify-rule="openSolidifyModal"
              />
            </div>
          </div>

          <div v-else class="ar-res-split">
            <div class="ar-chart-box">
              <div class="ar-sub-h">{{ result.chartTitle }}</div>
              <EChartBox :option="result.chart" height="248px" />
            </div>
            <div class="ar-table-box">
              <div class="ar-sub-h">{{ config?.resultLabel }}明细</div>
              <el-table :data="result.rows" size="small" max-height="248" style="width: 100%">
                <el-table-column v-for="col in result.columns" :key="col.prop" :prop="col.prop" :label="col.label"
                  :width="col.width" :min-width="col.minWidth" :align="col.align || 'left'" show-overflow-tooltip>
                  <template v-if="col.tag" #default="{ row }">
                    <el-tag size="small" :type="tagTypeOf(row[col.prop])">{{ row[col.prop] }}</el-tag>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </div>
        </template>

        <!-- 产物 2：接口（对数据集处理形成的接口，可在结果页内直接调试使用） -->
        <div v-else-if="artifactTab === '接口'" class="ar-api">
          <div class="ar-api-bar">
            <el-select v-if="resultSlots.length" v-model="apiSlotKey" size="small" style="width: 180px"
              placeholder="选择结果页区块">
              <el-option v-for="slot in resultSlots" :key="slot.slotKey" :label="slot.slotLabel || slot.slotKey"
                :value="slot.slotKey" />
            </el-select>
            <el-tag size="small" type="success" effect="plain">GET</el-tag>
            <code>{{ apiPath }}</code>
            <el-button size="small" type="primary" @click="sendApiCall">发送调试请求</el-button>
          </div>
          <div class="ar-api-grid">
            <div>
              <div class="ar-sub-h">请求报文（可修改参数测试）</div>
              <el-input v-model="apiDraft" type="textarea" :rows="10" class="ar-api-editor" />
            </div>
            <div>
              <div class="ar-sub-h">实时响应</div>
              <pre class="ar-api-body">{{ apiResponse || '发送调试请求后返回结果集，可直接在结果页展示或导出' }}</pre>
            </div>
          </div>
          <div class="ar-sub-h" style="margin-top: 10px;">调用日志（{{ apiLogs.length }}）</div>
          <div class="ar-api-logs">
            <div v-for="(line, i) in apiLogs" :key="i" class="ar-api-log-line">{{ line }}</div>
            <div v-if="!apiLogs.length" class="ar-api-log-empty">调用后记录鉴权、参数与响应耗时</div>
          </div>
        </div>

        <!-- 产物 3：报告 -->
        <div v-else class="ar-report">
          <div v-for="(line, idx) in result.report" :key="idx" class="ar-report-line">{{ line }}</div>
          <div class="ar-report-foot">
            报告由应用结果页自动生成，可随决策建议单一并归档。
            <el-button v-if="outputs.report?.exportable !== false" link size="small" type="primary"
              @click="exportReport">导出报告 (.md)</el-button>
          </div>
        </div>
        </template>
      </div>
    </section>

    <!-- 建议详情统一弹窗：与「决策建议与优化」台账同源 -->
    <RecommendationDetailDialog v-model="recDialogVisible" title="业务优化建议 · 本次分析产出" :records="appRecommendations">
      <template #footer>
        <el-button size="small" type="primary" @click="router.push('/bdac_analysis/bdac_app_decisions')">去台账处置</el-button>
      </template>
    </RecommendationDetailDialog>

    <!-- 弹窗 1：模式 / 趋势洞察依据与原始样本溯源 -->
    <el-dialog v-model="basisDialogVisible" title="模式与趋势洞察依据 · 样本证据溯源" width="700px" destroy-on-close>
      <div v-if="currentInsight">
        <div class="ar-basis-box">
          <div class="ar-basis-row"><span class="b-label">洞察结论：</span><strong>{{ currentInsight.conclusion }}</strong></div>
          <div class="ar-basis-row" v-if="currentInsight.ruleExpr">
            <span class="b-label">规律表达式：</span><code>{{ currentInsight.ruleExpr }}</code>
          </div>
          <div class="ar-basis-row" v-if="currentInsight.fields?.length">
            <span class="b-label">支撑元数据：</span><span>{{ currentInsight.fields.join(' · ') }}</span>
          </div>
          <div class="ar-basis-row" v-if="currentInsight.evidence">
            <span class="b-label">趋势证据：</span><span>{{ currentInsight.evidence }}</span>
          </div>
          <div class="ar-basis-row">
            <span class="b-label">统计方法：</span><span>{{ currentInsight.method }}（{{ currentInsight.strength }}）</span>
          </div>
        </div>
        <el-table v-if="currentInsight.samples?.length" :data="currentInsight.samples" size="small" style="width: 100%" max-height="240">
          <el-table-column v-for="col in insightSampleColumns" :key="col.key" :prop="col.key"
            :label="col.label" :min-width="110" show-overflow-tooltip />
        </el-table>
      </div>
      <template #footer>
        <el-button size="small" class="btn-outline-primary" @click="copyConclusion">复制结论</el-button>
        <el-button size="small" type="primary" @click="basisDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 弹窗 2：从发现模式提取规则与生成流程草稿 -->
    <el-dialog v-model="solidifyDialogVisible" title="从发现模式提取业务规则 · 生成自动化流程" width="680px" destroy-on-close>
      <div v-if="pendingInsight" class="ar-solidify-body">
        <el-form label-width="105px" size="small">
          <el-form-item label="规则名称">
            <el-input v-model="solidifyForm.ruleName" />
          </el-form-item>
          <el-form-item label="所属业务域">
            <el-input v-model="solidifyForm.domain" disabled />
          </el-form-item>
          <el-form-item label="提取表达式">
            <code class="ar-rule-code">{{ pendingInsight.ruleExpr }}</code>
          </el-form-item>
          <el-form-item label="历史样本回测">
            <div class="ar-bt-chips">
              <el-tag size="small" type="success" effect="plain">回测准确率 {{ solidifyPreview.accuracy }}</el-tag>
              <el-tag size="small" type="info" effect="plain">样本覆盖率 {{ solidifyPreview.coverage }}</el-tag>
              <el-tag size="small" type="warning" effect="plain">冲突检测：0 冲突</el-tag>
            </div>
          </el-form-item>
          <el-form-item label="流程编排方式">
            <el-radio-group v-model="solidifyForm.createFlow">
              <el-radio :value="true">存入规则资产库，并自动生成一条可视化规则执行流程草稿</el-radio>
              <el-radio :value="false">仅存入规则资产库（后续手动挂载到已有流程或应用区块）</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-form>

        <div v-if="solidifyForm.createFlow" class="ar-flow-preview">
          <div class="afp-title">将自动生成的四步规则流程结构（可在规则流程编辑器中继续拖拽调整）：</div>
          <div class="afp-chain">
            <div class="afp-node">
              <span class="afp-tag">1. 数据接入</span>
              <strong>加载{{ selectedDataset?.name || '业务数据集' }}</strong>
            </div>
            <span class="afp-arrow">→</span>
            <div class="afp-node">
              <span class="afp-tag">2. 字段校验</span>
              <strong>{{ (pendingInsight.fields || []).join(' / ') || '特征字段校验' }}</strong>
            </div>
            <span class="afp-arrow">→</span>
            <div class="afp-node is-rule">
              <span class="afp-tag">3. 规则决策</span>
              <strong>执行提取条件表达式判定</strong>
            </div>
            <span class="afp-arrow">→</span>
            <div class="afp-node">
              <span class="afp-tag">4. 处置输出</span>
              <strong>风险打标 + 推送督办单 + API</strong>
            </div>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button size="small" @click="solidifyDialogVisible = false">取消</el-button>
        <el-button size="small" type="primary" :loading="solidifying" @click="confirmSolidifyRule">
          确认提取并入库
        </el-button>
      </template>
    </el-dialog>

    <!-- 弹窗 3：趋势预测与 What-If 业务优化推演 -->
    <el-dialog v-model="decisionDialogVisible" title="趋势预测与业务优化推演 (What-If)" width="850px" destroy-on-close>
      <div class="ar-whatif-grid" v-if="activeDomainData?.whatIfStrategies?.length">
        <div class="wi-left">
          <div class="wi-sec-h">1. 选择干预优化措施</div>
          <el-checkbox-group v-model="selectedStrategies" class="wi-checks">
            <div v-for="st in activeDomainData.whatIfStrategies" :key="st.id" class="wi-check-item">
              <el-checkbox :value="st.id">{{ st.label }}</el-checkbox>
              <div class="wi-check-sub">平均超期 -{{ st.reduceDays }} 天 · 风险拦截 +{{ st.interceptLift }}%</div>
            </div>
          </el-checkbox-group>

          <div class="wi-metrics">
            <div class="wim-box">
              <span>推演平均超期天数</span>
              <strong>11.4天 → <em style="color:#2b9097;font-style:normal;">{{ simulatedAvgDays }}天</em></strong>
            </div>
            <div class="wim-box">
              <span>风险拦截率提升</span>
              <strong style="color:#2b9097;">+{{ simulatedIntercept }}%</strong>
            </div>
          </div>
        </div>

        <div class="wi-right">
          <div class="wi-sec-h">2. 未来 3 个月趋势预测与优化推演对比</div>
          <EChartBox :option="whatIfChartOption" height="220px" />
        </div>
      </div>

      <div class="ar-decision-list" v-if="activeDomainData?.diagnosisText?.recommendations?.length">
        <div class="wi-sec-h">3. 生成的数据驱动决策建议单</div>
        <div v-for="rec in activeDomainData.diagnosisText.recommendations" :key="rec.id" class="ar-decision-item">
          <div class="dec-head">
            <el-tag :type="rec.priority === '高' ? 'danger' : 'warning'" size="small">{{ rec.priority }}</el-tag>
            <strong>{{ rec.action }}</strong>
          </div>
          <div class="dec-meta">信号：{{ rec.signal }} ｜ 预期影响：{{ rec.impact }}</div>
        </div>
      </div>

      <template #footer>
        <el-button size="small" @click="decisionDialogVisible = false">取消</el-button>
        <el-button size="small" type="primary" @click="saveWhatIfDecisions">下发至决策建议与优化台账</el-button>
      </template>
    </el-dialog>

    <!-- 弹窗 4：查看全部高风险对象 / 超期评审单 -->
    <el-dialog v-model="allRiskDialogVisible" :title="isEngApp ? '超期/未通过评审单明细' : '高风险任务对象与触发规则溯源'" width="900px" destroy-on-close>
      <template v-if="isEngApp">
        <el-table :data="engDialogRows" size="small" max-height="320" style="width: 100%">
          <el-table-column prop="review_id" label="评审单号" width="140" />
          <el-table-column prop="review_type" label="评审类型" width="115" />
          <el-table-column prop="impact_scope" label="变更影响域" width="115" />
          <el-table-column prop="review_days" label="时长(天)" width="90" align="center" />
          <el-table-column prop="conclusion" label="评审结论" min-width="140" />
          <el-table-column prop="risk_level" label="风险等级" width="95" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="row.risk_level === '高风险' ? 'danger' : 'warning'">{{ row.risk_level }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </template>
      <template v-else>
        <div style="margin-bottom: 10px;">
          <el-select v-model="riskLevelFilter" size="small" style="width: 140px">
            <el-option label="全部等级" value="全部" />
            <el-option label="高风险" value="高风险" />
            <el-option label="中风险" value="中风险" />
          </el-select>
        </div>
        <el-table :data="dialogRiskObjects" size="small" highlight-current-row @row-click="row => selectedRiskObj = row" max-height="240">
          <el-table-column prop="id" label="对象编码" width="145" />
          <el-table-column prop="objectName" label="任务 / 对象名称" min-width="210" />
          <el-table-column prop="respUnit" label="责任单位" width="130" />
          <el-table-column prop="category" label="计划节点" width="110" />
          <el-table-column prop="riskScore" label="风险评分" width="90" sortable align="center" />
          <el-table-column prop="riskLevel" label="等级" width="85" align="center">
            <template #default="{ row }">
              <el-tag :type="row.riskLevel === '高风险' ? 'danger' : 'warning'" size="small">{{ row.riskLevel }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="selectedRiskObj" class="ar-risk-drawer">
          <div class="rd-title">{{ selectedRiskObj.objectName }}</div>
          <div class="rd-grid">
            <div>
              <div class="rd-sub">触发规则（{{ (selectedRiskObj.triggeredRules || []).length }} 条）</div>
              <ul class="rd-list">
                <li v-for="(r, i) in selectedRiskObj.triggeredRules || []" :key="i">{{ r }}</li>
              </ul>
            </div>
            <div>
              <div class="rd-sub">关联异常记录摘要</div>
              <p class="rd-anom">{{ selectedRiskObj.summary }}</p>
            </div>
          </div>
        </div>
      </template>
    </el-dialog>

    <!-- 弹窗 5：配置智能模式洞察类型 -->
    <el-dialog v-model="insightConfigDialogVisible" title="配置模式发现类型" width="420px">
      <el-checkbox-group v-model="enabledInsightTypes">
        <el-checkbox value="判别模式">判别模式（风险特征组合）</el-checkbox>
        <el-checkbox value="序列模式">序列模式（前后传导链条）</el-checkbox>
        <el-checkbox value="关联模式">关联模式（多维高频共现）</el-checkbox>
      </el-checkbox-group>
      <template #footer>
        <el-button size="small" type="primary" @click="insightConfigDialogVisible = false">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElNotification } from 'element-plus'
import EChartBox from '#bdac-demo/components/EChartBox.vue'
import AnalysisWidgetRenderer from '#bdac-demo/components/AnalysisWidgetRenderer.vue'
import PageFlowBar from '#bdac-demo/components/PageFlowBar.vue'
import RecommendationDetailDialog from '#bdac-demo/components/RecommendationDetailDialog.vue'
import RdFlowProgress from '#bdac-demo/components/RdFlowProgress.vue'
import RdReportResult from '#bdac-demo/components/RdReportResult.vue'
import { analysisStore } from '#bdac-demo/stores/analysisStore'
import { mockApi } from '#bdac-demo/api/mockClient'
import { appCenterApi } from '#bdac-demo/api/appCenterApi'
import { getDatasetFields } from '#bdac-demo/data/widgetContracts'
import { buildDefaultForm, getRuntimeConfig } from '#bdac-demo/data/appRuntime'

const route = useRoute()
const router = useRouter()
const props = defineProps({ appId: { type: String, default: '' } })
const store = analysisStore
onMounted(async () => {
  await store.ensureInitialized()
  // 运行态以已保存的页面配置为准：结果页槽位顺序/列宽需与配置台预览一致
  if (!appId.value) return
  try {
    const cfg = await appCenterApi.pageGet({ app_id: appId.value })
    if (cfg && typeof cfg === 'object' && Array.isArray(cfg.result?.slots)) {
      const target = store.apps.find(a => a.id === appId.value)
      if (target) target.pageConfig = { ...(target.pageConfig || {}), ...cfg }
    }
  } catch {
    // 未保存过页面配置时沿用本地默认配置
  }
})

const appId = computed(() => String(props.appId || route.params.appId || ''))
const app = computed(() => store.apps.find(a => a.id === appId.value) || null)
const config = computed(() => getRuntimeConfig(appId.value))

// 页面配置优先：表单页字段、步骤页步骤、结果页形态都来自应用自己的 pageConfig
const pageConfig = computed(() => app.value?.pageConfig || null)
const steps = computed(() => (pageConfig.value?.steps?.length ? pageConfig.value.steps : store.guidedSteps))
const outputs = computed(() => pageConfig.value?.result?.outputs || {
  dashboard: true,
  api: { enabled: true, path: `/api/apps/${appId.value}/analyze` },
  report: { enabled: true },
})
const filters = computed(() => (pageConfig.value?.form?.fields?.length
  ? pageConfig.value.form.fields
  : (config.value?.filters || [])))
const resultSlots = computed(() => pageConfig.value?.result?.slots || [])

// 研发过程运行趋势分析报告：结果数据来自 4 张报告表，运行态先执行 4 条数据编排
const isRdReportApp = computed(() => {
  const name = String(app.value?.name || '')
  return appId.value === 'app_rd_process'
    || appId.value === 'app_pub_1f65kk4'
    || name.includes('研发过程运行趋势分析')
})

// 页面配置绑定的页面编排流程：开始分析时执行该流程并展示编排执行过程
const orchestrationFlowId = computed(() => {
  const result = pageConfig.value?.result || {}
  return result.orchestrationFlowId || pageConfig.value?.orchestrationFlowId || ''
})
const isPageFlowApp = computed(() => !!orchestrationFlowId.value)
// 结果页是否包含飞控质量分析组件（流程结果写入 4 张 ADS 表）
const hasFqSlots = computed(() => resultSlots.value
  .some(slot => String(slot.componentId || '').startsWith('cmp_fq')))

/* ---------------- 数据编排运行结果：按页面槽位执行已发布流程，渲染真实结果快照 ---------------- */
const slotRunResults = ref({})

/* ---------------- 操作向导：配置的业务引导步骤 × N（含表单字段） → 结果页 ---------------- */
const stageIndex = ref(0)
const maxReached = ref(0)

const stages = computed(() => {
  const list = []
  steps.value.forEach((s, i) => {
    const fCount = Array.isArray(s.fieldKeys) ? s.fieldKeys.length : 0
    list.push({
      key: `step_${i}`,
      kind: 'step',
      pageLabel: fCount ? `步骤 ${i + 1} · 表单` : `步骤 ${i + 1} · 确认`,
      title: s.title || `业务步骤 ${i + 1}`,
      desc: s.desc || '填写本步骤的业务筛选条件，完成后进入下一步。',
      step: s,
      stepIndex: i,
    })
  })
  list.push({
    key: 'result',
    kind: 'result',
    pageLabel: '结果页',
    title: '查看结果页',
    desc: '结果页按各区块绑定的数据、模型、规则与文本能力自动产出，支持看板 / 接口 / 报告三种形态查看与导出。',
  })
  return list
})

const visibleStages = computed(() => stages.value.map((s, index) => ({ ...s, index, pos: index + 1 })))
const currentPos = computed(() => Math.min(stageIndex.value + 1, visibleStages.value.length))

const wizardItems = computed(() =>
  visibleStages.value.map(s => ({ key: s.key, title: s.title, pageLabel: s.pageLabel })),
)
const wizardActive = computed(() => stageIndex.value)
const wizardReachable = computed(() => maxReached.value)
const onWizardSelect = (i) => goStage(i)

const currentStage = computed(() => stages.value[Math.min(stageIndex.value, stages.value.length - 1)])
const nextStageTitle = computed(() => stages.value[stageIndex.value + 1]?.title || '结果页')
const isLastStep = computed(
  () => currentStage.value.kind === 'step' && currentStage.value.stepIndex === steps.value.length - 1,
)

// 当前步骤展示的表单字段（若步骤未配置 fieldKeys 且为第 1 步，则展示全部表单字段兜底）
const currentStepFields = computed(() => {
  if (currentStage.value.kind !== 'step') return []
  const keys = currentStage.value.step?.fieldKeys
  if (Array.isArray(keys)) {
    return keys.map(k => filters.value.find(f => f.key === k)).filter(Boolean)
  }
  return currentStage.value.stepIndex === 0 ? filters.value : []
})

const goStage = (i) => {
  if (i < 0 || i > maxReached.value) return
  jobRunning.value = false
  stageIndex.value = i
}

const advance = () => {
  const i = Math.min(stageIndex.value + 1, stages.value.length - 1)
  stageIndex.value = i
  maxReached.value = Math.max(maxReached.value, i)
}

const nextStage = () => {
  if (currentStage.value.kind === 'step' && !validateForm()) return
  if (stages.value[stageIndex.value + 1]?.kind === 'result') {
    runJob()
    return
  }
  advance()
}
const prevStage = () => {
  stageIndex.value = Math.max(0, stageIndex.value - 1)
}
const skipStep = () => {
  if (stages.value[stageIndex.value + 1]?.kind === 'result') {
    runJob()
    return
  }
  advance()
}

// 汇总结果页各区块实际绑定的模型与规则资产，供作业执行日志与导出使用
const mergeStepSelections = () => {
  const slotModels = resultSlots.value
    .filter(s => (s.sourceTypes || [s.sourceType]).includes('model') && s.modelId)
    .map(s => s.modelId)
  const slotRules = [...new Set(
    resultSlots.value
      .filter(s => (s.sourceTypes || [s.sourceType]).includes('rules'))
      .flatMap(s => s.ruleIds || []),
  )]
  form.value.modelId = slotModels[0] || pageConfig.value?.sources?.model?.modelId || config.value?.modelId || ''
  form.value.ruleIds = slotRules.length ? slotRules : (pageConfig.value?.sources?.rules?.ruleIds || [])
}

// 当前步骤必填校验：口径没填全不允许进入下一步
const validateForm = () => {
  const missing = []
  currentStepFields.value.forEach(f => {
    if (!f.required || f.type === 'metadata') return
    const v = form.value[f.key]
    const empty = Array.isArray(v) ? !v.length : v === '' || v === undefined || v === null
    if (empty) missing.push(f.label)
  })
  if (missing.length) {
    ElMessage.warning(`请先填写：${missing.join('、')}`)
    return false
  }
  return true
}

const artifactTab = ref('看板')
const jobRunning = ref(false)
const jobProgress = ref(0)
const jobLogs = ref([])
const jobNo = ref('')
const lastRunAt = ref('')

/* ---------------- 研发报告 4 条数据编排：执行进度与轮询 ---------------- */
const reportRuns = ref([])
const rdReportRef = ref(null)
let reportPollTimer = null

const stopReportPolling = () => {
  if (reportPollTimer) {
    clearInterval(reportPollTimer)
    reportPollTimer = null
  }
}

const reportAllFinished = computed(() =>
  reportRuns.value.length > 0
  && reportRuns.value.every(run => ['20', '30', '40'].includes(String(run.status))),
)

/* 执行状态按应用持久化：切换页面或刷新后返回，继续展示同一次编排执行进度，避免重复执行 */
const reportJobStorageKey = computed(() => `bdac_rd_report_job_${appId.value}`)

const persistReportJob = () => {
  if (!reportRuns.value.length) return
  try {
    sessionStorage.setItem(reportJobStorageKey.value, JSON.stringify({
      version: 2,
      appId: appId.value,
      reportId: jobNo.value,
      runs: reportRuns.value,
      progress: jobProgress.value,
      logs: jobLogs.value.slice(-80),
      stageIndex: stageIndex.value,
      maxReached: maxReached.value,
      finished: reportAllFinished.value && !jobRunning.value,
      savedAt: Date.now(),
    }))
  } catch {
    // 存储不可用时不影响正常执行
  }
}

const clearReportJob = () => {
  try {
    sessionStorage.removeItem(reportJobStorageKey.value)
  } catch {
    // ignore
  }
}

const restoreReportJob = () => {
  try {
    const raw = sessionStorage.getItem(reportJobStorageKey.value)
    if (!raw) return false
    const saved = JSON.parse(raw)
    if (!saved || saved.appId !== appId.value || !Array.isArray(saved.runs) || !saved.runs.length) {
      return false
    }
    // 旧版本执行记录不含演示节点，直接丢弃，避免恢复后仍显示旧节点
    if (saved.version !== 2) {
      clearReportJob()
      return false
    }
    // 超过 2 小时的执行记录不再恢复
    if (saved.savedAt && Date.now() - saved.savedAt > 2 * 60 * 60 * 1000) {
      clearReportJob()
      return false
    }
    reportRuns.value = saved.runs
    jobNo.value = saved.reportId || ''
    jobLogs.value = Array.isArray(saved.logs) ? saved.logs : []
    jobProgress.value = Number(saved.progress || 0)

    const resultAt = stages.value.findIndex(stage => stage.kind === 'result')
    const lastStep = Math.max(0, resultAt - 1)
    const terminal = saved.runs.every(run => ['20', '30', '40'].includes(String(run.status)))
    const failed = saved.runs.some(run => String(run.status) === '30')
    if (terminal) {
      jobRunning.value = false
      if (failed) {
        stageIndex.value = lastStep
        maxReached.value = Math.max(Number(saved.maxReached || 0), lastStep)
      } else {
        stageIndex.value = resultAt
        maxReached.value = Math.max(Number(saved.maxReached || 0), resultAt)
        nextTick(() => rdReportRef.value?.reload?.())
      }
      return true
    }
    // 仍在执行：回到步骤页继续展示编排执行流程，并恢复轮询
    jobRunning.value = true
    stageIndex.value = lastStep
    maxReached.value = Math.max(Number(saved.maxReached || 0), lastStep)
    stopReportPolling()
    refreshReportRuns()
    reportPollTimer = setInterval(refreshReportRuns, 1500)
    return true
  } catch {
    return false
  }
}

const refreshReportRuns = async () => {
  const results = await Promise.all(reportRuns.value.map(async (run) => {
    try {
      const detail = await appCenterApi.flowRunQuery({ run_id: run.run_id })
      if (!detail) return run
      if (String(run.status) !== String(detail.status)) {
        const line = String(detail.status) === '20' ? '执行成功'
          : String(detail.status) === '30' ? `执行失败：${detail.error_msg || '未知错误'}` : '执行中'
        jobLogs.value.push(`[${String(detail.status) === '20' ? 'DONE' : 'INFO'}] ${run.flow_name} · ${line}`)
      }
      return {
        ...run,
        status: detail.status,
        nodes: Array.isArray(detail.nodes) ? detail.nodes : [],
        error_msg: detail.error_msg || '',
      }
    } catch {
      return run
    }
  }))
  reportRuns.value = results
  const done = results.filter(run => ['20', '30', '40'].includes(String(run.status))).length
  jobProgress.value = results.length ? Math.round((done / results.length) * 100) : 0
  persistReportJob()
  if (!reportAllFinished.value) return

  stopReportPolling()
  jobRunning.value = false
  persistReportJob()
  const failed = results.filter(run => String(run.status) === '30')
  if (failed.length) {
    ElMessage.error(`${failed.length} 条数据编排执行失败：${failed.map(run => run.flow_name).join('、')}`)
    return
  }
  ElMessage.success('4 条数据编排执行完成，结果页已加载报告表数据')
  lastRunAt.value = new Date().toLocaleString('zh-CN')
  const resultAt = stages.value.findIndex(stage => stage.kind === 'result')
  stageIndex.value = resultAt
  maxReached.value = Math.max(maxReached.value, resultAt)
  persistReportJob()
  await syncRecommendations()
  await rdReportRef.value?.reload?.()
}

const runReportFlows = async () => {
  clearReportJob()
  jobRunning.value = true
  jobProgress.value = 0
  reportRuns.value = []
  jobLogs.value = []
  jobNo.value = ''
  try {
    const res = await appCenterApi.reportRun({
      app_id: appId.value,
      dataset_id: effectiveDatasetId.value,
      threshold: form.value.threshold,
    })
    jobNo.value = res?.report_id || `RPT-${Date.now()}`
    reportRuns.value = (res?.runs || []).map(run => ({ ...run, status: '00', nodes: [] }))
    jobLogs.value.push(`[INFO] POST /data/RdReportFlowExecute · 报告编号 ${jobNo.value}`)
    jobLogs.value.push('[INFO] 已提交 4 条数据编排：查询 FLIGHT_CONTROL_DATA → 大模型生成 → 写入报告表')
    persistReportJob()
    stopReportPolling()
    reportPollTimer = setInterval(refreshReportRuns, 1500)
  } catch (err) {
    jobRunning.value = false
    ElMessage.error(`数据编排启动失败：${err?.message || err}`)
  }
}

/* ---------------- 页面编排流程：开始分析时执行并展示编排过程 ---------------- */
let pageFlowTimer = null

const stopPageFlowAnimation = () => {
  if (pageFlowTimer) {
    clearInterval(pageFlowTimer)
    pageFlowTimer = null
  }
}

/** 加载编排流程节点，按节点顺序推进执行状态（后端同步执行，前端按阶段展示进度） */
const loadPageFlowNodes = async (flowId) => {
  try {
    const detail = await appCenterApi.flowGet({ flow_id: flowId })
    const raw = typeof detail?.flow_json === 'string' ? JSON.parse(detail.flow_json) : detail?.flow_json
    return {
      flowName: detail?.flow_name || '页面编排流程',
      nodes: (Array.isArray(raw?.nodes) ? raw.nodes : []).map(node => ({
        node_id: node.id,
        node_type: node.type,
        node_name: node.label || node.id,
        status: '00',
      })),
    }
  } catch {
    return { flowName: '页面编排流程', nodes: [] }
  }
}

const animatePageFlow = () => {
  stopPageFlowAnimation()
  const run = reportRuns.value[0]
  if (!run || !run.nodes?.length) return
  const nodes = run.nodes
  const apply = (current) => {
    reportRuns.value = [{
      ...run,
      status: '10',
      nodes: nodes.map((node, index) => ({
        ...node,
        status: index < current ? '20' : index === current ? '10' : '00',
      })),
    }]
  }
  apply(0)
  let current = 0
  pageFlowTimer = setInterval(() => {
    current += 1
    if (current >= nodes.length) {
      stopPageFlowAnimation()
      return
    }
    apply(current)
  }, 420)
}

const runPageFlow = async () => {
  clearReportJob()
  jobRunning.value = true
  jobProgress.value = 0
  reportRuns.value = []
  jobLogs.value = []
  jobNo.value = `JOB-${Date.now().toString().slice(-8)}`
  const flowId = orchestrationFlowId.value
  if (!flowId) {
    jobRunning.value = false
    ElMessage.error('该应用未绑定页面编排流程')
    return
  }
  jobLogs.value.push(`[INFO] POST /data/PageFlowExecute · flow_id=${flowId}`)
  const { flowName, nodes } = await loadPageFlowNodes(flowId)
  reportRuns.value = [{ flow_id: flowId, flow_name: flowName, status: '00', nodes, target_table: '' }]
  jobLogs.value.push(`[INFO] 页面编排流程「${flowName}」开始执行：查询数据源 → 复杂规则计算 → 写入分析结果表`)
  animatePageFlow()
  try {
    const res = await appCenterApi.pageFlowRun({ flow_id: flowId })
    stopPageFlowAnimation()
    const run = reportRuns.value[0] || { flow_id: flowId, flow_name: flowName, nodes }
    reportRuns.value = [{
      ...run,
      status: '20',
      nodes: (run.nodes || []).map(node => ({ ...node, status: '20' })),
    }]
    jobProgress.value = 100
    const tables = res?.tables || {}
    const tableNames = Object.keys(tables)
    const rowCount = Object.values(tables).reduce((sum, value) => sum + (Number(value) || 0), 0)
    jobLogs.value.push(`[DONE] 已写入 ${tableNames.length} 张结果表，共 ${rowCount} 行`)
    if (hasFqSlots.value) {
      await store.ensureFlightQualityAds(true)
    }
    lastRunAt.value = new Date().toLocaleString('zh-CN')
    jobRunning.value = false
    const resultAt = stages.value.findIndex(stage => stage.kind === 'result')
    stageIndex.value = resultAt
    maxReached.value = Math.max(maxReached.value, resultAt)
    ElMessage.success(`页面编排流程执行完成：${tableNames.length} 张结果表 / ${rowCount} 行`)
  } catch (err) {
    stopPageFlowAnimation()
    const msg = err?.message || String(err)
    const run = reportRuns.value[0]
    if (run) {
      reportRuns.value = [{
        ...run,
        status: '30',
        error_msg: msg,
        nodes: (run.nodes || []).map(node => (node.status === '10' ? { ...node, status: '30' } : node)),
      }]
    }
    jobLogs.value.push(`[ERROR] 页面编排流程执行失败：${msg}`)
    jobRunning.value = false
    ElMessage.error(`页面编排流程执行失败：${msg}`)
  }
}

onBeforeUnmount(() => {
  persistReportJob()
  stopReportPolling()
  stopPageFlowAnimation()
})

const form = ref(buildDefaultForm({ ...(config.value || {}), filters: filters.value }))

// 应用或数据到达后：确保 pageConfig 存在，并按字段定义初始化表单
watch(() => [appId.value, store.apps.length], () => {
  if (app.value && !app.value.pageConfig) store.ensurePageConfig(appId.value)
  form.value = buildDefaultForm({ ...(getRuntimeConfig(appId.value) || {}), filters: filters.value })
  artifactTab.value = '看板'
  stopReportPolling()
  // 优先恢复本应用上次未结束/已完成的编排执行进度；无记录时重置为初始步骤
  const restored = store.apps.length ? restoreReportJob() : false
  if (!restored) {
    stageIndex.value = 0
    maxReached.value = 0
    jobRunning.value = false
    reportRuns.value = []
    jobProgress.value = 0
    jobLogs.value = []
    jobNo.value = ''
  }
}, { immediate: true })

const effectiveDatasetId = computed(() => form.value.datasetId || config.value?.datasetIds?.[0] || 'ds_rd_proc_v1')
const datasetOptions = computed(() =>
  (config.value?.datasetIds || []).map(id => store.getDatasetById(id)).filter(Boolean),
)
const selectedDataset = computed(
  () => store.getDatasetById(effectiveDatasetId.value) || datasetOptions.value[0] || null,
)
const fieldOptions = computed(() => getDatasetFields(selectedDataset.value))

// 口径字段变化时，输出元数据默认跟随该数据源的默认口径
watch(
  [effectiveDatasetId, fieldOptions],
  () => {
    if (!form.value.metadata?.length) {
      form.value.metadata = [...(selectedDataset.value?.defaultMetadata || fieldOptions.value.slice(0, 4))]
    }
  },
  { immediate: true },
)

const schemaRows = computed(() => {
  const domain = selectedDataset.value?.domain
  const group = store.metadataDomains.find(g => g.domain === domain)
  return (group?.items || []).slice(0, 8)
})

const windowFactor = computed(
  () => ({ 近3个月: 0.28, 近6个月: 0.56, 近12个月: 1 }[form.value.dateWindow] || 1),
)
const estimatedRows = computed(() => {
  const base = Number(selectedDataset.value?.recordCount || 0)
  return `${((base * windowFactor.value) / 10000).toFixed(1)} 万条`
})

const scopeText = computed(() => {
  const parts = []
  if (form.value.dateWindow) parts.push(form.value.dateWindow)
  if (form.value.planNodes?.length && form.value.planNodes.length < 6) parts.push(`节点 ${form.value.planNodes.join('/')}`)
  if (form.value.reviewTypes?.length && form.value.reviewTypes.length < 4) parts.push(`评审 ${form.value.reviewTypes.join('/')}`)
  if (form.value.threshold !== undefined) parts.push(`风险分 ≥ ${form.value.threshold}`)
  if (form.value.reviewDaysLine !== undefined) parts.push(`时长 ≥ ${form.value.reviewDaysLine} 天`)
  if (form.value.relevanceLine !== undefined) parts.push(`相关度 ≥ ${form.value.relevanceLine}`)
  if (form.value.matchLine !== undefined) parts.push(`匹配度 ≥ ${form.value.matchLine}`)
  if (form.value.reuseLine !== undefined) parts.push(`复用率 ≥ ${form.value.reuseLine}%`)
  if (form.value.callsLine !== undefined) parts.push(`周调用 ≥ ${form.value.callsLine}`)
  if (form.value.pagesLine !== undefined) parts.push(`页数 ≥ ${form.value.pagesLine}`)
  return parts.join(' · ') || '默认口径'
})

const tagTypeOf = level =>
  level === '高风险' || level === '严重不符合' ? 'danger' : level === '中风险' ? 'warning' : 'info'

/* ---------------- 结果集：按应用装配，参数变则结果变 ---------------- */
const result = computed(() => {
  const id = appId.value
  const empty = { kpis: [], rows: [], columns: [], chart: {}, chartTitle: '结果分布', report: [] }
  const isAnomaly = selectedDataset.value?.datasetType === 'anomaly'

  if (id === 'app_rd_process') {
    if (isAnomaly) {
      const rows = store.rdProcessData?.anomalyRecords || []
      const types = [...new Set(rows.map(r => r.type))]
      return {
        ...empty,
        rows,
        columns: [
          { prop: 'anomId', label: '异常编号', width: 120 },
          { prop: 'type', label: '异常类型', width: 130 },
          { prop: 'field', label: '关联字段', width: 130 },
          { prop: 'reason', label: '异常原因', minWidth: 220 },
          { prop: 'suggestion', label: '处理建议', minWidth: 180 },
        ],
        kpis: [
          { label: '归档异常', value: rows.length, unit: '类', tone: 'warning' },
          { label: '异常类型', value: types.length, unit: '类' },
          { label: '高频异常', value: rows[0]?.type || '—', unit: '' },
          { label: '治理动作', value: '时序校验', unit: '' },
        ],
        chartTitle: '异常记录类型分布',
        chart: barChart(rows.map(r => r.type), rows.map(r => Number(String(r.reason).length) / 10), '#f56c6c'),
        report: [
          `1. 口径：${selectedDataset.value?.name || '—'} · 异常审计集。`,
          `2. 归档异常 ${rows.length} 类，集中于「${rows[0]?.type || '—'}」字段「${rows[0]?.field || '—'}」。`,
          '3. 建议：在治理流水线对该字段启用状态回写校验，避免时序倒挂污染进度视图。',
        ],
      }
    }
    const nodes = form.value.planNodes || []
    const th = Number(form.value.threshold ?? 75)
    const rows = (store.rdProcessData?.riskObjects || [])
      .filter(o => Number(o.riskScore) >= th && (!nodes.length || nodes.includes(o.category)))
      .sort((a, b) => b.riskScore - a.riskScore)
    const avg = rows.length ? (rows.reduce((a, o) => a + Number(o.riskScore || 0), 0) / rows.length).toFixed(1) : '0'
    const ruleHits = rows.reduce((a, o) => a + Number(o.ruleCount || 0), 0)
    const base = Number(selectedDataset.value?.recordCount || 0) * windowFactor.value
    return {
      ...empty,
      rows,
      columns: [
        { prop: 'id', label: '对象编码', width: 145 },
        { prop: 'objectName', label: '任务 / 对象', minWidth: 220 },
        { prop: 'respUnit', label: '责任单位', width: 130 },
        { prop: 'category', label: '计划节点', width: 100 },
        { prop: 'riskScore', label: '风险分', width: 82, align: 'center' },
        { prop: 'riskLevel', label: '等级', width: 88, align: 'center', tag: true },
      ],
      kpis: [
        { label: '有效分析基数', value: (base / 10000).toFixed(1), unit: '万条', sub: form.value.dateWindow || '' },
        { label: '高风险任务对象', value: rows.length, unit: '个', tone: 'danger', sub: `阈值 ≥ ${th}` },
        { label: '平均风险分', value: avg, unit: '分' },
        { label: '命中规则条次', value: ruleHits, unit: '次', sub: `${form.value.ruleIds.length} 条规则参与` },
      ],
      chartTitle: '高风险任务对象综合风险分（Top 10）',
      chart: barChart(rows.slice(0, 10).map(o => o.objectName.slice(0, 10)), rows.slice(0, 10).map(o => o.riskScore), '#36B4BD'),
      report: [
        `1. 口径：${selectedDataset.value?.name || '—'} · 计划节点 ${(nodes.length ? nodes.join('/') : '全部')} · 阈值 ≥ ${th}。`,
        `2. 锁定高风险任务对象 ${rows.length} 个，平均风险分 ${avg}，最高 ${rows[0]?.riskScore ?? '—'}。`,
        `3. 主要集中于「${rows[0]?.category || '—'}」节点，责任单位「${rows[0]?.respUnit || '—'}」居前。`,
        '4. 建议：按计划节点前置提醒 + 跨单位 T+5 天督办，压缩长尾滞留。',
      ],
    }
  }

  if (id === 'app_eng_review') {
    const types = form.value.reviewTypes || []
    const scopes = form.value.impactScopes || []
    const daysLine = Number(form.value.reviewDaysLine ?? 12)
    const all = store.engReviewData?.changeSummary || []
    const rows = all
      .filter(r => (!types.length || types.includes(r.review_type)) && (!scopes.length || scopes.includes(r.impact_scope)))
      .filter(r => !r.pass_flag || Number(r.review_days) >= daysLine)
      .sort((a, b) => Number(b.review_days) - Number(a.review_days))
    const passRate = all.length ? ((all.filter(r => r.pass_flag).length / all.length) * 100).toFixed(1) : '—'
    const avgDays = all.length ? (all.reduce((a, r) => a + Number(r.review_days || 0), 0) / all.length).toFixed(1) : '—'
    return {
      ...empty,
      rows,
      columns: [
        { prop: 'review_id', label: '评审单号', width: 132 },
        { prop: 'review_type', label: '评审类型', width: 110 },
        { prop: 'project', label: '所属项目', width: 140 },
        { prop: 'impact_scope', label: '影响域', width: 100 },
        { prop: 'review_days', label: '时长(天)', width: 92, align: 'center' },
        { prop: 'conclusion', label: '结论', minWidth: 110 },
        { prop: 'risk_level', label: '风险', width: 88, align: 'center', tag: true },
      ],
      kpis: [
        { label: '评审单量', value: all.length, unit: '单' },
        { label: '一次通过率', value: passRate, unit: '%', tone: 'warning', sub: '管理目标 75%' },
        { label: '平均评审时长', value: avgDays, unit: '天', tone: 'danger' },
        { label: '超期/未通过', value: rows.length, unit: '单', tone: 'danger', sub: `时长 ≥ ${daysLine} 天` },
      ],
      chartTitle: '评审单时长分布（天）',
      chart: barChart(rows.map(r => r.review_id.slice(-5)), rows.map(r => r.review_days), '#e6a23c'),
      report: [
        `1. 口径：类型 ${(types.length ? types.join('/') : '全部')} · 影响域 ${(scopes.length ? scopes.join('/') : '全部')}。`,
        `2. 一次通过率 ${passRate}%，平均评审时长 ${avgDays} 天，超期/未通过 ${rows.length} 单。`,
        `3. 主要影响域「${rows[0]?.impact_scope || '—'}」，最长评审 ${rows[0]?.review_days ?? '—'} 天。`,
        '4. 建议：机载软件类更改评审前置配置项影响分析，转阶段评审分散提交。',
      ],
    }
  }

  if (id === 'app_portal_ops') {
    const mods = form.value.modules || []
    const line = Number(form.value.callsLine ?? 1000)
    const all = store.portalOpsData?.moduleUsage || []
    const rows = all
      .filter(m => !mods.length || mods.includes(m.module))
      .filter(m => Number(m.calls) < line || m.status === '待推广' || m.status === '低活跃')
      .sort((a, b) => Number(a.calls) - Number(b.calls))
    const totalCalls = all.reduce((a, m) => a + Number(m.calls || 0), 0)
    const avgReuse = rows.length ? (rows.reduce((a, m) => a + Number(m.reuse || 0), 0) / rows.length).toFixed(1) : '—'
    return {
      ...empty,
      rows,
      columns: [
        { prop: 'module', label: '门户模块', minWidth: 180 },
        { prop: 'calls', label: '周调用', width: 92, align: 'center' },
        { prop: 'users', label: '覆盖用户', width: 98, align: 'center' },
        { prop: 'reuse', label: '复用率(%)', width: 102, align: 'center' },
        { prop: 'status', label: '效能状态', minWidth: 120 },
      ],
      kpis: [
        { label: '低活跃/待推广模块', value: rows.length, unit: '个', tone: 'danger', sub: `周调用 < ${line}` },
        { label: '门户总调用', value: (totalCalls / 10000).toFixed(2), unit: '万次' },
        { label: '平均复用率', value: avgReuse, unit: '%', tone: 'warning' },
        { label: '在册模块', value: all.length, unit: '个' },
      ],
      chartTitle: '模块周调用量分布',
      chart: barChart(rows.map(m => m.module.slice(0, 8)), rows.map(m => m.calls), '#36B4BD'),
      report: [
        `1. 口径：模块 ${(mods.length ? mods.length + ' 个' : '全部')} · 健康基线 ${line} 次/周。`,
        `2. 低活跃/待推广模块 ${rows.length} 个，平均复用率 ${avgReuse}%。`,
        `3. 最低调用模块「${rows[0]?.module || '—'}」（${rows[0]?.calls ?? '—'} 次/周）。`,
        '4. 建议：按单位画像向低活跃单位定向推广 Top3 高频模块。',
      ],
    }
  }

  if (id === 'app_std_recommend') {
    const stage = form.value.stage || '验证阶段'
    const domains = form.value.domains || []
    const relLine = Number(form.value.relevanceLine ?? 90)
    const rows = (store.stdFiles || [])
      .filter(f => String(f.stage).includes(stage.replace('阶段', '')) && (!domains.length || domains.includes(f.domain)))
      .filter(f => Number(f.relevance) >= relLine)
      .sort((a, b) => b.relevance - a.relevance)
    return {
      ...empty,
      rows,
      columns: [
        { prop: 'code', label: '文件编号', width: 168 },
        { prop: 'title', label: '体系文件', minWidth: 230 },
        { prop: 'domain', label: '专业域', width: 110 },
        { prop: 'relevance', label: '相关度', width: 82, align: 'center' },
        { prop: 'citations', label: '引用次数', width: 90, align: 'center' },
        { prop: 'status', label: '状态', width: 96, align: 'center' },
      ],
      kpis: [
        { label: '推荐文件', value: rows.length, unit: '份', sub: stage },
        { label: '平均相关度', value: rows.length ? (rows.reduce((a, f) => a + Number(f.relevance || 0), 0) / rows.length).toFixed(1) : '—', unit: '%' },
        { label: '高相关（≥95）', value: rows.filter(f => Number(f.relevance) >= 95).length, unit: '份', tone: 'warning' },
        { label: '累计引用', value: rows.reduce((a, f) => a + Number(f.citations || 0), 0), unit: '次' },
      ],
      chartTitle: '推荐文件相关度分布',
      chart: barChart(rows.slice(0, 10).map(f => f.code.slice(-8)), rows.slice(0, 10).map(f => f.relevance), '#36B4BD'),
      report: [
        `1. 口径：${stage} · 专业域 ${(domains.length ? domains.join('/') : '全部')} · 相关度 ≥ ${relLine}。`,
        `2. 推荐体系文件 ${rows.length} 份，其中高相关 ${rows.filter(f => Number(f.relevance) >= 95).length} 份。`,
        `3. 首要推荐：${rows[0]?.code || '—'}《${rows[0]?.title || '—'}》。`,
        '4. 建议：将推荐清单随研制计划节点下发，并在合规检查表中引用对应条款。',
      ],
    }
  }

  if (id === 'app_rd_portrait') {
    const roles = form.value.unitRoles || []
    const callsLine = Number(form.value.callsLine ?? 400)
    const reuseLine = Number(form.value.reuseLine ?? 20)
    const rows = (store.userPortraits || [])
      .filter(p => !roles.length || roles.some(r => String(p.role).includes(r)))
      .filter(p => Number(p.weeklyCalls) >= callsLine && Number(p.reuseRate) >= reuseLine)
      .sort((a, b) => b.weeklyCalls - a.weeklyCalls)
    const avgReuse = rows.length ? (rows.reduce((a, p) => a + Number(p.reuseRate || 0), 0) / rows.length).toFixed(1) : '—'
    return {
      ...empty,
      rows,
      columns: [
        { prop: 'unit', label: '接入单位', minWidth: 170 },
        { prop: 'role', label: '研发角色', minWidth: 160 },
        { prop: 'activeUsers', label: '活跃用户', width: 96, align: 'center' },
        { prop: 'weeklyCalls', label: '周调用', width: 92, align: 'center' },
        { prop: 'reuseRate', label: '复用率', width: 88, align: 'center' },
        { prop: 'topTools', label: '高频模块', minWidth: 200 },
      ],
      kpis: [
        { label: '画像单位', value: rows.length, unit: '家', sub: `周调用 ≥ ${callsLine}` },
        { label: '活跃用户合计', value: rows.reduce((a, p) => a + Number(p.activeUsers || 0), 0), unit: '人' },
        { label: '周调用合计', value: rows.reduce((a, p) => a + Number(p.weeklyCalls || 0), 0), unit: '次', tone: 'warning' },
        { label: '平均复用率', value: avgReuse, unit: '%', sub: `下限 ${reuseLine}%` },
      ],
      chartTitle: '单位门户周调用量',
      chart: barChart(rows.map(p => p.unit.slice(0, 8)), rows.map(p => p.weeklyCalls), '#36B4BD'),
      report: [
        `1. 口径：角色 ${(roles.length ? roles.join('/') : '全部')} · 周调用 ≥ ${callsLine} · 复用率 ≥ ${reuseLine}%。`,
        `2. 命中 ${rows.length} 家单位，周调用合计 ${rows.reduce((a, p) => a + Number(p.weeklyCalls || 0), 0)} 次。`,
        `3. 高频刚需单位：${rows[0]?.unit || '—'}（复用率 ${rows[0]?.reuseRate ?? '—'}%）。`,
        '4. 建议：按画像结果向低复用单位定向推广标杆模块。',
      ],
    }
  }

  return empty
})

/* ---------------- 结果页区块接口：每个区块绑定各自的取数接口（7.2.2.3.3） ---------------- */
const apiSlotKey = ref('')
watch(
  resultSlots,
  (list) => {
    if (!list.some(s => s.slotKey === apiSlotKey.value)) apiSlotKey.value = list[0]?.slotKey || ''
  },
  { immediate: true },
)
const apiSlot = computed(
  () => resultSlots.value.find(s => s.slotKey === apiSlotKey.value) || resultSlots.value[0] || null,
)
const slotApiPath = (slot) =>
  slot?.apiPath || (slot ? `/api/apps/${appId.value}/result/${slot.slotKey}` : `/api/apps/${appId.value}/analyze`)
const apiPath = computed(() => slotApiPath(apiSlot.value))

const apiDraft = ref('')
const apiResponse = ref('')
const apiLogs = ref([])

const apiRequestPayload = () => {
  const slot = apiSlot.value
  if (!slot) return { appId: appId.value, scope: scopeText.value }
  const ds = store.getDatasetById(slot.datasetId)
  return {
    appId: appId.value,
    slotKey: slot.slotKey,
    componentId: slot.componentId,
    dataset: { id: ds?.id, name: ds?.name },
    metadata: slot.metadataKeys || [],
    params: slot.config || {},
    scope: scopeText.value,
  }
}

watch(
  () => [apiPath.value, artifactTab.value],
  () => {
    apiDraft.value = JSON.stringify(apiRequestPayload(), null, 2)
    apiResponse.value = ''
  },
  { immediate: true },
)

const sendApiCall = () => {
  const started = performance.now()
  const slot = apiSlot.value
  apiResponse.value = JSON.stringify(
    {
      code: 0,
      message: 'success',
      data: {
        slotKey: slot?.slotKey || 'app',
        componentId: slot?.componentId || null,
        count: result.value.rows.length,
        rows: result.value.rows.slice(0, 3),
      },
      runAt: lastRunAt.value || '尚未执行',
    },
    null,
    2,
  )
  apiLogs.value.unshift(
    `${new Date().toLocaleTimeString('zh-CN', { hour12: false })} · GET ${apiPath.value} · 200 · ${Math.max(12, Math.round(performance.now() - started + 16))}ms`,
  )
  ElMessage.success('区块接口已返回数据')
}

function barChart(categories, values, color) {
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 44, right: 16, top: 22, bottom: 46 },
    xAxis: { type: 'category', data: categories, axisLabel: { fontSize: 10, rotate: 26 } },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#ebeef5' } } },
    series: [{ type: 'bar', barMaxWidth: 26, itemStyle: { color, borderRadius: [3, 3, 0, 0] }, data: values }],
  }
}

const runJob = () => {
  mergeStepSelections()
  // 研发报告：执行 4 条数据编排（查询 → 大模型生成 → 写入 4 张报告表），并展示编排执行进度
  if (isRdReportApp.value) {
    runReportFlows()
    return
  }
  // 页面编排应用：执行页面配置绑定的编排流程，并展示编排执行过程
  if (isPageFlowApp.value) {
    runPageFlow()
    return
  }
  const resultAt = stages.value.findIndex(s => s.kind === 'result')
  jobRunning.value = true
  jobProgress.value = 20
  jobNo.value = `JOB-${Date.now().toString().slice(-8)}`
  jobLogs.value = [
    `[INFO] POST /api/apps/${appId.value}/analyze`,
    `[INFO] jobNo=${jobNo.value}`,
    `[INFO] dataset=${effectiveDatasetId.value} · model=${form.value.modelId || app.value?.boundModel || 'builtin'} · rules=${form.value.ruleIds.length}`,
    `[INFO] guidedSteps=${steps.value.length} · inputs=${filters.value.length}`,
  ]
  setTimeout(() => {
    jobProgress.value = 65
    jobLogs.value.push(`[INFO] scanning ${estimatedRows.value} · partitions=${selectedDataset.value?.partitions ?? '-'}`)
  }, 320)
  setTimeout(async () => {
    jobProgress.value = 100
    jobLogs.value.push(`[DONE] matched ${result.value.rows.length} ${config.value?.resultLabel || 'records'}`)
    lastRunAt.value = new Date().toLocaleString('zh-CN')
    jobRunning.value = false
    stageIndex.value = resultAt
    maxReached.value = Math.max(maxReached.value, resultAt)
    // 结果产出即同步业务优化建议到「决策建议与优化」台账
    await syncRecommendations()
    store.pushActivity({
      type: 'guided',
      title: `运行应用「${app.value?.name || appId.value}」`,
      detail: `${selectedDataset.value?.name || '—'} · ${scopeText.value} · 命中 ${result.value.rows.length} 项`,
    })
  }, 760)
}

const exportCsv = () => {
  const cols = result.value.columns
  const header = cols.map(c => c.label).join(',') + '\n'
  const body = result.value.rows
    .map(r => cols.map(c => `"${String(r[c.prop] ?? '').replace(/"/g, '""')}"`).join(','))
    .join('\n')
  const blob = new Blob(['\ufeff' + header + body], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `${app.value?.name || appId.value}_结果页.csv`
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('已导出结果页数据')
}

const exportReport = () => {
  const lines = [
    `# ${app.value?.name || appId.value} · 分析报告`,
    '',
    ...(result.value.report || []),
    '',
    `- 数据源：${selectedDataset.value?.name || '—'}`,
    `- 分析口径：${scopeText.value}`,
    `- 结果条数：${result.value.rows.length}`,
    `- 生成时间：${new Date().toLocaleString('zh-CN', { hour12: false })}`,
  ]
  const blob = new Blob([lines.join('\n')], { type: 'text/markdown;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `${app.value?.name || appId.value}_分析报告.md`
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('已导出分析报告')
}

/* ---------------- 业务优化建议：从结果对象自动提炼，逐条可转建议单 ---------------- */
const NAME_KEYS = ['objectName', 'title', 'fileName', 'module', 'docTitle', 'taskName', 'name', 'anomId', 'id']
const SCORE_KEYS = ['riskScore', 'review_days', 'matchScore', 'pages', 'weeklyCalls', 'relevance', 'reuseRate', 'reuse', 'calls']
const SCORE_LABEL = {
  riskScore: '风险分', review_days: '评审天数', matchScore: '匹配度', pages: '页数',
  weeklyCalls: '周调用', relevance: '相关度', reuseRate: '复用率', reuse: '复用指数', calls: '调用量',
}

const recommendations = computed(() => {
  const rows = result.value.rows || []
  const cols = result.value.columns || []
  if (!rows.length) return []
  const nameKey = NAME_KEYS.find(k => rows[0]?.[k] !== undefined)
    || cols?.find(c => typeof rows[0]?.[c.prop] === 'string')?.prop
  const scoreKey = SCORE_KEYS.find(k => rows[0]?.[k] !== undefined)
  const nameOf = (r) => (nameKey ? String(r[nameKey]) : '重点对象')
  const scoreText = (r) => (scoreKey ? `${SCORE_LABEL[scoreKey] || '关键值'} ${r[scoreKey]}` : '')
  const unit0 = rows[0]?.respUnit || rows[0]?.ownerUnit || rows[0]?.unit || ''
  const units = [...new Set(rows.map(r => r.respUnit).filter(Boolean))]

  return [
    {
      key: `${appId.value}:review`,
      action: `对本次${config.value?.resultLabel || '分析'}结果中的 ${Math.min(rows.length, 10)} 项重点对象开展专项复核`,
      priority: rows.length > 8 ? '高' : '中',
      signal: `本次口径命中 ${rows.length} 项${scoreKey ? `，头部对象 ${nameOf(rows[0])}（${scoreText(rows[0])}）` : ''}`,
      impact: '分析结果直接转为可跟踪的督办任务，避免结论停留在页面',
      unit: unit0 || app.value?.owner?.split('（')[0] || '应用责任单位',
      evidence: rows.slice(0, 5).map(r => `${nameOf(r)}${scoreText(r) ? ` · ${scoreText(r)}` : ''}`),
    },
    {
      key: `${appId.value}:supervise`,
      action: unit0
        ? `向「${unit0}」下发 T+5 天督办单并跟踪整改闭环`
        : '将结果按责任单位拆分下发督办并跟踪闭环',
      priority: '中',
      signal: unit0 ? `头部对象集中于该单位（${nameOf(rows[0])}）` : '结果对象分布跨多个责任单位',
      impact: 'T+5 督办使平均处置周期缩短约 30%',
      unit: '质量管理组',
      evidence: units.slice(0, 5).map(u => `责任单位：${u}`),
    },
    {
      key: `${appId.value}:threshold`,
      action: '对本次口径阈值做历史数据回测，评估收紧空间',
      priority: '中',
      signal: `口径：${scopeText.value}`,
      impact: '阈值收紧可提前识别长尾风险，减少漏报',
      unit: '数据治理组',
      evidence: [result.value.report?.[0], result.value.report?.[2]].filter(Boolean),
    },
  ]
})

const recScope = () => ({
  datasetId: effectiveDatasetId.value,
  metadata: [...(form.value.metadata || [])],
  appName: app.value?.name || appId.value,
  sources: pageConfig.value?.sources || null,
})

// 建议与结果一起生成：写入真实决策台账（同一应用 + 同一优化动作去重）
const mapDecisionRecord = (d) => ({
  id: d.decision_id,
  createdAt: d.creation_date || '',
  sourceType: d.source_type || '应用结果页下发',
  sourceAppId: d.source_app_id || '',
  datasetName: d.dataset_name || selectedDataset.value?.name || '',
  priority: d.priority || '中',
  targetUnit: d.target_unit || '',
  action: d.action_text || d.action || '',
  signal: d.signal || '',
  impact: d.impact || '',
  status: d.status || '待督办落实',
  ticketNo: d.ticket_no || '',
  scope: {
    datasetId: d.source_app_id === appId.value ? effectiveDatasetId.value : '',
    datasetName: d.dataset_name || selectedDataset.value?.name || '',
    appName: store.apps.find(a => a.id === d.source_app_id)?.name
      || (d.source_app_id === appId.value ? (app.value?.name || appId.value) : ''),
    threshold: form.value.threshold ?? 75,
    timeRange: '12m',
    metadata: [...(form.value.metadata || [])],
  },
})

const reloadDecisionRecords = async () => {
  const list = await appCenterApi.decisions({})
  if (Array.isArray(list)) {
    store.decisionRecords = list.map(mapDecisionRecord)
  }
}

const persistRecommendations = async (recs, fallbackUnit = '相关责任单位') => {
  if (!recs.length) return
  try {
    const existing = await appCenterApi.decisions({})
    const keys = new Set(
      (Array.isArray(existing) ? existing : [])
        .filter(d => d.source_app_id === appId.value)
        .map(d => d.action_text || d.action),
    )
    for (const rec of recs) {
      const action = rec.action || `针对「${rec.signal || '分析结果'}」开展专项优化`
      if (keys.has(action)) continue
      await appCenterApi.decisionCreate({
        sourceType: '应用结果页下发（查看建议）',
        sourceAppId: appId.value,
        datasetName: selectedDataset.value?.name || '',
        priority: rec.priority || '中',
        targetUnit: rec.unit || fallbackUnit,
        action,
        signal: rec.signal || '',
        impact: rec.impact || '',
      })
      keys.add(action)
    }
    await reloadDecisionRecords()
  } catch (err) {
    console.warn('[运行态] 建议写入真实台账失败，保留本地记录：', err?.message || err)
    store.saveRecommendationsToRecords(recs, selectedDataset.value?.name, fallbackUnit, recScope())
  }
}

const syncRecommendations = async () => {
  const recs = recommendations.value.map(r => ({
    priority: r.priority, action: r.action, signal: r.signal, impact: r.impact, unit: r.unit,
  }))
  if (!recs.length) return
  await persistRecommendations(recs, recommendations.value[0]?.unit)
}

// 结果页弹窗：查看本次分析产出的建议单（与台账同源）
const recDialogVisible = ref(false)
const appRecommendations = computed(() =>
  store.decisionRecords.filter(r =>
    r.scope?.appName === app.value?.name || r.scope?.datasetId === effectiveDatasetId.value),
)

/* ---------------- 前置表单条件按作用域（targetSlots）透传给结果页区块 ---------------- */
const fieldAppliesToSlot = (fieldKey, slot) => {
  const f = filters.value.find(x => x.key === fieldKey)
  if (!f) return false
  return !f.targetSlots?.length || f.targetSlots.includes(slot.slotKey)
}

const slotDatasetIdOf = (slot) => (slot.useCustomDataset && slot.datasetId ? slot.datasetId : effectiveDatasetId.value)

const slotTimeRangeOf = (slot) => {
  if (!fieldAppliesToSlot('dateWindow', slot)) return '12m'
  const w = form.value.dateWindow
  if (w === '近3个月') return '3m'
  if (w === '近6个月') return '6m'
  return '12m'
}

const slotMetadataOf = (slot) => {
  const meta = store.componentLibrary.find(c => c.id === slot.componentId)
  const required = [...(meta?.defaultMetadata || []), ...(meta?.requiredFields || [])]
  let base = slot.metadataKeys || []
  if (fieldAppliesToSlot('metadata', slot) && Array.isArray(form.value.metadata) && form.value.metadata.length) {
    base = form.value.metadata
  }
  return [...new Set([...base, ...required])]
}

const runtimeSlotOf = (slot) => {
  const nextCfg = { ...(slot.config || {}) }
  if (fieldAppliesToSlot('threshold', slot) && form.value.threshold !== undefined) {
    nextCfg.threshold = Number(form.value.threshold)
  } else if (fieldAppliesToSlot('callsLine', slot) && form.value.callsLine !== undefined) {
    nextCfg.threshold = Number(form.value.callsLine)
  }
  return { ...slot, config: nextCfg }
}

const slotRuntimeFiltersOf = (slot) => {
  const out = {}
  ;['planNodes', 'taskTypes', 'reviewTypes', 'impactScopes', 'reviewDaysLine', 'modules', 'roles'].forEach((k) => {
    if (fieldAppliesToSlot(k, slot) && form.value[k] !== undefined) {
      out[k] = form.value[k]
    }
  })
  return out
}

/* ---------------- 模式固化、依据溯源与趋势推演（What-If）交互闭环 ---------------- */
const isEngApp = computed(() => appId.value === 'app_eng_review')
const activeDomainData = computed(() => {
  if (appId.value === 'app_eng_review') return store.engReviewData
  if (appId.value === 'app_portal_ops') return store.portalOpsData
  return store.rdProcessData
})

const basisDialogVisible = ref(false)
const currentInsight = ref(null)
const allRiskDialogVisible = ref(false)
const riskLevelFilter = ref('全部')
const selectedRiskObj = ref(null)
const decisionDialogVisible = ref(false)
const insightConfigDialogVisible = ref(false)
const enabledInsightTypes = ref(['判别模式', '序列模式', '关联模式'])
const selectedStrategies = ref(['str_pre_alert', 'str_parallel_review'])

watch(activeDomainData, (d) => {
  if (d?.riskObjects?.length && !selectedRiskObj.value) {
    selectedRiskObj.value = d.riskObjects[0]
  }
}, { immediate: true })

const insightSampleColumns = computed(() => {
  const sample = currentInsight.value?.samples?.[0]
  if (!sample) return []
  const base = {
    task_id: '任务编号', project: '项目编号', node: '计划节点', type: '任务类型',
    level: '任务状态', score: '综合风险分',
    review_id: '评审单号', impact: '变更影响域', conclusion: '评审结论',
    session_id: '会话编号', unit_name: '用户单位', module: '访问模块', dwell_min: '驻留(分)', func_point: '功能点',
  }
  const anomaly = { anomId: '异常编号', type: '异常类型', field: '关联字段', reason: '异常原因', suggestion: '处理建议' }
  const labels = sample.anomId ? anomaly : base
  return Object.keys(sample).map(k => ({ key: k, label: labels[k] || k }))
})

const openBasisModal = (ins) => {
  if (!ins) return
  currentInsight.value = {
    id: ins.id,
    conclusion: ins.conclusion,
    ruleExpr: ins.ruleExpr || '',
    evidence: ins.evidence || '',
    fields: ins.fields || [],
    method: ins.method || '趋势基线对比与拐点检测',
    strength: ins.strength || ins.window || '',
    samples: ins.samples || [],
  }
  basisDialogVisible.value = true
}

const copyConclusion = async () => {
  try { await navigator.clipboard?.writeText(currentInsight.value?.conclusion || '') } catch { /* ignore */ }
  ElMessage.success('已复制洞察结论')
}

const dialogRiskObjects = computed(() => {
  const thr = Number(form.value.threshold ?? 75)
  const nodes = form.value.planNodes
  const all = (store.rdProcessData?.riskObjects || []).filter(o => {
    if (Number(o.riskScore ?? 0) < thr) return false
    if (Array.isArray(nodes) && nodes.length && !nodes.includes(o.category)) return false
    return true
  })
  return riskLevelFilter.value === '全部' ? all : all.filter(o => o.riskLevel === riskLevelFilter.value)
})

const engDialogRows = computed(() => {
  const raw = store.engReviewData?.changeSummary || []
  const minDays = Number(form.value.reviewDaysLine ?? 12)
  return raw.filter(r => !r.pass_flag || Number(r.review_days) >= minDays)
})

const jumpToRiskObj = (objId) => {
  const found = (store.rdProcessData?.riskObjects || []).find(o => o.id === objId)
  if (found) selectedRiskObj.value = found
  allRiskDialogVisible.value = true
}

// 从发现模式提取规则与生成流程弹窗
const solidifyDialogVisible = ref(false)
const solidifying = ref(false)
const pendingInsight = ref(null)
const solidifyPreview = ref({ accuracy: '94.2%', coverage: '87.5%', rawBacktest: null })
const solidifyForm = ref({
  ruleName: '',
  domain: '研发过程管理域',
  createFlow: true,
})

const openSolidifyModal = async (ins) => {
  if (!ins) return
  pendingInsight.value = ins
  solidifyForm.value = {
    ruleName: `${ins.type}规则：${(ins.cluster || ins.conclusion || '').slice(0, 18)}`,
    domain: config.value?.domain || app.value?.category || '研发过程管理域',
    createFlow: true,
  }
  solidifyPreview.value = { accuracy: '94.2%', coverage: '87.5%', rawBacktest: null }
  solidifyDialogVisible.value = true
  try {
    const bt = await mockApi.postAction('solidifyRule', {
      insightId: ins.id,
      expr: ins.ruleExpr || '',
    })
    if (bt?.backtest) {
      solidifyPreview.value = {
        ruleNo: bt.ruleNo,
        accuracy: `${(bt.backtest.accuracy * 100).toFixed(1)}%`,
        coverage: `${(bt.backtest.coverage * 100).toFixed(1)}%`,
        rawBacktest: bt.backtest,
      }
    }
  } catch { /* fallback to default preview */ }
}

const confirmSolidifyRule = () => {
  const ins = pendingInsight.value
  if (!ins) return
  solidifying.value = true
  const res = store.solidifyInsightToRule(ins, {
    ruleNo: solidifyPreview.value.ruleNo,
    ruleName: solidifyForm.value.ruleName,
    backtest: solidifyPreview.value.rawBacktest,
    domain: solidifyForm.value.domain,
    datasetId: effectiveDatasetId.value,
    createFlow: solidifyForm.value.createFlow,
  })
  store.pushActivity({
    type: 'solidify',
    title: `模式提取规则 ${res.rule.id}`,
    detail: `${res.rule.name} · 准确率 ${res.rule.accuracy}${res.flow ? ` · 已生成流程 ${res.flow.id}` : ''}`,
  })
  solidifying.value = false
  solidifyDialogVisible.value = false
  ElNotification({
    title: res.created ? `已提取规则 ${res.rule.id}` : `规则 ${res.rule.id} 已在库中`,
    message: res.flow
      ? `已存入规则资产库（准确率 ${res.rule.accuracy}），并同步生成可视化规则流程草稿「${res.flow.name}」`
      : `已存入规则资产库（准确率 ${res.rule.accuracy} · 覆盖率 ${res.rule.coverage}），可在应用区块中直接勾选调用`,
    type: 'success',
    duration: 4500,
  })
}

const simulatedAvgDays = computed(() => {
  const list = activeDomainData.value?.whatIfStrategies || []
  const drop = list.filter(s => selectedStrategies.value.includes(s.id)).reduce((acc, s) => acc + s.reduceDays, 0)
  return Math.max(5.6, Number((11.4 - drop).toFixed(1)))
})

const simulatedIntercept = computed(() => {
  const list = activeDomainData.value?.whatIfStrategies || []
  return list.filter(s => selectedStrategies.value.includes(s.id)).reduce((acc, s) => acc + s.interceptLift, 0)
})

const whatIfChartOption = computed(() => {
  const t = activeDomainData.value?.metricTrend || store.rdProcessData?.metricTrend
  if (!t) return {}
  const list = activeDomainData.value?.whatIfStrategies || store.rdProcessData?.whatIfStrategies || []
  const chosen = list.filter(s => selectedStrategies.value.includes(s.id))
  const g1 = chosen.reduce((a, s) => a + s.reduceMonthly[0], 0)
  const g2 = chosen.reduce((a, s) => a + s.reduceMonthly[1], 0)
  const g3 = chosen.reduce((a, s) => a + s.reduceMonthly[2], 0)
  const actual = t.onTimeRate || []
  const last = Number(actual[actual.length - 1] ?? 74.1)
  const future = ['27-01', '27-02', '27-03']
  const months = [...t.months, ...future]
  const pad = arr => [...arr, ...Array(months.length - arr.length).fill(null)]
  const forecast = [...Array(t.months.length - 1).fill(null), last,
    Number((last - 0.7).toFixed(1)), Number((last - 1.4).toFixed(1)), Number((last - 2.1).toFixed(1))]
  const optimized = [...Array(t.months.length - 1).fill(null), last,
    Number(Math.min(95, last + g1).toFixed(1)),
    Number(Math.min(95, last + g2).toFixed(1)),
    Number(Math.min(95, last + g3).toFixed(1))]
  return {
    tooltip: { trigger: 'axis' },
    legend: { top: 0, data: ['实测按期率', '考核基线', '未干预预测', '优化策略推演'], textStyle: { fontSize: 11 } },
    grid: { left: 40, right: 20, top: 36, bottom: 26 },
    xAxis: { type: 'category', data: months, axisLabel: { fontSize: 10.5 } },
    yAxis: { type: 'value', min: 60, max: 90, name: '%', nameTextStyle: { fontSize: 11 }, splitLine: { lineStyle: { color: '#ebeef5' } } },
    series: [
      { name: '实测按期率', type: 'line', smooth: true, symbolSize: 5, lineStyle: { color: '#36B4BD', width: 2.2 }, itemStyle: { color: '#36B4BD' }, data: pad(actual) },
      { name: '考核基线', type: 'line', symbol: 'none', lineStyle: { color: '#909399', type: 'dotted' }, data: pad(t.baselineLow || []) },
      { name: '未干预预测', type: 'line', symbol: 'none', lineStyle: { color: '#f56c6c', type: 'dashed', width: 2 }, itemStyle: { color: '#f56c6c' }, data: forecast },
      { name: '优化策略推演', type: 'line', lineStyle: { color: '#e6a23c', width: 2.5 }, itemStyle: { color: '#e6a23c' }, data: optimized },
    ],
  }
})

const saveWhatIfDecisions = async () => {
  const recs = activeDomainData.value?.diagnosisText?.recommendations || store.rdProcessData?.diagnosisText?.recommendations || []
  if (!recs.length) {
    ElMessage.warning('当前暂无可下发的优化建议')
    return
  }
  await persistRecommendations(recs, '飞控系统研究所 / 协同单位')
  decisionDialogVisible.value = false
  ElMessage.success('已将趋势推演生成的优化建议下发至「决策建议与优化」闭环台账')
}

const openResultPage = () => router.push(`/bdac_app/result/${appId.value}`)
const openConfig = () =>
  router.push({ path: '/bdac_analysis/bdac_app_configurator', query: { themeId: app.value?.themeId, appId: appId.value } })
</script>

<style scoped>
.app-runtime-page {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: var(--art-full-height);
}

.app-runtime-page>.h-panel {
  flex: 1 0 auto;
}

.ar-identity {
  padding: 12px 14px;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.ari-title {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.ari-title h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #323251;
}

.ari-sub {
  margin-top: 4px;
  font-size: 12.5px;
  color: #606266;
  line-height: 1.5;
}

.ari-meta {
  margin-top: 5px;
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  font-size: 11.5px;
  color: #909399;
}

.ari-right {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.ar-wizard-card {
  padding: 10px 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.ar-guide {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  border: 1px dashed #c2e8eb;
  border-radius: 6px;
  background: #f7fbfb;
}

.arg-tag {
  flex-shrink: 0;
}

.arg-text {
  flex: 1;
  font-size: 12px;
  color: #606266;
  line-height: 1.5;
}

.arg-step {
  flex-shrink: 0;
  font-size: 11.5px;
  color: #a8abb2;
}

.ar-step-no {
  font-size: 11.5px;
  color: #a8abb2;
}

.ar-step-tip {
  margin-bottom: 8px;
  padding: 8px 10px;
  border-left: 3px solid #36B4BD;
  border-radius: 4px;
  background: #f7fbfb;
  font-size: 12px;
  color: #606266;
  line-height: 1.6;
}

.ar-step-ctx {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-bottom: 12px;
  font-size: 11.5px;
  color: #909399;
}

.ar-hint {
  margin-left: 8px;
  font-size: 11.5px;
  font-weight: 400;
  color: #a8abb2;
}

.ar-sub-h {
  font-size: 12.5px;
  font-weight: 600;
  color: #323251;
  margin-bottom: 8px;
}

.ar-empty {
  padding: 16px;
  text-align: center;
  font-size: 12px;
  color: #a8abb2;
}

.ar-step1 {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 1.25fr 1fr;
  gap: 10px;
}

.ar-scope-kpis {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}

.sk-box {
  padding: 10px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fafbfc;
  display: flex;
  flex-direction: column;
  gap: 3px;
  font-size: 11.5px;
  color: #7987a1;
}

.sk-box strong {
  font-size: 15.5px;
  color: #303133;
}

.sk-box strong.is-danger {
  color: #f56c6c;
}

.ar-step2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.ar-model-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.ar-model-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 10px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fafbfc;
  cursor: pointer;
}

.ar-model-item.is-active {
  border-color: #36B4BD;
  background: #f2fbfb;
}

.arm-name {
  font-size: 12.5px;
  color: #303133;
}

.arm-meta {
  font-size: 11px;
  color: #909399;
  margin-top: 2px;
}

.ar-locked-model {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px;
  border: 1px dashed #c2e8eb;
  border-radius: 6px;
  background: #f2fbfb;
  font-size: 12.5px;
  color: #2b9097;
}

.ar-rule-checks {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.ar-rule-item {
  padding: 8px 10px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fafbfc;
}

.ar-rule-expr {
  display: block;
  margin: 3px 0 0 24px;
  font-size: 11px;
  color: #2b9097;
  word-break: break-all;
}

.ar-footer {
  margin-top: 14px;
  display: flex;
  gap: 8px;
}

.ar-console {
  margin-top: 12px;
  padding: 12px;
  border-radius: 6px;
  background: #1e293b;
  color: #e2e8f0;
  font-family: monospace;
  font-size: 12px;
  line-height: 1.8;
}

.ar-head-ops {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}


.ar-slot-wrap {
  margin: 4px 0 12px;
}

.ar-slot-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
  font-size: 12.5px;
  font-weight: 600;
  color: #323251;
}

.ar-slot-grid {
  display: grid;
  grid-template-columns: repeat(24, 1fr);
  gap: 10px;
}

.ar-slot-12 {
  grid-column: span 12;
  display: flex;
  flex-direction: column;
}

.ar-slot-24 {
  grid-column: span 24;
  display: flex;
  flex-direction: column;
}

/* 同一行的区块面板拉伸到等高，消除矮卡片下方突然出现的空白 */
.ar-slot-12> :deep(.widget-panel),
.ar-slot-24> :deep(.widget-panel) {
  flex: 1 1 auto;
}

@media (max-width: 1360px) {
  .ar-slot-12 {
    grid-column: span 24;
  }
}

.ar-res-split {
  display: grid;
  grid-template-columns: 0.85fr 1.35fr;
  gap: 12px;
}

.ar-chart-box,
.ar-table-box {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  padding: 10px;
  background: #fafbfc;
  min-width: 0;
}

.ar-api-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: #606266;
  padding: 8px 10px;
  border: 1px solid var(--el-border-color-lighter);
  border-bottom: none;
  border-radius: 6px 6px 0 0;
  background: #fafbfc;
}

.ar-api-body {
  margin: 0;
  padding: 12px;
  max-height: 320px;
  overflow: auto;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #1e293b;
  color: #cbd5e1;
  font-size: 11.5px;
  line-height: 1.7;
}

.ar-api-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.ar-api-editor :deep(.el-textarea__inner) {
  font-family: monospace;
  font-size: 11.5px;
  line-height: 1.7;
}

.ar-api-logs {
  display: flex;
  flex-direction: column;
  gap: 2px;
  max-height: 96px;
  overflow: auto;
  padding: 8px 10px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fafbfc;
}

.ar-api-log-line {
  font-family: monospace;
  font-size: 11px;
  color: #606266;
}

.ar-api-log-empty {
  font-size: 11.5px;
  color: #a8abb2;
}

.ar-report {
  padding: 12px 14px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fafbfc;
}

.ar-report-line {
  font-size: 12.5px;
  line-height: 1.9;
  color: #303133;
}

.ar-report-foot {
  margin-top: 8px;
  font-size: 11px;
  color: #a8abb2;
}

.ar-basis-box {
  padding: 12px;
  background: #fafbfc;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  margin-bottom: 10px;
}
.ar-basis-row {
  display: flex;
  gap: 8px;
  margin-bottom: 6px;
  font-size: 13px;
}
.ar-basis-row .b-label {
  width: 88px;
  color: #7987a1;
  flex-shrink: 0;
}
.ar-rule-code {
  display: block;
  width: 100%;
  padding: 6px 10px;
  border-radius: 4px;
  background: #f6f8fa;
  border: 1px solid var(--el-border-color-lighter);
  font-size: 12px;
  color: #206c71;
}
.ar-bt-chips {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.ar-flow-preview {
  margin-top: 8px;
  padding: 10px 12px;
  border-radius: 6px;
  border: 1px dashed #9fdadd;
  background: #f4fbfb;
}
.afp-title {
  font-size: 12px;
  color: #2b9097;
  font-weight: 600;
  margin-bottom: 8px;
}
.afp-chain {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}
.afp-node {
  flex: 1;
  min-width: 120px;
  padding: 7px 9px;
  border-radius: 5px;
  border: 1px solid #d5e8ea;
  background: #ffffff;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.afp-node.is-rule {
  border-color: #36B4BD;
  background: #eaf7f8;
}
.afp-tag {
  font-size: 11px;
  color: #7987a1;
}
.afp-node strong {
  font-size: 12px;
  color: #323251;
}
.afp-arrow {
  color: #36B4BD;
  font-weight: 700;
}

.ar-whatif-grid {
  display: grid;
  grid-template-columns: 1fr 1.25fr;
  gap: 14px;
  margin-bottom: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}
.wi-sec-h {
  font-size: 13px;
  font-weight: 600;
  color: #323251;
  margin-bottom: 8px;
}
.wi-checks {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.wi-check-item {
  padding: 8px 10px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fafbfc;
}
.wi-check-sub {
  font-size: 11.5px;
  color: #7987a1;
  margin-left: 24px;
  margin-top: 2px;
}
.wi-metrics {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  margin-top: 10px;
}
.wim-box {
  padding: 8px 10px;
  border: 1px solid #c2e8eb;
  background: #eaf7f8;
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-size: 12px;
}
.wim-box strong {
  font-size: 14.5px;
}
.ar-decision-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.ar-decision-item {
  padding: 8px 10px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fafbfc;
}
.dec-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
  font-size: 13px;
}
.dec-meta {
  font-size: 12px;
  color: #606266;
}
.ar-risk-drawer {
  margin-top: 12px;
  padding: 12px;
  border-radius: 6px;
  background: #eaf7f8;
  border: 1px solid #c2e8eb;
}
.rd-title {
  font-size: 13.5px;
  font-weight: 600;
  color: #323251;
  margin-bottom: 8px;
}
.rd-grid {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 14px;
}
.rd-sub {
  font-size: 12px;
  font-weight: 500;
  color: #2b9097;
  margin-bottom: 4px;
}
.rd-list {
  margin: 0;
  padding-left: 18px;
  font-size: 12.5px;
  line-height: 1.6;
}
.rd-anom {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.6;
}
</style>
