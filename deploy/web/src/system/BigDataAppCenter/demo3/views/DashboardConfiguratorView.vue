<template>
  <div class="cfg-page" v-if="activeTheme">
    <div class="cfg-title-bar">
      <div class="ctb-left">
        <h2>应用与页面配置</h2>
        <el-tag size="small" type="info" effect="plain">{{ boundApp?.status || '未绑定应用' }}</el-tag>
      </div>
    </div>
    <div class="cfg-workbench">
      <!-- 左栏：业务分析应用列表 -->
      <aside class="art-card cfg-theme-sidebar">
        <div class="ts-header">
          <span class="ts-title">应用清单</span>
          <el-button size="small" class="btn-outline-primary" icon="Plus" @click="newThemeDialogVisible = true">
            新建
          </el-button>
        </div>

        <div class="ts-list">
          <div v-for="app in appList" :key="app.id" class="ts-item" :class="{ 'is-active': app.id === boundApp?.id }"
            @click="selectApp(app)">
            <div class="ts-item-name">{{ app.name }}</div>
            <div class="ts-item-sub">{{ app.category }} · {{ app.status }}</div>
          </div>
        </div>

        <div class="ts-lifecycle-card" v-if="boundApp">
          <div class="lc-h">应用状态与版本</div>
          <div class="lc-r"><span>当前版本</span><strong>{{ boundApp.version }}</strong></div>
          <div class="lc-r">
            <span>状态</span>
            <el-tag size="small" :type="statusTagType(boundApp.status)">{{ boundApp.status }}</el-tag>
          </div>
          <div class="lc-r">
            <span>运行测试</span>
            <el-tag size="small" effect="plain" :type="boundApp.testPassed ? 'success' : 'info'">
              {{ boundApp.testPassed ? '已通过' : '未测试' }}
            </el-tag>
          </div>
          <div class="lc-btns">
            <el-button size="small" class="btn-outline-primary" @click="runAppTest">运行测试</el-button>
            <el-button size="small" :disabled="!boundApp.testPassed || boundApp.status !== '草稿'"
              @click="submitForReview">
              提交审核
            </el-button>
          </div>
          <div class="lc-btns" style="margin-top:6px;">
            <el-button size="small" type="primary" @click="publishVersion">
              发布+0.1
            </el-button>
            <el-button size="small" :disabled="boundApp.status !== '已发布'" @click="rollbackVersion">版本回退</el-button>
          </div>
          <div class="lc-btns" style="margin-top:6px;">
            <el-button size="small" @click="openPermission">访问权限</el-button>
            <el-button size="small" @click="changelogVisible = true">变更记录</el-button>
          </div>
          <el-button v-if="boundApp.status !== '已停用'" size="small" class="lc-full" @click="offlineApp">停用应用</el-button>
          <el-button v-else size="small" type="success" class="lc-full" @click="onlineApp">启用应用</el-button>
          <el-button size="small" type="danger" plain icon="Delete" class="lc-full" style="margin-left: 0"
            @click="removeApp">删除应用</el-button>
        </div>
      </aside>

      <!-- 中栏：实时所见即所得模板预览区 -->
      <section class="art-card cfg-preview-stage">
        <!-- 与运行态一致的应用页面流程条：表单页 → 步骤页 × N → 结果页 -->
        <div class="preview-flow">
          <PageFlowBar :items="flowItems" :active="flowActive" @select="selectFlow" />
        </div>
        <div class="preview-toolbar">
          <div class="pt-left">
            <span class="pt-label">尺寸：</span>
            <el-radio-group v-model="previewWidthMode" size="small">
              <el-radio-button value="full">自适应</el-radio-button>
              <el-radio-button value="1440">1440 × 900</el-radio-button>
              <el-radio-button value="1280">1280 × 800</el-radio-button>
            </el-radio-group>
          </div>
          <div class="pt-right">
            <el-button size="small" type="primary" icon="Monitor" @click="openRuntimePage">
              预览应用页面
            </el-button>
          </div>
        </div>

        <div class="preview-canvas-wrap">
          <div class="preview-frame" :style="previewFrameStyle">
            <div class="sim-page-header">
              <div class="sim-brand">
                <span class="sim-dot"></span>
                <strong>大数据分析系统 · {{ boundApp?.name }}</strong>
                <el-tag size="small" type="info">
                  {{ configTab === 'steps' ? `步骤 ${selectedStepIndex + 1} · 表单引导` : '结果页' }}
                </el-tag>
              </div>
              <div class="sim-meta">
                <span v-if="configTab === 'result'">
                  已绑定能力：{{ sourceTags.join(' / ') }}
                </span>
                <span v-else>应用版本：{{ boundApp?.version }} · 共 {{ pageSummary(boundApp).steps }} 个引导步骤 / {{
                  pageSummary(boundApp).fields }} 个表单字段</span>
              </div>
            </div>

            <!-- 步骤与表单引导预览：业务人员只填写当前步骤的表单条件，无需关心底层模型与规则 -->
            <div v-if="configTab === 'steps'" class="sim-config-body">
              <template v-if="previewStep">
                <div class="sv-head">
                  <span class="sv-title">步骤 {{ selectedStepIndex + 1 }} · {{ previewStep.title }}</span>
                  <span class="sv-no">第 {{ selectedStepIndex + 1 }} / {{ pageConfig?.steps?.length || 0 }} 步</span>
                </div>
                <div class="sv-tip">{{ previewStep.desc || '填写本步骤的业务条件，完成后进入下一步。' }}</div>

                <div v-if="previewStepFields.length" class="sv-form-preview">
                  <div v-for="f in previewStepFields" :key="f.key" class="sf-item">
                    <div class="sf-label" style="display:flex; align-items:center; justify-content:space-between; gap:8px;">
                      <span>{{ f.label }}<em v-if="f.required"> *</em></span>
                      <el-tag size="small" :type="f.targetSlots?.length ? 'warning' : 'info'" effect="plain">
                        {{ fieldScopeLabel(f) }}
                      </el-tag>
                    </div>
                    <el-checkbox-group v-if="f.type === 'checkbox'" :model-value="f.default || []" disabled>
                      <el-checkbox v-for="o in f.options" :key="o.value" :value="o.value">{{ o.label }}</el-checkbox>
                    </el-checkbox-group>
                    <el-radio-group v-else-if="f.type === 'radio'" :model-value="f.default" disabled>
                      <el-radio v-for="o in f.options" :key="o.value" :value="o.value">{{ o.label }}</el-radio>
                    </el-radio-group>
                    <div v-else-if="f.type === 'metadata'" class="sf-meta">运行时从元数据字典选择输出字段</div>
                    <el-select v-else-if="f.type === 'select'" :model-value="f.default" disabled style="width: 100%"
                      placeholder="未设置默认值">
                      <el-option v-for="o in f.options" :key="o.value" :label="o.label" :value="o.value" />
                    </el-select>
                    <el-slider v-else-if="f.type === 'slider'" :model-value="Number(f.default ?? 0)" disabled />
                    <el-input v-else :model-value="String(f.default ?? '')" disabled />
                  </div>
                </div>
                <div v-else class="sim-empty">
                  本步骤未分配表单字段（将作为业务口径确认页展示），可在右侧勾选或新增表单字段。
                </div>

                <div class="sim-output">
                  <span>提交后后台自动触发结果页各区块能力：</span>
                  <el-tag v-for="s in sourceTags" :key="s" size="small" effect="plain">{{ s }}</el-tag>
                  <span style="margin-left: 8px;">输出形态：</span>
                  <el-tag v-for="t in outputTags" :key="t" size="small" type="success" effect="plain">{{ t }}</el-tag>
                </div>

                <div class="sv-footer">
                  <el-button v-if="selectedStepIndex > 0" size="small" disabled>上一步</el-button>
                  <el-button v-if="previewStep.skippable" size="small" disabled>跳过此步</el-button>
                  <el-button size="small" type="primary" disabled>
                    {{ selectedStepIndex >= (pageConfig?.steps?.length || 1) - 1 ? '开始分析并查看结果' : '下一步' }}
                  </el-button>
                </div>
              </template>
              <div v-else class="sim-empty">
                该应用还没有引导步骤，点击右侧「按应用生成默认步骤」即可生成业务表单引导页。
              </div>
            </div>

            <!-- 结果页预览：按当前配置应用自己的槽位装配，专项应用展示其真实业务产出 -->
            <div v-else class="sim-slots-grid">
              <div v-for="slot in previewSlots" :key="slot.slotKey" class="slot-dropzone" :class="[
                slot.span === 12 ? 'span-12' : 'span-24',
                { 'is-selected': selectedSlotKey === slot.slotKey }
              ]" @click="selectedSlotKey = slot.slotKey">
                <div class="slot-corner-badge" :class="{ 'is-selected': selectedSlotKey === slot.slotKey }">
                  {{ slot.slotLabel }}
                </div>
                <AnalysisWidgetRenderer :slot-config="slot" :preview-mode="true" time-range="12m" />
              </div>
              <template v-if="!previewSlots.length && dedicatedResult">
                <!-- 专属结果页：每个应用的结构与区块内容各不相同（不做统计卡片） -->
                <div v-for="(sec, i) in dedicatedResult.sections" :key="sec.key" class="slot-dropzone sim-ded-block"
                  :class="sec.span === 12 ? 'span-12' : 'span-24'">
                  <div class="slot-corner-badge">{{ sec.slotLabel }}</div>
                  <div class="sdb-head">
                    <span class="sdb-title">{{ sec.label }}</span>
                    <span class="sdb-sub">{{ sec.sub }}</span>
                  </div>

                  <!-- 明细清单 -->
                  <el-table v-if="sec.kind === 'table' && sec.rows.length" :data="sec.rows" size="small"
                    max-height="220" style="width: 100%">
                    <el-table-column v-for="c in sec.columns" :key="c.prop" :prop="c.prop" :label="c.label"
                      :width="c.width" :min-width="c.minWidth" show-overflow-tooltip>
                      <template v-if="c.tag" #default="{ row }">
                        <el-tag size="small" :type="c.tag(row)" effect="plain">{{ row[c.prop] }}</el-tag>
                      </template>
                    </el-table-column>
                  </el-table>
                  <div v-else-if="sec.kind === 'table'" class="sim-empty">暂无结果明细，完成一次分析后自动生成</div>

                  <!-- 提炼结论 / 推荐依据：从结果数据中得出的有价值信息（7.2.2.1.1 发现模式与趋势） -->
                  <div v-else-if="sec.kind === 'insights'" class="sd-insights">
                    <div v-for="(ins, j) in sec.items" :key="j" class="sd-insight">
                      <el-tag size="small" :type="j === 0 ? 'warning' : 'info'" effect="plain">{{ ins.tag }}</el-tag>
                      <div class="sdi-body">
                        <div class="sdi-title">{{ ins.title }}</div>
                        <div class="sdi-text">{{ ins.text }}</div>
                      </div>
                    </div>
                  </div>

                  <!-- 标签分布：画像类应用的标签统计 -->
                  <div v-else-if="sec.kind === 'tags'" class="sd-tags">
                    <div v-for="(t, j) in sec.items" :key="j" class="sd-tag-row">
                      <el-tag size="small" :type="t.tone || 'info'" effect="plain">{{ t.name }}</el-tag>
                      <strong>{{ t.count }}</strong>
                      <span class="sdt-unit">{{ t.unit }}</span>
                      <span class="sdt-units">{{ t.units }}</span>
                    </div>
                  </div>
                </div>
                <div class="sd-note" style="grid-column: 1 / -1;">{{ dedicatedResult.note }}</div>
              </template>
              <div v-else-if="!previewSlots.length" class="sim-empty" style="grid-column: 1 / -1;">
                该应用还没有可预览的结果产物；先在右侧绑定数据源与成果来源，或到运行态完成一次分析。
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 右栏：模板选择 + 模型绑定 + 区块内容装配 -->
      <aside class="art-card cfg-inspector">
        <div class="ins-top-bar">
          <div>
            <div class="ins-title">{{ boundApp?.name }} · 页面配置</div>
          </div>
          <el-button type="primary" size="small" @click="saveAll">保存草稿</el-button>
        </div>

        <el-scrollbar class="ins-scroll">
          <div class="ins-body">
            <!-- 与运行态一致的页面流程条（窄版） -->
            <div class="ins-section">
              <PageFlowBar :items="flowItems" :active="flowActive" size="small" @select="selectFlow" />
            </div>

            <!-- 引导步骤与表单字段配置：每一步由业务引导说明 + 该步包含的表单字段组成 -->
            <div class="ins-section" v-if="configTab === 'steps'">
              <div class="ins-sec-head">
                <span class="sec-title">引导步骤编排（{{ pageConfig?.steps?.length || 0 }} 步）</span>
                <el-button size="small" class="btn-outline-primary" @click="addStep">添加步骤</el-button>
              </div>
              <div class="ins-hint">
                业务用户按此处配置的步骤依次填写条件并提交分析；底层模型、规则与数据集统一在「结果页」各区块内绑定，不对业务用户暴露技术细节。
              </div>
              <div v-if="!(pageConfig?.steps || []).length" class="ins-empty">
                <span>该应用还没有引导步骤</span>
                <el-button link size="small" type="primary" @click="restoreDefaultSteps">按应用生成默认步骤</el-button>
              </div>
              <div v-for="(s, idx) in pageConfig?.steps || []" :key="idx"
                :class="['cfg-field-card', { 'is-active': idx === selectedStepIndex }]"
                @click="selectedStepIndex = idx">
                <div class="cfc-head">
                  <span>步骤 {{ idx + 1 }} · {{ s.title || '未命名步骤' }}</span>
                  <el-button link size="small" type="danger" :disabled="(pageConfig?.steps || []).length <= 1"
                    @click.stop="removeStep(idx)">删除</el-button>
                </div>
                <el-form label-position="top" size="small">
                  <el-form-item label="步骤名称"><el-input v-model="s.title" /></el-form-item>
                  <el-form-item label="业务引导说明（运行态显示在步骤顶部）">
                    <el-input v-model="s.desc" type="textarea" :rows="2" placeholder="说明这一步需要业务人员填写或确认什么" />
                  </el-form-item>
                  <el-form-item label="本步骤包含的表单字段">
                    <el-select v-model="s.fieldKeys" multiple collapse-tags clearable style="width: 100%"
                      placeholder="留空则本步作为业务口径确认页">
                      <el-option v-for="f in pageConfig?.form?.fields || []" :key="f.key"
                        :label="`${f.label}（${f.type}）`" :value="f.key" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="允许用户跳过本步"><el-switch v-model="s.skippable" /></el-form-item>
                </el-form>
              </div>
              <el-button v-if="(pageConfig?.steps || []).length" size="small" class="btn-outline-primary"
                style="margin-top: 8px;" @click="restoreDefaultSteps">按应用重置为默认步骤</el-button>
            </div>

            <!-- 当前步骤的表单字段详细定义 -->
            <div class="ins-section" v-if="configTab === 'steps' && previewStep">
              <div class="ins-sec-head">
                <span class="sec-title">步骤 {{ selectedStepIndex + 1 }} · 表单字段定义</span>
                <el-button size="small" class="btn-outline-primary" @click="addFieldToCurrentStep">新增字段</el-button>
              </div>
              <div v-for="f in previewStepFields" :key="f.key" class="cfg-field-card">
                <div class="cfc-head">
                  <span>{{ f.label }}</span>
                  <el-button link size="small" type="danger" @click="removeFieldByKey(f.key)">删除</el-button>
                </div>
                <el-form label-position="top" size="small">
                  <el-form-item label="字段名称"><el-input v-model="f.label" /></el-form-item>
                  <el-form-item label="控件类型">
                    <el-select v-model="f.type" style="width: 100%">
                      <el-option label="多选" value="checkbox" />
                      <el-option label="单选" value="radio" />
                      <el-option label="下拉" value="select" />
                      <el-option label="数值滑块" value="slider" />
                      <el-option label="文本输入" value="input" />
                      <el-option label="元数据字段" value="metadata" />
                    </el-select>
                  </el-form-item>
                  <el-form-item v-if="['checkbox', 'radio', 'select'].includes(f.type)" label="选项（逗号分隔）">
                    <el-input :model-value="optionsText(f)" @update:model-value="(v) => setOptions(f, v)" />
                  </el-form-item>
                  <el-form-item label="默认值">
                    <el-input :model-value="Array.isArray(f.default) ? f.default.join(',') : String(f.default ?? '')"
                      @update:model-value="(v) => f.default = Array.isArray(f.default) ? v.split(/[,，]/).filter(Boolean) : v" />
                  </el-form-item>
                  <el-form-item label="是否必填"><el-switch v-model="f.required" /></el-form-item>
                  <el-form-item v-if="!isDedicatedApp && previewSlots.length" label="生效范围（留空 = 全部结果区块）">
                    <el-select v-model="f.targetSlots" multiple collapse-tags clearable style="width: 100%"
                      placeholder="全部结果区块生效">
                      <el-option v-for="slot in previewSlots" :key="slot.slotKey"
                        :label="slot.customTitle || slot.slotLabel" :value="slot.slotKey" />
                    </el-select>
                  </el-form-item>
                </el-form>
              </div>
              <div v-if="!previewStepFields.length" class="ins-empty">
                <span>当前步骤暂无表单字段，可点击上方「新增字段」或从步骤卡片勾选已有字段。</span>
              </div>
            </div>

            <!-- 专属结果页应用的成果来源（装配式应用直接在下方各个区块内绑定，避免重复配置） -->
            <div class="ins-section" v-if="pageConfig && configTab === 'result' && isDedicatedApp">
              <div class="ins-sec-head">
                <span class="sec-title">专属页面 · 成果来源绑定</span>
                <span class="sec-code">{{ sourceTags.join(' / ') }}</span>
              </div>
              <el-form label-position="top" size="small">
                <el-form-item label="① 数据分析成果 · 数据集">
                  <el-select v-model="pageConfig.sources.analytics.datasetId" style="width: 100%">
                    <el-option v-for="d in store.datasets" :key="d.id" :label="d.name" :value="d.id" />
                  </el-select>
                </el-form-item>
                <el-form-item label="② 规则结果 · 规则集">
                  <el-select v-model="pageConfig.sources.rules.ruleIds" multiple collapse-tags style="width: 100%">
                    <el-option v-for="r in store.ruleAssets" :key="r.id" :label="`${r.name}（${r.id}）`" :value="r.id" />
                  </el-select>
                </el-form-item>
                <el-form-item label="③ 模型预测 · 已发布模型">
                  <el-select v-model="pageConfig.sources.model.modelId" clearable style="width: 100%" @change="onModelChange">
                    <el-option v-for="m in publishedModels" :key="m.id" :label="`${m.name} (${m.version})`"
                      :value="m.id" />
                  </el-select>
                </el-form-item>
                <el-form-item label="④ 文本处理成果 · 能力">
                  <el-select v-model="pageConfig.sources.text.capability" clearable style="width: 100%"
                    placeholder="未接入">
                    <el-option v-for="t in TEXT_CAPABILITIES" :key="t.value" :label="t.label" :value="t.value" />
                  </el-select>
                </el-form-item>
              </el-form>
            </div>

            <div class="ins-section" v-if="pageConfig && configTab === 'result'">
              <div class="ins-sec-head">
                <span class="sec-title">应用默认数据源与输出形态</span>
                <span class="sec-code">{{ outputTags.join(' / ') }}</span>
              </div>
              <el-form label-position="top" size="small" style="margin-top: 6px;">
                <el-form-item v-if="!isDedicatedApp && activeTheme" label="应用默认主数据集（各区块默认沿用）">
                  <el-select :model-value="activeTheme.datasetId" style="width: 100%"
                    @change="onAppPrimaryDatasetChange">
                    <el-option v-for="ds in appPrimaryDatasetOptions" :key="ds.id"
                      :label="`${ds.name}（${ds.version || 'v1'}）`" :value="ds.id" />
                  </el-select>
                </el-form-item>
                <el-form-item label="报告模板名称">
                  <el-input v-model="pageConfig.result.outputs.report.template" />
                </el-form-item>
                <el-form-item label="页面编排流程">
                  <el-select v-model="pageConfig.result.orchestrationFlowId" clearable filterable
                    style="width: 100%" placeholder="选择数据编排中已发布的流程">
                    <el-option v-for="f in publishedFlowOptions" :key="f.flow_id"
                      :label="`${f.flow_name}（${f.flow_id}${f.version ? ' · ' + f.version : ''}）`"
                      :value="f.flow_id" />
                  </el-select>
                  <div class="sfc-flow-hint">
                    选择后进入结果页将先执行该页面编排流程，再按流程写入的 ADS 结果表渲染各分析组件。
                  </div>
                </el-form-item>
                <el-form-item label="允许结果页导出报告">
                  <el-switch v-model="pageConfig.result.outputs.report.exportable" />
                </el-form-item>
              </el-form>
            </div>

            <!-- 1. 页面模板选择区（专属结果页应用不使用通用模板，显示结构说明） -->
            <div class="ins-section" v-show="configTab === 'result'" v-if="!isDedicatedApp">
              <div class="ins-sec-head">
                <span class="sec-title">1. 页面模板</span>
                <span class="sec-code">{{ activeTemplate.code }}</span>
              </div>

              <el-select :model-value="activeTheme.templateId" style="width: 100%; margin-bottom: 10px;"
                @change="onTemplateChange">
                <el-option v-for="tpl in store.pageTemplates" :key="tpl.id"
                  :label="`${tpl.name} (${tpl.slots.length} 个区块)`" :value="tpl.id" />
              </el-select>

              <div class="tpl-wireframe-card">
                <div class="tw-head">
                  <strong>{{ activeTemplate.name }}</strong>
                  <el-tag size="small" style="background:#eaf7f8;border-color:#c2e8eb;color:#2b9097;">
                    {{ activeTemplate.slots.length }} 个固定区块
                  </el-tag>
                </div>
                <div class="tw-sketch">
                  <div v-for="s in activeTemplate.slots" :key="s.slotKey" class="tw-block"
                    :class="s.span === 12 ? 'w-half' : 'w-full'">
                    {{ s.slotKey.replace('slot_', '区块') }}
                  </div>
                </div>
                <el-button class="btn-outline-primary" style="width: 100%; margin-top: 8px;" size="small"
                  @click="resetByTemplate">
                  按出厂模板重置装配
                </el-button>
              </div>
            </div>

            <!-- 1b. 专属结果页结构：与左侧预览的区块一一对应 -->
            <div class="ins-section" v-show="configTab === 'result'" v-else>
              <div class="ins-sec-head">
                <span class="sec-title">1. 专属结果页结构</span>
                <span class="sec-code">{{ dedicatedSectionCount }} 个业务区块</span>
              </div>
              <div class="ded-structure">
                <div v-for="(sec, i) in dedicatedResult?.sections || []" :key="sec.key" class="ds-item">
                  <span class="ds-idx">{{ ['A', 'B', 'C', 'D'][i] }}</span>
                  <div>
                    <div class="ds-name">{{ sec.label }}（{{ sec.span === 12 ? '12列' : '24列' }}）</div>
                    <div class="ds-desc">{{ sec.desc }}</div>
                  </div>
                </div>
              </div>
              <div class="ins-hint">
                该应用的结果页由专属页面承载（不使用通用模板装配），左侧预览即其真实产出结构；数据来源与产物形态在上方「成果来源 / 成果形态」配置。
              </div>
            </div>

            <!-- 2. 模板各区块内容装配区 -->
            <div class="ins-section" v-show="configTab === 'result'" v-if="!isDedicatedApp">
              <div class="ins-sec-head">
                <span class="sec-title">2. 模板区块装配</span>
                <span class="sec-code">{{ previewSlots.length }} 个业务区块</span>
              </div>

              <div class="slot-forms">
                <div v-for="(slot, slotIdx) in previewSlots" :key="slot.slotKey" class="slot-form-card"
                  :class="{ 'is-selected': selectedSlotKey === slot.slotKey, 'is-dragging': dragSlotKey === slot.slotKey }"
                  draggable="true" @dragstart="onDragStart(slot.slotKey)" @dragover.prevent @drop="onDrop(slot.slotKey)"
                  @click="selectedSlotKey = slot.slotKey">
                  <div class="sfc-header">
                    <div class="sfc-head-left">
                      <span class="drag-handle" title="拖拽调整区块顺序">⋮⋮</span>
                      <span class="sfc-label">{{ slot.slotLabel }}</span>
                    </div>
                    <div class="sfc-head-ops">
                      <el-button link size="small" :disabled="slotIdx === 0"
                        @click.stop="moveSlot(slot.slotKey, -1)">上移</el-button>
                      <el-button link size="small" :disabled="slotIdx === previewSlots.length - 1"
                        @click.stop="moveSlot(slot.slotKey, 1)">下移</el-button>
                      <el-button link size="small" type="danger" :disabled="previewSlots.length <= 1"
                        @click.stop="removeSlot(slot.slotKey)">移除</el-button>
                    </div>
                  </div>

                  <el-form label-position="top" size="small" class="sfc-form">
                    <el-form-item label="选择放入的分析组件">
                      <el-select :model-value="slot.componentId" style="width: 100%"
                        @change="(val) => onSlotComponentChange(slot.slotKey, val)">
                        <el-option-group v-for="cat in componentCategories" :key="cat" :label="cat">
                          <el-option v-for="comp in componentsByCategory(cat)" :key="comp.id" :label="comp.name"
                            :value="comp.id" />
                        </el-option-group>
                      </el-select>
                    </el-form-item>

                    <el-form-item label="展示标题（可选）">
                      <el-input v-model="slot.customTitle" placeholder="请输入区块展示标题" />
                    </el-form-item>

                    <el-form-item label="分析计算方式">
                      <el-checkbox :model-value="true" @change="() => onSlotSourceTypesChange(slot, ['rules'])">
                        业务规则
                      </el-checkbox>
                      <el-tag size="small" effect="plain" type="info" style="margin-left: 8px;">
                        由数据编排流程计算
                      </el-tag>
                    </el-form-item>

                    <el-form-item v-if="(slot.sourceTypes || []).includes('rules')" label="绑定规则资产（可多选）">
                      <el-select v-model="slot.ruleIds" multiple collapse-tags clearable style="width: 100%"
                        placeholder="选择本区块执行的规则集">
                        <el-option v-for="r in store.ruleAssets" :key="r.id" :label="`${r.name}（${r.id}）`"
                          :value="r.id" />
                      </el-select>
                    </el-form-item>

                    <el-form-item label="选择数据编排流程（业务规则计算）">
                      <el-select :model-value="slot.flowId || defaultFlowForComponent(slot.componentId)?.flow_id || ''"
                        clearable filterable style="width: 100%" placeholder="选择数据编排中已发布的流程"
                        @update:model-value="(val) => (slot.flowId = val)">
                        <el-option v-for="f in publishedFlowOptions" :key="f.flow_id"
                          :label="`${f.flow_name}（${f.flow_id} · ${f.version}）`" :value="f.flow_id" />
                      </el-select>
                      <div class="sfc-flow-preview">
                        <el-button size="small" class="btn-outline-primary" icon="View"
                          @click="previewSlotFlow(slot)">预览</el-button>
                      </div>
                      <div class="sfc-flow-hint">结果页运行时按该流程执行，产出本区块的业务规则计算结果。</div>
                    </el-form-item>

                    <el-form-item v-if="(slot.sourceTypes || []).includes('text')" label="绑定文本处理能力">
                      <el-select v-model="slot.textCapability" clearable style="width: 100%"
                        placeholder="选择本区块调用的 NLP 能力">
                        <el-option v-for="t in TEXT_CAPABILITIES" :key="t.value" :label="t.label" :value="t.value" />
                      </el-select>
                    </el-form-item>

                    <el-form-item label="数据集来源">
                      <div style="display:flex; flex-direction:column; gap:6px; width:100%;">
                        <el-radio-group v-model="slot.useCustomDataset" size="small"
                          @change="(val) => onSlotDatasetModeChange(slot, val)">
                          <el-radio-button :value="false">沿用应用主数据集</el-radio-button>
                          <el-radio-button :value="true">单独指定数据集</el-radio-button>
                        </el-radio-group>
                        <el-select v-if="slot.useCustomDataset" v-model="slot.datasetId" style="width: 100%"
                          @change="(val) => onSlotDatasetChange(slot, val)">
                          <el-option v-for="ds in slotDatasetOptions(slot)" :key="ds.id"
                            :label="`${ds.name}（${ds.version || 'v1'}）`" :value="ds.id" />
                        </el-select>
                      </div>
                    </el-form-item>

                    <el-form-item v-if="(pageConfig?.form?.fields || []).length" label="关联筛选条件">
                      <el-select :model-value="slotAcceptedFieldKeys(slot)" multiple collapse-tags collapse-tags-tooltip
                        style="width: 100%" placeholder="选择作用于本区块的表单条件"
                        @update:model-value="(keys) => updateSlotAcceptedFields(slot, keys)">
                        <el-option v-for="f in pageConfig?.form?.fields || []" :key="f.key" :label="f.label"
                          :value="f.key" />
                      </el-select>
                    </el-form-item>

                    <el-form-item label="区块接口地址（结果页按此地址取数）">
                      <el-input v-model="slot.apiPath" :placeholder="defaultSlotApiPath(slot)" />
                    </el-form-item>

                    <div class="sfc-api">
                      <div class="sfc-api-params">
                        <el-tag size="small" effect="plain" type="success">GET</el-tag>
                        <el-tag size="small" effect="plain" type="info">datasetId: {{ slot.datasetId || '默认' }}</el-tag>
                        <el-tag v-if="(slot.metadataKeys || []).length" size="small" effect="plain" type="info">
                          metadata × {{ slot.metadataKeys.length }}
                        </el-tag>
                      </div>
                      <div class="sfc-api-test">
                        <el-button size="small" class="btn-outline-primary" :loading="apiTesting === slot.slotKey"
                          @click.stop="testSlotApi(slot)">测试接口</el-button>
                        <span v-if="apiTestResult?.slotKey === slot.slotKey" class="sfc-api-ok"
                          :class="{ 'is-fail': !apiTestResult.ok }">
                          {{ apiTestResult.ok ? `200 · ${apiTestResult.latencyMs}ms · 返回 ${apiTestResult.blocks} 个数据块` :
                          '请求失败' }}
                        </span>
                      </div>
                      <pre v-if="apiTestResult?.slotKey === slot.slotKey" class="sfc-api-json">{{ apiTestResult.preview }}
                </pre>
                    </div>

                    <el-form-item label="映射元数据字段">
                      <el-select v-model="slot.metadataKeys" multiple collapse-tags collapse-tags-tooltip
                        style="width: 100%" placeholder="仅列出该数据源实际具备的字段">
                        <el-option-group v-for="grp in slotMetadataGroups(slot)" :key="grp.domain" :label="grp.domain">
                          <el-option v-for="item in grp.items" :key="item.key" :label="item.key" :value="item.key" />
                        </el-option-group>
                      </el-select>
                    </el-form-item>
                  </el-form>
                </div>
              </div>

              <div class="slot-add-row">
                <el-select v-model="newSlotComponentId" size="small" filterable style="flex: 1"
                  placeholder="选择要新增的分析组件">
                  <el-option-group v-for="cat in componentCategories" :key="cat" :label="cat">
                    <el-option v-for="comp in componentsByCategory(cat)" :key="comp.id" :label="comp.name"
                      :value="comp.id" />
                  </el-option-group>
                </el-select>
                <el-button size="small" type="primary" :disabled="!newSlotComponentId" @click="addSlot">新增区块</el-button>
              </div>
            </div>
          </div>
        </el-scrollbar>
      </aside>

      <!-- 新建分析页面弹窗 -->
      <el-dialog v-model="newThemeDialogVisible" title="新建业务分析页面" width="460px">
        <el-form label-width="100px">
          <el-form-item label="页面名称">
            <el-input v-model="newThemeForm.name" placeholder="例如：机载软件适航专项分析" />
          </el-form-item>
          <el-form-item label="所属业务域">
            <el-input v-model="newThemeForm.category" placeholder="例如：软件工程质量" />
          </el-form-item>
          <el-form-item label="初始页面模板">
            <el-select v-model="newThemeForm.templateId" style="width: 100%">
              <el-option v-for="t in store.pageTemplates" :key="t.id" :label="t.name" :value="t.id" />
            </el-select>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="newThemeDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="createTheme">创建并配置</el-button>
        </template>
      </el-dialog>

      <!-- 变更记录弹窗：只显示当前应用的记录 -->
      <el-dialog v-model="changelogVisible" :title="`应用配置与版本变更记录 · ${boundApp?.name || ''}`" width="720px">
        <el-table v-if="appChangelogs.length" :data="appChangelogs" style="width: 100%">
          <el-table-column prop="version" label="版本" width="80" />
          <el-table-column prop="action" label="动作" width="110" />
          <el-table-column prop="operator" label="操作人" width="90" />
          <el-table-column prop="time" label="时间" width="165" />
          <el-table-column prop="note" label="变更说明" min-width="220" />
        </el-table>
        <el-empty v-else description="该应用暂无变更记录，先做一次保存草稿或运行测试" :image-size="70" />
      </el-dialog>

      <!-- 访问权限弹窗 -->
      <el-dialog v-model="permissionVisible" title="应用访问权限" width="520px">
        <el-form label-position="top" size="small">
          <el-form-item label="授权方式">
            <el-radio-group v-model="permissionForm.mode">
              <el-radio-button value="group">按用户组授权</el-radio-button>
              <el-radio-button value="tenant">按租户授权</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="授权对象">
            <el-select v-model="permissionForm.targets" multiple style="width: 100%" placeholder="选择可访问该应用的对象">
              <el-option v-for="t in permissionTargets" :key="t" :label="t" :value="t" />
            </el-select>
          </el-form-item>
          <el-form-item label="部署环境 / 项目范围">
            <el-select v-model="permissionForm.projects" multiple style="width: 100%">
              <el-option v-for="p in permissionProjects" :key="p" :label="p" :value="p" />
            </el-select>
          </el-form-item>
          <div class="perm-current">
            当前生效：{{ boundApp?.permission || '未配置' }}
          </div>
        </el-form>
        <template #footer>
          <el-button size="small" @click="permissionVisible = false">取消</el-button>
          <el-button size="small" type="primary" @click="savePermission">保存权限</el-button>
        </template>
      </el-dialog>

      <!-- 数据编排流程预览：复用「流程编辑窗口」画布，不改变画布样式 -->
      <DedupRuleCanvas ref="flowPreviewRef" v-model="flowPreviewVisible" mode="orchestration" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, ElNotification } from 'element-plus'
