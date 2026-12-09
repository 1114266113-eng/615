<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { CircleCheck, DataLine, Delete, Refresh, SetUp, Warning } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { DEDUP_RULE_DIALOG, FIX_RULE_DIALOG } from '../components/schemas'

  interface ChannelStat {
    channel: string
    raw: number
    dup: number
    missing: number
    fixed: number
    rate: string
  }

  const stats = ref<ChannelStat[]>([
    { channel: '飞控数据流', raw: 1284560, dup: 2140, missing: 8640, fixed: 42, rate: '0.67%' },
    { channel: '传感器数据流', raw: 2568000, dup: 6820, missing: 12400, fixed: 118, rate: '0.48%' },
    { channel: '武器总线数据', raw: 512000, dup: 420, missing: 2100, fixed: 12, rate: '0.41%' },
    { channel: '飞行员行为数据', raw: 1540000, dup: 3860, missing: 9800, fixed: 64, rate: '0.64%' },
    { channel: '生理数据', raw: 3840000, dup: 5180, missing: 30200, fixed: 90, rate: '0.79%' },
    { channel: '座舱语音', raw: 4600, dup: 0, missing: 36, fixed: 0, rate: '0.78%' }
  ])

  const dedupRule = {
    keys: '场次标识 + 通道标识 + 采样时标',
    window: '200 ms 滑动窗口哈希索引',
    priority: '机载直录 > 遥测下传 > 仿真回放'
  }

  const fixRule = {
    check: '值域 / 变化率 / 关联校验 + IQR、Z 值统计判据',
    text: '文本规范化：全半角、编码、单位写法、时间格式',
    missing: '短时线性/PCHIP，状态量前值保持；长时默认值或无效区间'
  }

  const dedupVisible = ref(false)
  const fixVisible = ref(false)

  const onDedupSubmit = () => {
    dedupVisible.value = false
    ElMessage.success('去重规则已保存（演示数据，未接后端）')
  }

  const onFixSubmit = () => {
    fixVisible.value = false
    ElMessage.success('校正与补全规则已保存（演示数据，未接后端）')
  }

  const detail = (row: ChannelStat) =>
    ElMessage.info(`「${row.channel}」去重明细：重复 ${row.dup} 条，缺失 ${row.missing} 条，校正 ${row.fixed} 条`)
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>去重校正与缺失插补</h3>
        <p>
          按“场次 + 通道 + 采样时标”三键判重，支持离线批量与在线流式去重；对越界、毛刺与关联不一致的数据按规则校正，
          缺失数据按短时插值与长时默认值分级处理。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="SetUp" @click="dedupVisible = true">
          配置去重规则
        </ss:HButton>
        <ss:HButton size="small" :icon="SetUp" @click="fixVisible = true">配置校正与补全</ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="detail(stats[0])">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange"><ss:HIcon><Delete /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">18,420</div>
          <div class="cc-stat-label">已去重记录</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue"><ss:HIcon><DataLine /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">63,176</div>
          <div class="cc-stat-label">缺失补全点</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green"><ss:HIcon><CircleCheck /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">326</div>
          <div class="cc-stat-label">校正记录</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-red"><ss:HIcon><Warning /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">1.8%</div>
          <div class="cc-stat-label">平均缺失率</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>通道治理结果</h4>
          <span class="cc-card-sub">去重 / 校正 / 补缺</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="stats" border height="100%">
            <ss:HGridColumn prop="channel" label="通道" min-width="140" show-overflow-tooltip />
            <ss:HGridColumn prop="raw" label="原始条数" width="110" align="right" />
            <ss:HGridColumn prop="dup" label="重复条数" width="100" align="right" />
            <ss:HGridColumn prop="missing" label="缺失条数" width="100" align="right" />
            <ss:HGridColumn prop="fixed" label="校正条数" width="100" align="right" />
            <ss:HGridColumn prop="rate" label="缺失率" width="90" align="right" />
            <ss:HGridColumn label="操作" width="80" fixed="right" align="center">
              <template #default="{ row }">
                <ss:HButton size="small" @click="detail(row)">明细</ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>去重规则</h4>
          <ss:HButton size="small" type="primary" @click="dedupVisible = true">配置</ss:HButton>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">判重主键</span>
          <span class="cc-kv-value">{{ dedupRule.keys }}</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">滑动窗口</span>
          <span class="cc-kv-value">{{ dedupRule.window }}</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">来源优先级</span>
          <span class="cc-kv-value">{{ dedupRule.priority }}</span>
        </div>

        <div class="cc-card-head" style="margin-top: 14px">
          <h4>校正规则</h4>
          <ss:HButton size="small" type="primary" @click="fixVisible = true">配置</ss:HButton>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">校验判据</span>
          <span class="cc-kv-value">{{ fixRule.check }}</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">文本规范</span>
          <span class="cc-kv-value">{{ fixRule.text }}</span>
        </div>

        <div class="cc-card-head" style="margin-top: 14px">
          <h4>缺失补全</h4>
          <ss:HButton size="small" type="primary" @click="fixVisible = true">配置</ss:HButton>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">分级策略</span>
          <span class="cc-kv-value">{{ fixRule.missing }}</span>
        </div>
        <div class="cc-tip" style="margin-top: 10px">
          插值生成点与实测点分别标识；缺失率超阈值仅做质量预警，不自动修补。
        </div>
      </div>
    </div>

    <FormDialog
      v-model="dedupVisible"
      title="配置去重规则"
      :sections="DEDUP_RULE_DIALOG"
      submit-text="保存规则"
      @submit="onDedupSubmit"
    />
    <FormDialog
      v-model="fixVisible"
      title="配置校正与缺失补全"
      :sections="FIX_RULE_DIALOG"
      submit-text="保存规则"
      @submit="onFixSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
