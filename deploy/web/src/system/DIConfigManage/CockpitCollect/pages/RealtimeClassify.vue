<script setup lang="ts">
  import { onMounted, onUnmounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { Refresh, Plus } from '@element-plus/icons-vue'
  import { cc } from '../api'

  const loading = ref(false)
  const queues = ref<any[]>([])
  const channels = ref<any[]>([])
  const rules = ref<any[]>([])

  const dialogVisible = ref(false)
  const form = reactive<any>({})
  const matchTypes = ['端口', '来源IP', 'JSON字段', '设备标识', '帧长+同步字']
  const targets = ['航电-飞控', '航电-传感器', '航电-武器', '航电-电子对抗', '仿真场景', '飞行员行为', '飞行员生理', '领域知识']

  const load = async (silent = false) => {
    if (!silent) loading.value = true
    try {
      const [queueData, snapshot, ruleData]: any[] = await Promise.all([
        cc.queueStats(),
        cc.classifySnapshot(),
        cc.ruleList()
      ])
      queues.value = queueData.queues || []
      channels.value = snapshot.rows || []
      rules.value = ruleData.rows || []
    } catch (e: any) {
      if (!silent) ElMessage.error(e?.message || '加载分类数据失败')
    } finally {
      loading.value = false
    }
  }

  const openForm = (row?: any) => {
    Object.keys(form).forEach((key) => delete form[key])
    Object.assign(form, {
      rule_id: row?.rule_id || '',
      rule_name: row?.rule_name || '',
      match_type: row?.match_type || '端口',
      match_value: row?.match_value || '',
      target: row?.target || '航电-飞控',
      priority: row?.priority ?? 50,
      enabled: row?.enabled ?? 1,
      remark: row?.remark || ''
    })
    dialogVisible.value = true
  }

  const submit = async () => {
    if (!form.rule_name || !form.match_value) return ElMessage.warning('请填写规则名称与匹配值')
    try {
      await cc.ruleSave({ ...form })
      ElMessage.success('规则已保存')
      dialogVisible.value = false
      await load()
    } catch (e: any) {
      ElMessage.error(e?.message || '保存失败')
    }
  }

  const removeRule = async (row: any) => {
    try {
      await ElMessageBox.confirm(`确认删除规则「${row.rule_name}」？`, '提示', { type: 'warning' })
      await cc.ruleDelete(row.rule_id)
      ElMessage.success('已删除')
      await load()
    } catch (e: any) {
      if (e !== 'cancel') ElMessage.error(e?.message || '删除失败')
    }
  }

  let timer: any = null
  onMounted(() => {
    load()
    timer = setInterval(() => load(true), 5000)
  })
  onUnmounted(() => timer && clearInterval(timer))
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>跨平台实时读取与分类</h3>
        <p>
          实时流按“报文流 / 音视频流 / 文档流 / 事件流”四路分流，队列积压与吞吐取自真实报文、
          文件与事件台账；通道分类按规则优先级匹配，未命中时按数据源默认归类。
        </p>
      </div>
      <div class="cc-actions">
        <el-button :icon="Refresh" size="small" @click="load()">刷新</el-button>
        <el-button type="primary" :icon="Plus" size="small" @click="openForm()">新增分类规则</el-button>
      </div>
    </div>

    <div class="cc-stats">
      <div v-for="(queue, index) in queues" :key="queue.name" class="cc-stat">
        <div class="cc-stat-icon" :class="['is-blue', 'is-green', 'is-orange', 'is-purple'][index % 4]">
          {{ index + 1 }}
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ queue.total }}</div>
          <div class="cc-stat-label">{{ queue.name }} · 近 1 分钟 {{ queue.recent }}</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>通道实时分类结果</h4>
          <span class="cc-card-sub">规则优先，未命中按数据源默认</span>
        </div>
        <el-table :data="channels" v-loading="loading" size="small" height="100%" class="cc-table">
          <el-table-column prop="channel_name" label="通道" min-width="150" show-overflow-tooltip />
          <el-table-column prop="protocol" label="协议" width="86" />
          <el-table-column prop="port" label="端口" width="76" />
          <el-table-column prop="category" label="分类结果" width="130" />
          <el-table-column prop="rule" label="命中规则" min-width="120" show-overflow-tooltip />
          <el-table-column prop="packets" label="报文数" width="92" />
          <el-table-column prop="last_at" label="最近收数" width="150" />
        </el-table>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>分类规则</h4>
          <span class="cc-card-sub">{{ rules.length }} 条，按优先级降序</span>
        </div>
        <div class="cc-list">
          <div v-for="rule in rules" :key="rule.rule_id" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">
                {{ rule.rule_name }}
                <el-tag size="small" :type="rule.enabled === 1 ? 'success' : 'info'" style="margin-left: 6px">
                  {{ rule.enabled === 1 ? '启用' : '停用' }}
                </el-tag>
              </div>
              <div class="cc-list-desc">
                {{ rule.match_type }}：{{ rule.match_value }} → {{ rule.target }}（优先级 {{ rule.priority }}）
              </div>
            </div>
            <div>
              <el-button link type="primary" size="small" @click="openForm(rule)">编辑</el-button>
              <el-button link type="danger" size="small" @click="removeRule(rule)">删除</el-button>
            </div>
          </div>
          <el-empty v-if="!rules.length" description="暂无分类规则" :image-size="60" />
        </div>
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.rule_id ? '编辑分类规则' : '新增分类规则'" width="560px" destroy-on-close>
      <el-form :model="form" label-width="92px" size="small">
        <el-form-item label="规则名称" required><el-input v-model="form.rule_name" /></el-form-item>
        <el-form-item label="匹配方式">
          <el-select v-model="form.match_type" style="width: 100%">
            <el-option v-for="item in matchTypes" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="匹配值" required>
          <el-input v-model="form.match_value" placeholder="端口 51001~51004 / 来源 IP 前缀 / type=scene" />
        </el-form-item>
        <el-form-item label="目标分类">
          <el-select v-model="form.target" style="width: 100%" filterable allow-create>
            <el-option v-for="item in targets" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级"><el-input-number v-model="form.priority" :min="1" :max="99" /></el-form-item>
        <el-form-item label="启用"><el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" size="small" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped src="../common.css"></style>