import AnalysisWidgetRenderer from '#bdac-demo/components/AnalysisWidgetRenderer.vue'
import DedupRuleCanvas from '@/system/BigDataResource/DedupRuleCanvas.vue'
import PageFlowBar from '#bdac-demo/components/PageFlowBar.vue'
import { analysisStore, nowTimeString } from '#bdac-demo/stores/analysisStore'
import { mockApi } from '#bdac-demo/api/mockClient'
import { appCenterApi } from '#bdac-demo/api/appCenterApi'
import { WIDGET_CONFIG_SCHEMA, getDatasetFields, defaultSlotConfig } from '#bdac-demo/data/widgetContracts'
import {
  buildDefaultPageConfig,
  SOURCE_OPTIONS,
  SOURCE_LABELS,
  TEXT_CAPABILITIES,
  normalizeSlotBinding,
  activeSourcesOf,
} from '#bdac-demo/data/pageSchema'
import { APP_RUNTIME } from '#bdac-demo/data/appRuntime'

const route = useRoute()
const router = useRouter()
const store = analysisStore

// 分类直接取自组件库元数据，新增组件会自动出现在下拉分组里
const componentCategories = computed(() => [...new Set(store.componentLibrary.map((c) => c.category))])

if (route.query.themeId) {
  store.activeConfigThemeId = String(route.query.themeId)
}

const activeTheme = computed(() => store.getThemeById(store.activeConfigThemeId))
const activeTemplate = computed(() => store.pageTemplates.find(t => t.id === activeTheme.value?.templateId) || store.pageTemplates[0] || { name: '', slots: [] })

/* -------- 配置对象是「应用」：选中应用后配置它的表单页 / 步骤页 / 结果页 -------- */
const selectedAppId = ref('')
if (route.query.appId) selectedAppId.value = String(route.query.appId)
const configTab = ref('result')

/* -------- 应用清单：以应用与页面配置真实生成/发布的应用为准 -------- */
const realAppIds = ref([])
// 应用清单与智慧应用保持同一来源：仅展示后端维护的应用（新增/删除双向同步）
const appList = computed(() => store.apps.filter((app) => realAppIds.value.includes(app.id)))

const mapRealApp = (row) => ({
  id: row.app_id,
  name: row.app_name || row.app_id,
  category: row.category || '智慧应用',
  appType: row.app_type || 'dashboard',
  version: row.version || 'v1.0',
  status: row.status || '草稿',
  testPassed: String(row.test_passed) === '1',
  owner: row.owner || '配置台',
  datasetId: row.dataset_id || 'ds_rd_proc_v1',
  desc: row.description || '',
  scenario: row.description || row.category || '由应用与页面配置生成的智慧应用页面',
  persona: '业务分析人员',
  inputs: '分析范围 · 阈值 · 时间窗口',
  outputs: ['专题看板', 'RESTful API', '分析报告'],
  visits: Number(row.visits || 0),
  boundModel: '—',
  permission: '机载研云 · 全租户授权',
  updatedAt: row.last_updated_date || '',
  routePath: `/bdac_app/runtime/${row.app_id}`,
  _real: true,
})

const mergeRealApps = (list) => {
  list.forEach((mapped) => {
    const index = store.apps.findIndex((app) => app.id === mapped.id)
    if (index >= 0) {
      const prev = store.apps[index]
      store.apps[index] = {
        ...prev,
        ...mapped,
        themeId: prev.themeId || mapped.themeId,
        scenario: prev.scenario || mapped.scenario,
        persona: prev.persona || mapped.persona,
        inputs: prev.inputs || mapped.inputs,
        outputs: prev.outputs?.length ? prev.outputs : mapped.outputs,
      }
    } else {
      store.apps.push(mapped)
    }
  })
}

const loadBackendApps = async () => {
  try {
    // 等待内置演示数据初始化完成，避免初始化过程覆盖已合并的真实应用
    await store.ensureInitialized()
    const list = await appCenterApi.apps({})
    if (!Array.isArray(list) || !list.length) {
      realAppIds.value = []
      return
    }
    const mapped = list.map(mapRealApp)
    mergeRealApps(mapped)
    // 同步后端页面配置，保证发布页在配置台中可以按原配置预览
    await Promise.all(
      mapped.map(async (app) => {
        try {
          const config = await appCenterApi.pageGet({ app_id: app.id })
          if (config && typeof config === 'object') {
            const target = store.apps.find((item) => item.id === app.id)
            if (target) target.pageConfig = { ...(target.pageConfig || {}), ...config }
          }
        } catch {
          // 页面配置不存在时由 ensurePageConfig 生成默认配置
        }
      }),
    )
    mapped.forEach((app) => store.ensurePageConfig(app.id))
    realAppIds.value = mapped.map((app) => app.id)
    if (!realAppIds.value.includes(selectedAppId.value)) {
      selectedAppId.value = realAppIds.value[0] || ''
    }
  } catch (err) {
    console.warn('[配置台] 应用清单加载失败，保留内置应用：', err?.message || err)
  }
}

onMounted(loadBackendApps)

// 飞控质量分析应用：回填后端已保存的页面配置（含页面编排流程绑定）
const loadFlightQualityPageConfig = async () => {
  try {
    const cfg = await appCenterApi.pageGet({ app_id: 'app_flight_rnd_quality' })
    if (!cfg || typeof cfg !== 'object') return
    const app = store.apps.find(a => a.id === 'app_flight_rnd_quality')
    if (!app) return
    const current = app.pageConfig || store.ensurePageConfig(app.id) || {}
    app.pageConfig = {
      ...current,
      ...cfg,
      result: { ...(current.result || {}), ...(cfg.result || {}) },
    }
  } catch (err) {
    console.warn('[配置台] 飞控质量页面配置加载失败：', err?.message || err)
  }
}

onMounted(loadFlightQualityPageConfig)

const selectedApp = computed(() => appList.value.find((a) => a.id === selectedAppId.value) || null)
const boundApp = computed(() => selectedApp.value || appList.value.find((a) => a.themeId === activeTheme.value?.id) || appList.value[0])
const pageConfig = computed(() => boundApp.value?.pageConfig || null)

/* ---------------- 数据编排流程：结果页「业务规则」分析方式的数据来源 ---------------- */
const orchestrationFlows = ref([])
const publishedFlowOptions = computed(() => orchestrationFlows.value.filter(f => f.status === '已发布'))
const defaultFlowForComponent = (componentId) =>
  publishedFlowOptions.value.find(f => f.flow_type === componentId) || null

// 每个结果页区块统一使用「业务规则」分析方式，并绑定数据编排中已发布的流程
const ensureSlotFlowBindings = () => {
  ;(previewSlots.value || []).forEach((slot) => {
    slot.sourceTypes = ['rules']
    if (!slot.flowId) {
      slot.flowId = defaultFlowForComponent(slot.componentId)?.flow_id || ''
    }
  })
}

const loadOrchestrationFlows = async () => {
  try {
    const list = await appCenterApi.flows({})
    orchestrationFlows.value = Array.isArray(list) ? list : []
    ensureSlotFlowBindings()
  } catch (err) {
    console.warn('[配置台] 数据编排流程加载失败：', err?.message || err)
  }
}

/* ---------------- 流程画布预览：直接复用「流程编辑窗口」画布 ---------------- */
const flowPreviewVisible = ref(false)
const flowPreviewRef = ref(null)

const previewSlotFlow = async (slot) => {
  const flowId = slot.flowId || defaultFlowForComponent(slot.componentId)?.flow_id || ''
  if (!flowId) {
    ElMessage.warning('请先选择数据编排流程')
    return
  }
  try {
    const detail = await appCenterApi.flowGet({ flow_id: flowId })
    if (!detail) {
      ElMessage.warning('未找到该数据编排流程')
      return
    }
    flowPreviewVisible.value = true
    await nextTick()
    flowPreviewRef.value?.openFlow(detail)
  } catch (err) {
    ElMessage.error(`流程预览加载失败：${err?.message || err}`)
  }
}

onMounted(loadOrchestrationFlows)

// 页面配置保存到真实后端：同时补齐应用主数据，确保配置生成的页面能在智慧应用中心展示
const syncAppById = async (appId) => {
  const app = store.apps.find(a => a.id === appId)
  if (!app) return
  const cfg = store.ensurePageConfig(appId)
  if (!cfg) return
  try {
    const slots = (cfg.result?.slots || activeTheme.value?.slots || []).map((slot) => ({
      ...slot,
      sourceTypes: ['rules'],
      flowId: slot.flowId || defaultFlowForComponent(slot.componentId)?.flow_id || '',
    }))
    await appCenterApi.pageSave({
      app_id: appId,
      app_name: app.name,
      config: {
        datasetId: cfg.datasetId || app.datasetId || 'ds_rd_proc_v1',
        form: cfg.form,
        steps: cfg.steps,
        sources: cfg.sources,
        result: { ...(cfg.result || {}), slots },
      },
    })
    app._real = true
  } catch (err) {
    console.warn('[配置台] 页面配置同步后端失败：', err?.message || err)
  }
}

const syncPageToBackend = async () => {
  if (boundApp.value) await syncAppById(boundApp.value.id)
}

// 与运行态共用的页面流程：业务步骤 × N（含表单字段） → 结果页（逐区块绑定数据/模型/规则/文本）
const selectedStepIndex = ref(0)
const flowItems = computed(() => {
  const cfg = pageConfig.value
  const items = []
  ;(cfg?.steps || []).forEach((s, i) => {
    const fCount = Array.isArray(s.fieldKeys) ? s.fieldKeys.length : 0
    items.push({
      key: `step_${i}`,
      title: s.title || `步骤 ${i + 1}`,
      pageLabel: fCount ? `步骤 ${i + 1} · ${fCount} 字段` : `步骤 ${i + 1} · 确认`,
    })
  })
  items.push({
    key: 'result',
    title: '查看结果页',
    pageLabel: `结果页 · ${cfg?.result?.slots?.length || dedicatedSectionCount.value || 0} 区块`,
  })
  return items
})
const flowActive = computed(() => {
  if (configTab.value === 'result') return flowItems.value.length - 1
  const stepCount = pageConfig.value?.steps?.length || 0
  if (!stepCount) return 0
  return Math.min(selectedStepIndex.value, stepCount - 1)
})
const previewStep = computed(() => {
  const list = pageConfig.value?.steps || []
  return list[selectedStepIndex.value] || list[0] || null
})
const previewStepFields = computed(() => {
  const fields = pageConfig.value?.form?.fields || []
  const keys = previewStep.value?.fieldKeys
  if (!Array.isArray(keys)) return []
  return keys.map((k) => fields.find((f) => f.key === k)).filter(Boolean)
})

const selectFlow = (i) => {
  if (i >= flowItems.value.length - 1) {
    configTab.value = 'result'
    return
  }
  configTab.value = 'steps'
  selectedStepIndex.value = i
}

watch(() => appList.value.length, () => {
  if (!appList.value.length) return
  // 一次性初始化应用清单中全部应用的页面配置，避免在渲染函数里写 store
  appList.value.forEach(app => store.ensurePageConfig(app.id))
  if (!selectedAppId.value || !appList.value.some(app => app.id === selectedAppId.value)) {
    selectedAppId.value = appList.value[0].id
  }
}, { immediate: true })

const selectApp = (app) => {
  selectedAppId.value = app.id
  store.ensurePageConfig(app.id)
  selectedStepIndex.value = 0
  if (app.themeId) store.activeConfigThemeId = app.themeId
}

watch(() => [boundApp.value?.id, activeTheme.value?.id], () => ensureSlotFlowBindings(), { immediate: true })

/* -------- 结果页预览：取当前配置应用自己的槽位（ensurePageConfig 已与主题装配同步），
   避免专项应用残留上一个主题的区块，出现「所有应用预览内容都一样」的错觉 -------- */
const previewSlots = computed(() => boundApp.value?.pageConfig?.result?.slots || [])

// 专项业务应用：结果页由专属页面承载，不使用通用模板装配（预览与右侧配置区按此口径保持一致）
const isDedicatedApp = computed(() =>
  !!boundApp.value && boundApp.value.appType === 'application' && !boundApp.value.themeId)

const dedicatedSectionCount = computed(() => dedicatedResult.value?.sections.length || 0)

// 专项业务应用（结果页由专属页面承载）：每个应用的区块结构与内容各不相同
// 展示从结果数据提炼的「有价值信息」（7.2.2.1.1：清单/依据/模式/趋势），不做泛化统计卡片
const dedicatedResult = computed(() => {
  const app = boundApp.value
  if (!app || app.appType !== 'application') return null

  if (app.id === 'app_std_recommend') {
    const rows = store.stdFiles || []
    const top = rows.slice(0, 3)
    const hotCount = rows.filter(f => Number(f.citations) >= 100).length
    const gapCount = rows.filter(f => ['安全性分析', '软件适航'].includes(f.domain)).length
    return {
      title: '体系文件推荐结果 · 按研制阶段与专业域',
      sections: [
        {
          key: 'rec-list', span: 24, kind: 'table',
          slotLabel: '区块 A · 推荐清单 (24列)',
          label: '推荐清单',
          sub: `${rows.length} 份 · 按相关度降序 · 支持导出`,
          desc: '按当前研制阶段与专业域命中的体系文件清单，逐份给出相关度与引用热度',
          columns: [
            { prop: 'code', label: '文件编号', width: 150 },
            { prop: 'title', label: '体系文件', minWidth: 210 },
            { prop: 'domain', label: '专业域', width: 96 },
            { prop: 'stage', label: '适用阶段', width: 92 },
            { prop: 'relevance', label: '相关度', width: 78 },
            { prop: 'citations', label: '引用次数', width: 88 },
            { prop: 'status', label: '状态', width: 92 },
          ],
          rows,
        },
        {
          key: 'rec-basis', span: 24, kind: 'insights',
          slotLabel: '区块 B · 推荐依据 (24列)',
          label: '条款命中与推荐依据',
          sub: `Top ${top.length} 逐条给出命中理由`,
          desc: '每份推荐文件命中了什么阶段/专业域要求、证据是什么——建议怎么来的可追溯',
          items: top.map((f, i) => ({
            tag: i === 0 ? '首要推荐' : `备选 ${i + 1}`,
            title: `${f.code}《${f.title}》`,
            text: `命中「${f.stage} · ${f.domain}」要求，相关度 ${f.relevance}，历史被引用 ${f.citations} 次。依据：${f.summary}`,
          })),
        },
        {
          key: 'rec-gap', span: 24, kind: 'insights',
          slotLabel: '区块 C · 缺口提示 (24列)',
          label: '合规缺口与使用趋势',
          sub: '由阶段覆盖度与引用热度提炼',
          desc: '当前阶段缺什么文件、哪些文件在成为通用依据——供体系工程师决定下发清单',
          items: [
            {
              tag: '合规缺口',
              title: '验证阶段安全性分析类文件覆盖不足',
              text: `当前口径下「安全性分析」「软件适航」两个专业域仅 ${gapCount} 份文件，验证阶段 FTA/SSA 证据链存在引用缺口，建议随转阶段评审补齐下发。`,
            },
            {
              tag: '使用趋势',
              title: '跨型号通用规范引用热度最高',
              text: `引用 ≥100 次的 ${hotCount} 份均为通用规范，正在成为各型号默认依据，建议固化为按阶段的默认推荐规则并接入推荐接口。`,
            },
          ],
        },
      ],
      note: '结果页由「体系文件分析与智能推荐」专属页面承载：推荐清单 → 推荐依据 → 缺口提示，可导出推荐接口。',
    }
  }

  if (app.id === 'app_rd_portrait') {
    const rows = store.userPortraits || []
    const tagCounts = {}
    rows.forEach(p => (p.tags || []).forEach(t => { (tagCounts[t] = tagCounts[t] || []).push(p.unit) }))
    const tagStats = Object.entries(tagCounts)
      .sort((a, b) => b[1].length - a[1].length)
      .map(([name, units]) => ({
        name,
        count: units.length,
        unit: '家单位',
        units: units.join('、'),
        tone: name.includes('高频') ? 'success' : name.includes('低活跃') ? 'danger' : 'info',
      }))
    const cold = rows.filter(p => (p.tags || []).includes('低活跃待推广'))
    const hot = rows.filter(p => (p.tags || []).includes('高频刚需单位'))
    return {
      title: '研发应用用户画像结果 · 单位 × 角色',
      sections: [
        {
          key: 'pt-table', span: 24, kind: 'table',
          slotLabel: '区块 A · 单位画像明细 (24列)',
          label: '单位画像明细',
          sub: `${rows.length} 家单位 × 5 类研发角色 · 支持导出`,
          desc: '逐家单位给出活跃用户、周调用、复用率与高频模块偏好',
          columns: [
            { prop: 'unit', label: '接入单位', minWidth: 150 },
            { prop: 'role', label: '研发角色', minWidth: 140 },
            { prop: 'activeUsers', label: '活跃用户', width: 88 },
            { prop: 'weeklyCalls', label: '周调用', width: 84 },
            { prop: 'reuseRate', label: '复用率(%)', width: 92 },
            { prop: 'topTools', label: '高频模块', minWidth: 190 },
          ],
          rows,
        },
        {
          key: 'pt-tags', span: 12, kind: 'tags',
          slotLabel: '区块 B · 画像标签分布 (12列)',
          label: '画像标签分布',
          sub: '按标签聚合圈选单位',
          desc: '从行为数据中提取的模式：哪些单位是高频刚需、哪些待激活——对应 7.2.2.2.14 标签画像分析',
          items: tagStats,
        },
        {
          key: 'pt-cold', span: 12, kind: 'insights',
          slotLabel: '区块 C · 推广建议 (12列)',
          label: '低活跃单位与推广建议',
          sub: `${cold.length} 家待推广 · 可转建议单`,
          desc: '针对标签圈选结果的业务优化动作，下钻到具体单位',
          items: [
            {
              tag: '待激活',
              title: `${cold.map(p => p.unit).join('、')} 处于低活跃区间`,
              text: `${cold.map(p => p.unit).join('、')} 周调用不足 600 次、复用率低于 25%，建议按其研发角色定向推送 Top3 高频模块并配套操作指引。`,
            },
            {
              tag: '标杆对照',
              title: `${hot.map(p => p.unit).join('、')} 可作为推广标杆`,
              text: `${hot.map(p => p.unit).join('、')} 周调用均超 3000 次且复用率领先，其使用路径可作为低活跃单位的推广样板。`,
            },
            {
              tag: '建议',
              title: '将画像标签固化为标签 API 对外输出',
              text: '「高频刚需单位」「低活跃待推广」等标签已具备规则表达式，可发布为标签 API 供运营系统按单位圈选投放。',
            },
          ],
        },
      ],
      note: '结果页由「研发应用场景用户画像分析」专属页面承载：明细 → 标签分布 → 推广建议，可输出标签 API。',
    }
  }

  // 其它新建专项应用：无预置业务数据，提示先完成一次分析
  return {
    title: `${app.name} · 专属结果页`,
    sections: [
      {
        key: 'empty', span: 24, kind: 'insights',
        slotLabel: '区块 A · 结果预览 (24列)',
        label: '结果预览',
        sub: '待产出',
        desc: '完成一次分析后这里将展示真实结果结构',
        items: [
          {
            tag: '提示',
            title: '该应用还没有业务产出数据',
            text: '到运行态完成一次分析后，这里将展示真实结果结构。',
          },
        ],
      },
    ],
    note: '该应用还没有业务产出数据，到运行态完成一次分析后，这里将展示真实结果结构。',
  }
})

// 只读：不在渲染中触发 store 写入
const pageSummary = (app) => ({
  fields: app?.pageConfig?.form?.fields?.length || 0,
  steps: app?.pageConfig?.steps?.length || 0,
  slots: app?.pageConfig?.result?.slots?.length || 0,
})

const modelName = (modelId) => {
  const m = store.models.find(x => x.id === modelId)
  return m ? `${m.name} (${m.version})` : ''
}

// 预览区展示：汇总结果页各区块实际绑定的成果来源与输出形态
const sourceTags = computed(() => {
  const keys = activeSourcesOf(pageConfig.value)
  return keys.length ? keys.map((k) => SOURCE_LABELS[k] || k) : ['未配置']
})

const outputTags = computed(() => {
  const out = ['看板', '报告']
  const slots = pageConfig.value?.result?.slots?.length || 0
  if (slots) out.push(`接口 ${slots}`)
  return out
})

/* -------- 业务步骤 / 表单字段 / 区块成果来源配置 -------- */
const addFieldToCurrentStep = () => {
  if (!pageConfig.value) return
  const key = `field_${Date.now().toString().slice(-4)}`
  pageConfig.value.form.fields.push({
    key,
    label: '新条件字段',
    type: 'select',
    default: '',
    options: [
      { label: '选项一', value: '选项一' },
      { label: '选项二', value: '选项二' },
    ],
    required: false,
    fromMetadata: false,
  })
  const cur = previewStep.value
  if (cur) {
    if (!Array.isArray(cur.fieldKeys)) cur.fieldKeys = []
    cur.fieldKeys.push(key)
  }
}
const removeFieldByKey = (key) => {
  if (!pageConfig.value) return
  const idx = pageConfig.value.form.fields.findIndex((f) => f.key === key)
  if (idx !== -1) pageConfig.value.form.fields.splice(idx, 1)
  ;(pageConfig.value.steps || []).forEach((s) => {
    if (Array.isArray(s.fieldKeys)) {
      s.fieldKeys = s.fieldKeys.filter((k) => k !== key)
    }
  })
}
const optionsText = (f) => (f.options || []).map(o => o.label).join(',')
const setOptions = (f, text) => {
  const list = String(text).split(/[,，]/).map(s => s.trim()).filter(Boolean)
  f.options = list.map(v => ({ label: v, value: v }))
  if (Array.isArray(f.default)) f.default = f.default.filter(d => list.includes(d))
}

const addStep = () => {
  const list = pageConfig.value?.steps
  if (!list) return
  list.push({
    title: `业务步骤 ${list.length + 1}`,
    desc: '补充说明本步骤需要业务人员填写或确认的内容。',
    fieldKeys: [],
    skippable: true,
  })
  configTab.value = 'steps'
  selectedStepIndex.value = list.length - 1
}
const removeStep = (idx) => {
  pageConfig.value?.steps.splice(idx, 1)
  const rest = pageConfig.value?.steps?.length || 0
  if (rest) selectedStepIndex.value = Math.min(selectedStepIndex.value, rest - 1)
}

const onSlotSourceTypesChange = (slot) => {
  normalizeSlotBinding(slot, boundApp.value, APP_RUNTIME[boundApp.value?.id] || {})
  // 结果页区块统一使用业务规则，数据由数据编排流程产出
  slot.sourceTypes = ['rules']
  if (!slot.flowId) {
    slot.flowId = defaultFlowForComponent(slot.componentId)?.flow_id || ''
  }
  recordLog('调整分析计算方式', `${slot.slotLabel} 启用「业务规则 · 数据编排流程」`)
}

const appPrimaryDatasetOptions = computed(() => {
  const cur = store.getDatasetById(activeTheme.value?.datasetId)
  return store.datasetsByDomain(cur?.domain)
})

const onAppPrimaryDatasetChange = (datasetId) => {
  if (!activeTheme.value) return
  activeTheme.value.datasetId = datasetId
  if (pageConfig.value?.sources?.analytics) {
    pageConfig.value.sources.analytics.datasetId = datasetId
  }
  // 所有未单独覆盖数据源的区块自动同步新主数据集
  ;(previewSlots.value || []).forEach((slot) => {
    if (!slot.useCustomDataset) {
      slot.datasetId = datasetId
      const ds = store.getDatasetById(datasetId)
      const avail = getDatasetFields(ds)
      const kept = (slot.metadataKeys || []).filter((k) => avail.includes(k))
      slot.metadataKeys = kept.length ? kept : [...(ds?.defaultMetadata || [])]
    }
  })
  const ds = store.getDatasetById(datasetId)
  recordLog('切换应用主数据集', `应用默认主数据集切换为 ${ds?.name || datasetId}`)
  ElMessage.success(`已切换主数据集为「${ds?.name || datasetId}」，未单独覆盖的区块已同步`)
}

const onSlotDatasetModeChange = (slot, useCustom) => {
  if (!useCustom && activeTheme.value?.datasetId) {
    slot.datasetId = activeTheme.value.datasetId
    onSlotDatasetChange(slot, slot.datasetId)
  }
}

const fieldScopeLabel = (f) => {
  const targets = f?.targetSlots || []
  if (!targets.length) return '全局生效'
  const names = targets.map((k) => {
    const s = previewSlots.value.find((x) => x.slotKey === k)
    return s?.customTitle || s?.slotLabel || k
  })
  return `仅作用于：${names.join('、')}`
}

const slotAcceptedFieldKeys = (slot) => {
  const fields = pageConfig.value?.form?.fields || []
  return fields
    .filter((f) => !f.targetSlots?.length || f.targetSlots.includes(slot.slotKey))
    .map((f) => f.key)
}

const updateSlotAcceptedFields = (slot, selectedKeys) => {
  const fields = pageConfig.value?.form?.fields || []
  const allSlotKeys = previewSlots.value.map((s) => s.slotKey)
  const picked = new Set(selectedKeys || [])
  fields.forEach((f) => {
    const currentlyAll = !f.targetSlots?.length
    const curSet = new Set(currentlyAll ? allSlotKeys : f.targetSlots)
    if (picked.has(f.key)) {
      curSet.add(slot.slotKey)
    } else {
      curSet.delete(slot.slotKey)
    }
    // 若全部区块均勾选则归一化为 []（全局生效），否则保存精确的指定区块列表
    f.targetSlots = curSet.size === allSlotKeys.length ? [] : [...curSet]
  })
}

// 按应用的默认引导步骤重建步骤页，保证与运行态向导一致
const restoreDefaultSteps = () => {
  if (!boundApp.value || !pageConfig.value) return
  const def = buildDefaultPageConfig(boundApp.value, {
    theme: activeTheme.value,
    guidedSteps: store.guidedSteps,
  })
  pageConfig.value.steps = def.steps
  configTab.value = 'steps'
  selectedStepIndex.value = 0
  ElMessage.success(`已按应用生成 ${def.steps.length} 个步骤页`)
}

const onModelChange = (val) => { if (pageConfig.value) pageConfig.value.sources.model.modelId = val }

// 每个区块组件自带默认接口契约；留空时按组件 id 生成
const defaultSlotApiPath = (slot) => `/api/widgets/${slot?.componentId || 'widget'}`

/* ---------------- 区块接口自测：验证数据契约是否可用 ---------------- */
const apiTesting = ref('')
const apiTestResult = ref(null)
const testSlotApi = async (slot) => {
  apiTesting.value = slot.slotKey
  apiTestResult.value = null
  try {
    const data = await mockApi.fetchWidgetData(slot.componentId, {
      datasetId: slot.datasetId,
      metadata: slot.metadataKeys,
      ...(slot.config || {}),
    }, slot.apiPath || defaultSlotApiPath(slot))
    const blocks = Array.isArray(data.blocks)
      ? data.blocks.length
      : Object.keys(data).filter((k) => !["_theme", "meta", "threshold"].includes(k)).length
    apiTestResult.value = {
      slotKey: slot.slotKey,
      ok: true,
      latencyMs: data.meta?.latencyMs ?? 0,
      blocks,
      preview: JSON.stringify(data, null, 2).slice(0, 1400),
    }
    recordLog('接口自测', `${slot.slotLabel} 接口返回 ${blocks} 个数据块（${apiTestResult.value.latencyMs}ms）`)
  } catch (err) {
    apiTestResult.value = { slotKey: slot.slotKey, ok: false, preview: String(err?.message || err) }
  } finally {
    apiTesting.value = ''
  }
}

const saveAll = async () => {
  if (!boundApp.value || !pageConfig.value) return
  store.setAppPageConfig(boundApp.value.id, {
    form: { fields: pageConfig.value.form.fields },
    steps: pageConfig.value.steps,
    sources: pageConfig.value.sources,
    result: pageConfig.value.result,
  })
  saveThemeConfig()
  await syncPageToBackend()
}

// 主题页 ↔ 应用：配置台改的是「应用的结果页」，菜单位置由应用决定
const themeAppOf = (theme) => store.apps.find(a => (a.resultThemeId || a.themeId) === theme.id) || null
// 应用自带页面：非主题装配类应用，配置台不参与其页面装配
const appOwnedPages = computed(() => store.apps.filter(a => a.appType !== 'dashboard' || !a.themeId))
const publishedModels = computed(() => store.models.filter(m => m.status === '已发布'))

const selectedSlotKey = ref(activeTheme.value?.slots?.[0]?.slotKey || 'slot_1')
const previewWidthMode = ref('full')
const newThemeDialogVisible = ref(false)
const changelogVisible = ref(false)
const newThemeForm = ref({ name: '', category: '专项协同分析', templateId: 'tpl_four_zone' })

watch(activeTheme, (t) => {
  if (t) selectedSlotKey.value = t.slots[0]?.slotKey || 'slot_1'
})

const previewFrameStyle = computed(() => {
  if (previewWidthMode.value === '1440') return { maxWidth: '1440px', margin: '0 auto' }
  if (previewWidthMode.value === '1280') return { maxWidth: '1280px', margin: '0 auto' }
  return { width: '100%' }
})

const tplNameById = (id) => store.pageTemplates.find(t => t.id === id)?.name || id
const componentsByCategory = (cat) => store.componentLibrary.filter(c => c.category === cat)
const chartOptionsForComponent = (compId) => store.componentLibrary.find(c => c.id === compId)?.chartOptions || []

/* ---------------- 区块级数据源与图表参数配置 ---------------- */
const newSlotComponentId = ref('')
const dragSlotKey = ref('')

const configSchemaOf = (compId) => WIDGET_CONFIG_SCHEMA[compId] || {}

// 区块可选数据源限定在本业务域，避免跨域错配
const slotDatasetOptions = (slot) => {
  const cur = store.getDatasetById(slot.datasetId)
  return store.datasetsByDomain(cur?.domain)
}

// 区块可选元数据限定为该数据源实际具备的字段
const slotMetadataGroups = (slot) => {
  const avail = getDatasetFields(store.getDatasetById(slot.datasetId))
  return store.metadataDomains
    .map((g) => ({ ...g, items: g.items.filter((i) => !avail.length || avail.includes(i.key)) }))
    .filter((g) => g.items.length)
}

const onSlotDatasetChange = (slot, datasetId) => {
  const ds = store.getDatasetById(datasetId)
  if (!ds) return
  const avail = getDatasetFields(ds)
  const kept = (slot.metadataKeys || []).filter((k) => avail.includes(k))
  slot.metadataKeys = kept.length ? kept : [...(ds.defaultMetadata || [])]
  recordLog('改绑数据源', `${slot.slotLabel} 数据源切换为 ${ds.name}（${ds.version || 'v1'}）`)
  ElMessage.info(`「${slot.slotLabel}」已绑定 ${ds.name}，元数据口径同步收敛`)
}

const addSlot = () => {
  if (!newSlotComponentId.value || !boundApp.value) return
  const comp = store.componentLibrary.find((c) => c.id === newSlotComponentId.value)
  const cfg = store.ensurePageConfig(boundApp.value.id)
  const slots = cfg?.result?.slots
  if (!comp || !Array.isArray(slots)) return
  let seq = slots.length + 1
  while (slots.some((s) => s.slotKey === `slot_add_${seq}`)) seq += 1
  const created = {
    slotKey: `slot_add_${seq}`,
    slotLabel: `自定义区块 ${seq}`,
    span: 12,
    componentId: comp.id,
    customTitle: comp.name,
    chartType: comp.defaultChartType,
    datasetId: boundApp.value.datasetId || activeTheme.value?.datasetId || comp.defaultDatasetId,
    metadataKeys: [...(activeTheme.value?.metadataKeys || [])],
    config: defaultSlotConfig(comp.id),
    apiPath: comp.apiPath || '',
  }
  normalizeSlotBinding(created, boundApp.value, APP_RUNTIME[boundApp.value.id] || {})
  slots.push(created)
  ensureSlotFlowBindings()
  selectedSlotKey.value = created.slotKey
  recordLog('新增区块', `新增「${created.customTitle}」至 ${boundApp.value.name}`)
  ElMessage.success(`已新增区块「${created.customTitle}」`)
  newSlotComponentId.value = ''
}

const removeSlot = (slotKey) => {
  const slots = previewSlots.value
  if (slots.length <= 1) return
  const idx = slots.findIndex((s) => s.slotKey === slotKey)
  if (idx < 0) return
  const [removed] = slots.splice(idx, 1)
  if (selectedSlotKey.value === slotKey) {
    selectedSlotKey.value = slots[0]?.slotKey || ''
  }
  recordLog('移除区块', `移除「${removed?.slotLabel || slotKey}」`)
  ElMessage.warning(`已移除区块「${removed?.slotLabel || slotKey}」`)
}

// 上移 / 下移：直接调整当前应用结果页的槽位数组（中间预览与生成页使用同一数组）
const moveSlot = (slotKey, offset) => {
  const slots = previewSlots.value
  const idx = slots.findIndex((s) => s.slotKey === slotKey)
  const target = slots[idx + offset]
  if (idx < 0 || !target) return
  const [moved] = slots.splice(idx, 1)
  slots.splice(idx + offset, 0, moved)
  recordLog('调整区块顺序', `「${moved?.slotLabel || slotKey}」${offset < 0 ? '上移' : '下移'}`)
}

const onDragStart = (slotKey) => { dragSlotKey.value = slotKey }
const onDrop = (slotKey) => {
  if (!dragSlotKey.value || dragSlotKey.value === slotKey) return
  const slots = previewSlots.value
  const from = slots.findIndex((s) => s.slotKey === dragSlotKey.value)
  const to = slots.findIndex((s) => s.slotKey === slotKey)
  if (from >= 0 && to >= 0) {
    const fromLabel = slots[from]?.slotLabel
    const toLabel = slots[to]?.slotLabel
    const [moved] = slots.splice(from, 1)
    slots.splice(to, 0, moved)
    recordLog('调整区块顺序', `「${fromLabel}」拖拽至「${toLabel}」之后`)
  }
  dragSlotKey.value = ''
}

const selectTheme = (id) => { store.activeConfigThemeId = id }

const onTemplateChange = (newTplId) => {
  store.applyTemplateToTheme(activeTheme.value.id, newTplId)
  // 模板切换后，应用结果页槽位跟随新模板，保证预览与生成页同步
  if (boundApp.value?.pageConfig?.result) {
    boundApp.value.pageConfig.result.slots = activeTheme.value.slots
  }
  selectedSlotKey.value = activeTheme.value.slots[0]?.slotKey || 'slot_1'
  ElMessage.success(`已切换模板为「${tplNameById(newTplId)}」`)
}

const resetByTemplate = () => {
  store.resetThemeSlots(activeTheme.value.id)
  if (boundApp.value?.pageConfig?.result) {
    boundApp.value.pageConfig.result.slots = activeTheme.value.slots
  }
  ElMessage.info('已按出厂规范重置区块装配')
}

const onSlotComponentChange = (slotKey, compId) => {
  const slot = previewSlots.value.find((s) => s.slotKey === slotKey)
  const comp = store.componentLibrary.find((c) => c.id === compId)
  if (!slot || !comp) return
  slot.componentId = comp.id
  slot.customTitle = comp.name
  slot.chartType = comp.defaultChartType
  slot.datasetId = comp.defaultDatasetId
  slot.metadataKeys = [...comp.defaultMetadata]
  slot.config = defaultSlotConfig(comp.id)
  slot.apiPath = comp.apiPath || ''
  slot.sourceTypes = ['rules']
  slot.flowId = defaultFlowForComponent(compId)?.flow_id || ''
}

const recordLog = (action, note) => {
  store.appChangeLogs.unshift({
    id: `CHG-${Date.now().toString().slice(-4)}`,
    appId: boundApp.value?.id || '',
    appName: boundApp.value?.name || activeTheme.value.name,
    version: boundApp.value?.version || 'v1.0',
    action,
    operator: '当前配置员',
    time: nowTimeString(),
    note
  })
}

const statusTagType = (status) => ({
  草稿: 'info',
  审核中: 'warning',
  已发布: 'success',
  已停用: 'danger',
}[status] || 'info')

// 变更记录按应用过滤：新记录带 appId，历史记录按应用名匹配
const appChangelogs = computed(() => {
  const app = boundApp.value
  if (!app) return []
  return store.appChangeLogs.filter((l) => l.appId === app.id || (!l.appId && l.appName === app.name))
})

/* ---------------- 测试 / 权限 / 停用 ---------------- */
const runAppTest = () => {
  if (!boundApp.value) return
  const steps = [
    '表单页字段读取正常',
    '步骤页已发布模型可绑定',
    '执行作业提交成功',
    `结果页区块渲染 ${previewSlots.value.length} 个`,
  ]
  boundApp.value.testPassed = true
  boundApp.value.testResult = steps
  recordLog('运行测试', `沙箱跑通 4 步引导：${steps.join('；')}`)
  ElMessage.success('测试通过，可提交审核')
}

const permissionVisible = ref(false)
const permissionProjects = ['机载研云（黄区）', '机载研云（红区）']
const permissionForm = ref({ mode: 'group', targets: [], projects: [] })
const permissionTargets = computed(() => permissionForm.value.mode === 'group'
  ? ['适航符合性组', '软件工程组', '结构强度组', '项目管理办公室']
  : ['中航机载共性中心', '西安研发中心', '成都研发中心'])

const openPermission = () => {
  const detail = boundApp.value?.permissionDetail
  permissionForm.value = detail
    ? { mode: detail.mode, targets: [...detail.targets], projects: [...detail.projects] }
    : { mode: 'group', targets: ['适航符合性组'], projects: ['机载研云（黄区）'] }
  permissionVisible.value = true
}

const savePermission = () => {
  if (!boundApp.value) return
  const { mode, targets, projects } = permissionForm.value
  if (!targets.length) {
    ElMessage.warning('请至少选择一个授权对象')
    return
  }
  boundApp.value.permissionDetail = { mode, targets: [...targets], projects: [...projects] }
  boundApp.value.permission = `${mode === 'group' ? '用户组' : '租户'}：${targets.join('、')}｜${projects.join('、') || '全部环境'}`
  recordLog('权限调整', `授权方式 ${mode === 'group' ? '用户组' : '租户'}，对象 ${targets.join('、')}`)
  permissionVisible.value = false
  ElMessage.success('访问权限已保存')
}

/** 「发布+0.1」生成的智慧应用中心页面编码：由报告模板名称哈希得到 */
const portalAppIdForReport = (reportName) => {
  let hash = 0
  for (const ch of reportName) hash = (hash * 31 + ch.charCodeAt(0)) >>> 0
  return `app_pub_${hash.toString(36)}`
}

const reportNameOfApp = (app) => {
  const cfg = store.ensurePageConfig(app.id)
  return String(cfg?.result?.outputs?.report?.template || pageConfig.value?.result?.outputs?.report?.template || '').trim()
    || app.name
}

/** 当前应用对应的智慧应用中心页面编码：真实发布页直接用自身编码，演示应用按报告名称换算 */
const portalAppIdOfBoundApp = () => {
  const app = boundApp.value
  if (!app) return ''
  if (String(app.id).startsWith('app_pub_')) return app.id
  return portalAppIdForReport(reportNameOfApp(app))
}

const statusUpdating = ref(false)

/** 页面刷新后同步真实发布页状态，避免配置台本地状态与后台不一致 */
const syncBoundAppStatus = async (app) => {
  if (!app) return
  const portalAppId = String(app.id).startsWith('app_pub_')
    ? app.id
    : portalAppIdForReport(reportNameOfApp(app))
  try {
    const real = await appCenterApi.appGet({ app_id: portalAppId })
    if (real?.status) app.status = real.status
  } catch {
    // 未发布过页面时保持本地状态
  }
}
watch(boundApp, (app) => { syncBoundAppStatus(app) }, { immediate: true })

const offlineApp = async () => {
  if (!boundApp.value) return
  const portalAppId = portalAppIdOfBoundApp()
  statusUpdating.value = true
  try {
    // 停用真实发布页：后端同时把智慧应用中心左侧菜单隐藏
    if (portalAppId) {
      await appCenterApi.appStatus({ app_id: portalAppId, status: '已停用' })
    }
    boundApp.value.status = '已停用'
    recordLog('停用应用', `应用已停用，智慧应用中心菜单已隐藏（${portalAppId || '未发布页面'}）`)
    store.pushActivity({ type: 'status', title: `停用应用 ${boundApp.value.name}`, detail: `菜单已隐藏：${portalAppId || '-'}` })
    ElMessage.warning('应用已停用，智慧应用中心下已不再显示该页面')
  } catch (err) {
    ElMessage.error(`停用失败：${err?.message || err}`)
  } finally {
    statusUpdating.value = false
  }
}

const onlineApp = async () => {
  if (!boundApp.value) return
  const portalAppId = portalAppIdOfBoundApp()
  statusUpdating.value = true
  try {
    // 启用真实发布页：恢复智慧应用中心左侧菜单显示
    if (portalAppId) {
      await appCenterApi.appStatus({ app_id: portalAppId, status: '已发布' })
    }
    boundApp.value.status = '已发布'
    recordLog('启用应用', `应用已恢复上线，智慧应用中心菜单已恢复（${portalAppId || '未发布页面'}）`)
    store.pushActivity({ type: 'status', title: `启用应用 ${boundApp.value.name}`, detail: `菜单已恢复：${portalAppId || '-'}` })
    ElMessage.success('应用已启用，智慧应用中心下恢复显示该页面')
  } catch (err) {
    ElMessage.error(`启用失败：${err?.message || err}`)
  } finally {
    statusUpdating.value = false
  }
}

/** 删除应用：从后端删除后，应用清单中不再显示 */
const removeApp = async () => {
  const app = boundApp.value
  if (!app) return
  try {
    await ElMessageBox.confirm(
      `确认删除应用「${app.name}」吗？删除后将从应用清单中移除，且不可恢复。`,
      '删除应用',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  const appId = app.id
  try {
    await appCenterApi.appDelete({ app_id: appId })
    realAppIds.value = realAppIds.value.filter((id) => id !== appId)
    const index = store.apps.findIndex((item) => item.id === appId)
    if (index >= 0) store.apps.splice(index, 1)
    selectedAppId.value = appList.value[0]?.id || ''
    ElMessage.success(`应用「${app.name}」已删除`)
  } catch (err) {
    ElMessage.error(`删除失败：${err?.message || err}`)
  }
}

const saveThemeConfig = () => {
  if (boundApp.value) {
    boundApp.value.status = '草稿'
    boundApp.value.testPassed = false
  }
  recordLog('保存草稿', '更新模板区块组件与元数据映射，需重新运行测试后才能提交审核')
  ElMessage.success(`已保存「${activeTheme.value.name}」草稿配置`)
}

const submitForReview = () => {
  if (!boundApp.value) return
  boundApp.value.status = '审核中'
  recordLog('提交审核', '发起上线前配置合规性审核')
  ElMessage.info('已提交审核')
}

const publishing = ref(false)

const publishVersion = async () => {
  if (!boundApp.value) return
  publishing.value = true
  try {
    // 发布名称取「报告模板名称」输入框：作为智慧应用中心新增页面的名称
    const reportName = String(pageConfig.value?.result?.outputs?.report?.template || '').trim()
      || boundApp.value.name
    // 先同步页面槽位与流程绑定到真实后端，再执行发布动作
    await syncPageToBackend()
    // 配置台发布 = 在智慧应用中心新增一个独立页面（同名重复发布只更新同一个页面）
    try {
      const portalAppId = portalAppIdForReport(reportName)
      const cfg = store.ensurePageConfig(boundApp.value.id)
      const slots = (cfg?.result?.slots || activeTheme.value?.slots || []).map((slot) => ({
        ...slot,
        sourceTypes: ['rules'],
        flowId: slot.flowId || defaultFlowForComponent(slot.componentId)?.flow_id || '',
      }))
      await appCenterApi.pageSave({
        app_id: portalAppId,
        app_name: reportName,
        config: {
          datasetId: cfg?.datasetId || boundApp.value.datasetId || 'ds_rd_proc_v1',
          form: cfg?.form,
          steps: cfg?.steps,
          sources: cfg?.sources,
          result: { ...(cfg?.result || {}), slots },
        },
      })
      await appCenterApi.pagePublish({ app_id: portalAppId })
    } catch (err) {
      console.warn('[配置台] 门户页面发布失败：', err?.message || err)
      ElMessage.warning('智慧应用中心页面发布失败，请检查后端服务')
    }
    // 发布前走一次模拟审核接口，返回发布单号与各项审计结果
    const res = await mockApi.postAction('publish', {
      appId: boundApp.value.id,
      themeId: activeTheme.value.id,
      slots: previewSlots.value.length,
    })
    const num = parseFloat(boundApp.value.version.replace('v', '')) || 1.0
    boundApp.value.version = `v${(num + 0.1).toFixed(1)}`
    boundApp.value.status = '已发布'
    boundApp.value.releaseNo = res.releaseNo
    if (boundApp.value.id) {
      try {
        await appCenterApi.pagePublish({ app_id: boundApp.value.id })
      } catch (err) {
        console.warn('[配置台] 后端页面发布失败：', err?.message || err)
      }
    }
    const passed = res.auditItems.filter((i) => i.result === '通过').length
    recordLog(
      '发布上线',
      `发布新版本 ${boundApp.value.version} · 发布单 ${res.releaseNo} · 审计 ${passed}/${res.auditItems.length} 项通过`,
    )
    store.pushActivity({
      type: 'publish',
      title: `发布应用 ${boundApp.value.name} ${boundApp.value.version}`,
      detail: `发布单 ${res.releaseNo} · 审计 ${passed}/${res.auditItems.length} 通过`,
    })
    // 刷新应用清单，让刚发布的页面立即出现在列表
    await loadBackendApps()
    ElNotification({
      title: `已发布 ${boundApp.value.version}`,
      message: `发布单 ${res.releaseNo}｜${res.auditItems.map((i) => i.item).join('、')} 均通过`,
      type: 'success',
      duration: 4000,
    })
  } catch (err) {
    ElMessage.error(`发布失败：${err.message}`)
  } finally {
    publishing.value = false
  }
}

const rollbackVersion = () => {
  if (!boundApp.value) return
  const num = parseFloat(boundApp.value.version.replace('v', '')) || 1.1
  boundApp.value.version = `v${Math.max(1.0, num - 0.1).toFixed(1)}`
  boundApp.value.status = '已发布'
  recordLog('版本回退', `回退至历史稳定版本 ${boundApp.value.version}`)
  ElMessage.warning(`已回退至 ${boundApp.value.version}`)
}

// 配置台只负责装配，预览直接打开该应用的页面，不再另开“引导式/正式页”两条路径
const openRuntimePage = () => {
  const appId = boundApp.value?.id
  router.push(appId ? `/bdac_app/runtime/${appId}` : activeTheme.value.routePath)
}

const createTheme = async () => {
  if (!newThemeForm.value.name.trim()) {
    ElMessage.warning('请输入页面名称')
    return
  }
  const created = store.addCustomTheme(newThemeForm.value.name.trim(), newThemeForm.value.category.trim() || '自定义主题', newThemeForm.value.templateId)
  // 页面必须归属于某个应用才会被访问到：同步生成草稿应用，发布后自动出现在门户的应用目录
  const ownerAppId = `app_custom_${String(created.id).replace('theme_', '')}`
  if (!store.apps.some(a => a.id === ownerAppId)) {
    store.apps.unshift({
      id: ownerAppId,
      themeId: created.id,
      name: created.name,
      category: created.category,
      version: 'v1.0',
      status: '草稿',
      owner: '当前配置员',
      permission: '机载研云 · 全租户授权',
      datasetId: created.datasetId,
      boundModel: '待绑定已发布模型',
      artifacts: ['专题看板', '引导式分析', 'RESTful API'],
      visits: 0,
      updatedAt: nowTimeString(),
      routePath: `/bdac_app/result/${ownerAppId}`,
      desc: '由页面配置台新建的分析页面，发布后自动进入智慧应用目录。',
      appType: 'dashboard',
      bidItemNo: 0,
      scenario: created.category,
      persona: '业务分析人员',
      inputs: '数据源 · 元数据口径 · 时间窗口',
      outputs: ['专题看板'],
      resultThemeId: created.id,
    })
  }
  store.activeConfigThemeId = created.id
  // 新应用立刻生成默认三页配置，并切换为当前配置对象
  store.ensurePageConfig(ownerAppId)
  // 同步创建真实应用主数据与页面配置，智慧应用中心即可看到该页面
  await syncAppById(ownerAppId)
  await loadBackendApps()
  selectedAppId.value = ownerAppId
  configTab.value = 'form'
  newThemeDialogVisible.value = false
  newThemeForm.value = { name: '', category: '专项协同分析', templateId: 'tpl_four_zone' }
  ElMessage.success(`已新建应用「${created.name}」，先配表单页与步骤页，再装配结果页`)
}
</script>

<style scoped>
.cfg-page {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 10px;
  height: calc(100vh - 122px);
  min-height: 600px;
}

.cfg-title-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 8px 14px;
  background: #fff;
  border: 1px solid var(--art-card-border);
  border-radius: 6px;
  flex-shrink: 0;
}

.ctb-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ctb-left h2 {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #323251;
}

.ctb-right {
  font-size: 11.5px;
  color: #909399;
}

.cfg-workbench {
  display: grid;
  grid-template-columns: 225px 1fr 365px;
  gap: 10px;
  flex: 1;
  min-height: 0;
}

.lc-full {
  width: 100%;
  margin-top: 6px;
}

.perm-current {
  margin-top: 10px;
  font-size: 12px;
  color: #606266;
}

.cfg-field-card {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  padding: 8px 10px;
  margin-bottom: 8px;
  background: #fafbfc;
}

.cfg-field-card.is-active {
  border-color: #36B4BD;
  background: #f2fbfb;
}

.cfc-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12.5px;
  color: #323251;
  margin-bottom: 6px;
}

.sim-config-body {
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.sf-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.sf-label {
  font-size: 12px;
  color: #606266;
}

.sf-label em {
  color: #f56c6c;
  font-style: normal;
}

.sf-meta {
  font-size: 11.5px;
  color: #a8abb2;
}

.sim-empty {
  font-size: 12px;
  color: #a8abb2;
  padding: 16px 0;
}

/* 专项应用专属结果页预览：三区块结构与通用模板槽位同构 */
.sim-ded-block {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fff;
  padding: 10px 12px;
}

.sdb-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.sdb-title {
  font-size: 12.5px;
  font-weight: 600;
  color: #323251;
}

.sdb-sub {
  font-size: 11px;
  color: #a8abb2;
}

.sd-insights {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.sd-insight {
  display: flex;
  gap: 8px;
  padding: 8px 10px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fafbfc;
}

.sdi-title {
  font-size: 12.5px;
  font-weight: 600;
  color: #303133;
}

.sdi-text {
  margin-top: 2px;
  font-size: 12px;
  color: #606266;
  line-height: 1.6;
}

/* 右侧：专属结果页结构说明 */
.ded-structure {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.ds-item {
  display: flex;
  gap: 8px;
  padding: 8px 10px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fafbfc;
}

.ds-idx {
  flex: 0 0 18px;
  height: 18px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: #36B4BD;
  color: #fff;
  font-size: 11px;
}

.ds-name {
  font-size: 12.5px;
  font-weight: 600;
  color: #323251;
}

.ds-desc {
  margin-top: 2px;
  font-size: 11.5px;
  color: #909399;
  line-height: 1.5;
}

.sd-kpis {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
  margin-bottom: 10px;
}

.sd-tag-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 10px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fafbfc;
}

.sd-tag-row strong {
  font-size: 14px;
  color: #303133;
}

.sdt-unit {
  font-size: 11px;
  color: #909399;
  white-space: nowrap;
}

.sdt-units {
  margin-left: auto;
  font-size: 11px;
  color: #7987a1;
  text-align: right;
  line-height: 1.4;
}

.sd-note {
  margin-top: 8px;
  font-size: 11.5px;
  color: #a8abb2;
  line-height: 1.6;
}

.sim-output {
  margin-top: 6px;
  padding-top: 8px;
  border-top: 1px dashed var(--el-border-color-lighter);
  font-size: 11.5px;
  color: #7987a1;
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.sv-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.sv-title {
  font-size: 13px;
  font-weight: 600;
  color: #323251;
}

.sv-no {
  font-size: 11px;
  color: #a8abb2;
}

.sv-tip {
  font-size: 12px;
  color: #606266;
  line-height: 1.6;
  padding: 8px 10px;
  border-left: 3px solid #36B4BD;
  border-radius: 4px;
  background: #f7fbfb;
}

.sv-ctx {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  font-size: 11.5px;
  color: #909399;
}

.sv-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.sv-sub-h {
  font-size: 12px;
  font-weight: 600;
  color: #323251;
  margin-bottom: 6px;
}

.sv-model-list,
.sv-rule-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.sv-model-item {
  display: flex;
  align-items: flex-start;
  gap: 4px;
  padding: 7px 9px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fafbfc;
}

.sv-model-item.is-active {
  border-color: #36B4BD;
  background: #f2fbfb;
}

.sv-model-name {
  font-size: 12px;
  color: #303133;
}

.sv-model-meta {
  font-size: 10.5px;
  color: #909399;
  margin-top: 2px;
}

.sv-rule-item {
  padding: 7px 9px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background: #fafbfc;
}

.sv-rule-expr {
  display: block;
  margin: 3px 0 0 24px;
  font-size: 10.5px;
  color: #2b9097;
  word-break: break-all;
}

.sv-note {
  font-size: 11.5px;
  color: #7987a1;
  padding: 6px 9px;
  border-radius: 4px;
  background: #fafbfc;
  border: 1px dashed var(--el-border-color-lighter);
}

.out-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 0;
  font-size: 12px;
  color: #606266;
}

.out-label {
  min-width: 34px;
  color: #323251;
  font-weight: 500;
}

.out-note {
  font-size: 11px;
  color: #a8abb2;
}

.sv-footer {
  display: flex;
  gap: 8px;
  margin-top: 4px;
}

.cfg-theme-sidebar {
  padding: 12px 10px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  overflow: hidden;
}

.ts-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.ts-title {
  font-size: 14.5px;
  font-weight: 600;
  color: #323251;
}

.ts-group-label {
  font-size: 12px;
  color: #909399;
  padding: 0 4px;
}

.ts-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  flex: 1;
  overflow-y: auto;
}

.ts-item {
  padding: 9px 10px;
  border-radius: 6px;
  border: 1px solid transparent;
  cursor: pointer;
}

.ts-item:hover {
  background-color: #f5f7fa;
}

.ts-item.is-active {
  background-color: #eaf7f8;
  border-color: #c2e8eb;
}

.ts-item-name {
  font-size: 13px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 2px;
}

.ts-item.is-active .ts-item-name {
  color: #36B4BD;
}

.ts-item-sub {
  font-size: 11px;
  color: #7987a1;
}

.ts-item-route {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-top: 4px;
  font-size: 10.5px;
  color: #a8abb2;
}

.ts-item-route span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ts-group-hint {
  display: block;
  margin-top: 2px;
  font-size: 10.5px;
  color: #a8abb2;
}

.ts-scope-note {
  padding: 8px 10px;
  border-radius: 6px;
  background: #f6f8fa;
  border: 1px dashed #d5dae2;
}

.tsn-h {
  font-size: 11.5px;
  font-weight: 600;
  color: #606266;
  margin-bottom: 3px;
}

.tsn-t {
  font-size: 10.5px;
  line-height: 1.6;
  color: #909399;
}

.ts-lifecycle-card {
  padding: 10px;
  border-radius: 6px;
  background: #fafbfc;
  border: 1px solid var(--el-border-color-lighter);
}

.lc-h {
  font-size: 12px;
  font-weight: 600;
  color: #323251;
  margin-bottom: 6px;
}

.lc-r {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
  color: #606266;
  margin-bottom: 6px;
}

.lc-btns {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px;
}

.cfg-preview-stage {
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.preview-flow {
  padding: 10px 14px 0;
  flex-shrink: 0;
}

.preview-toolbar {
  height: 46px;
  padding: 0 14px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;
}

.pt-left,
.pt-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.pt-label {
  font-size: 12px;
  color: #7987a1;
}

.preview-canvas-wrap {
  flex: 1;
  overflow-y: auto;
  padding: 14px;
  background-color: #f4f6f8;
  background-image: radial-gradient(#d8dee6 1px, transparent 1px);
  background-size: 14px 14px;
}

.preview-frame {
  background: #fafbfc;
  border: 1px solid rgba(0, 0, 0, 0.1);
  border-radius: 8px;
  padding: 12px;
}

.sim-page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  background: #fff;
  border: 1px solid var(--art-card-border);
  border-radius: 6px;
  margin-bottom: 10px;
}

.sim-brand {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #323251;
}

.sim-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #36B4BD;
}

.sim-meta {
  font-size: 12px;
  color: #7987a1;
}

.sim-slots-grid {
  display: grid;
  grid-template-columns: repeat(24, 1fr);
  gap: 12px;
}

.slot-dropzone {
  position: relative;
  padding: 6px;
  border: 1.5px dashed #f56c6c;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.65);
  cursor: pointer;
}

.slot-dropzone.span-12 {
  grid-column: span 12;
}

.slot-dropzone.span-24 {
  grid-column: span 24;
}

.slot-dropzone.is-selected {
  border: 2px dashed #36B4BD;
  background: rgba(234, 247, 248, 0.5);
}

.slot-corner-badge {
  position: absolute;
  top: -10px;
  left: 10px;
  z-index: 3;
  font-size: 11px;
  font-weight: 500;
  padding: 1px 8px;
  border-radius: 4px;
  color: #fff;
  background: #f56c6c;
}

.slot-corner-badge.is-selected {
  background: #36B4BD;
}

.cfg-inspector {
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.ins-top-bar {
  padding: 12px 14px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.ins-title {
  font-size: 14.5px;
  font-weight: 600;
  color: #323251;
}

.ins-sub {
  font-size: 11px;
  color: #909399;
  margin-top: 2px;
}

.ins-scroll {
  flex: 1;
}

.ins-body {
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.ins-sec-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.ins-hint {
  margin-bottom: 10px;
  padding: 7px 9px;
  border-left: 3px solid #36B4BD;
  border-radius: 4px;
  background: #f7fbfb;
  font-size: 11.5px;
  line-height: 1.6;
  color: #606266;
}

.ins-empty {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 12px 10px;
  border: 1px dashed var(--el-border-color);
  border-radius: 6px;
  font-size: 12px;
  color: #909399;
}

.sec-title {
  font-size: 13px;
  font-weight: 600;
  color: #323251;
}

.sec-code {
  font-size: 11px;
  color: #7987a1;
}

.tpl-wireframe-card {
  padding: 10px;
  border-radius: 6px;
  border: 1px solid var(--el-border-color-lighter);
  background: #fafbfc;
}

.tw-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  margin-bottom: 8px;
}

.tw-sketch {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 4px;
  padding: 6px;
  background: #fff;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 4px;
}

.tw-block {
  height: 22px;
  border-radius: 3px;
  background: #c2e8eb;
  color: #206c71;
  font-size: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 500;
}

.tw-block.w-half {
  grid-column: span 1;
}

.tw-block.w-full {
  grid-column: span 2;
}

.slot-forms {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.sfc-api {
  margin: 2px 0 8px;
  padding: 8px 9px;
  border: 1px dashed var(--el-border-color);
  border-radius: 6px;
  background: #fafbfc;
}

.sfc-api-params {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 6px;
}

.sfc-api-test {
  display: flex;
  align-items: center;
  gap: 10px;
}

.sfc-api-ok {
  font-size: 11px;
  color: #2b9097;
}

.sfc-api-ok.is-fail {
  color: #c45656;
}

.sfc-api-json {
  margin: 6px 0 0;
  padding: 8px 10px;
  max-height: 180px;
  overflow: auto;
  border-radius: 5px;
  background: #1e293b;
  color: #cbd5e1;
  font-size: 10.5px;
  line-height: 1.6;
}

.slot-form-card {
  padding: 10px 12px;
  border-radius: 6px;
  border: 1px solid var(--el-border-color-lighter);
  background: #fff;
  cursor: pointer;
}

.slot-form-card.is-selected {
  border: 1.5px solid #36B4BD;
  background: #fbfefe;
}

.slot-form-card.is-dragging {
  opacity: 0.45;
  border-style: dashed;
}

.sfc-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  padding-bottom: 6px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.sfc-head-left {
  display: flex;
  align-items: center;
  gap: 6px;
}

.sfc-head-ops {
  display: flex;
  align-items: center;
  gap: 2px;
}

.drag-handle {
  font-size: 12px;
  color: #b1b7c3;
  cursor: grab;
  letter-spacing: -2px;
  user-select: none;
}

.sfc-label {
  font-size: 13px;
  font-weight: 600;
  color: #323251;
}

.slot-add-row {
  display: flex;
  gap: 8px;
  align-items: center;
  padding-top: 4px;
}

.sfc-form :deep(.el-form-item) {
  margin-bottom: 8px;
}

.sfc-form :deep(.el-form-item__label) {
  font-size: 12px;
  color: #606266;
  padding-bottom: 2px;
}

.sfc-flow-preview {
  margin-top: 6px;
  width: 100%;
}

.sfc-flow-hint {
  margin-top: 2px;
  font-size: 11.5px;
  line-height: 1.5;
  color: #a8abb2;
}
</style>
