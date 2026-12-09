<script setup lang="ts">
  import { computed, nextTick, onMounted, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { Refresh, Search } from '@element-plus/icons-vue'
  import request from '@/utils/http'

  const post = (url: string, data: Record<string, any> = {}) =>
    request.post({ url, data, showErrorMessage: false })

  interface MenuAccount {
    user_id: string
    account: string
    user_name: string
    status?: number
  }
  interface MenuNode {
    id: string
    label: string
    parent_id?: string
    hidden?: boolean
    children?: MenuNode[]
  }

  const accounts = ref<MenuAccount[]>([])
  const keyword = ref('')
  const loadingUsers = ref(false)
  const loadingTree = ref(false)
  const saving = ref(false)
  const selectedAccount = ref<MenuAccount | null>(null)
  const treeData = ref<MenuNode[]>([])
  const checkedKeys = ref<string[]>([])
  const treeRef = ref<any>()

  const loadAccounts = async () => {
    loadingUsers.value = true
    try {
      const res: any = await post('/data/UserMenuVisibilityUsers', { keyword: keyword.value.trim() })
      accounts.value = Array.isArray(res) ? res : []
      if (!selectedAccount.value && accounts.value.length) {
        await selectAccount(accounts.value[0])
      }
    } catch (err: any) {
      ElMessage.error(`账号列表加载失败：${err?.message || err}`)
    } finally {
      loadingUsers.value = false
    }
  }

  const collectIds = (nodes: MenuNode[]): string[] => {
    const ids: string[] = []
    const walk = (list: MenuNode[]) => {
      list.forEach((node) => {
        ids.push(node.id)
        if (node.children?.length) walk(node.children)
      })
    }
    walk(nodes)
    return ids
  }
  const collectVisibleIds = (nodes: MenuNode[]): string[] => {
    const ids: string[] = []
    const walk = (list: MenuNode[]) => {
      list.forEach((node) => {
        if (!node.hidden) ids.push(node.id)
        if (node.children?.length) walk(node.children)
      })
    }
    walk(nodes)
    return ids
  }

  const allIds = computed(() => collectIds(treeData.value))
  const visibleCount = computed(() => collectVisibleIds(treeData.value).length)
  const hiddenCount = computed(() => Math.max(0, allIds.value.length - visibleCount.value))

  const applyChecked = async () => {
    await nextTick()
    treeRef.value?.setCheckedKeys(collectVisibleIds(treeData.value))
  }

  const selectAccount = async (row: MenuAccount) => {
    selectedAccount.value = row
    loadingTree.value = true
    try {
      const res: any = await post('/data/UserMenuVisibilityTree', { account: row.account })
      treeData.value = Array.isArray(res?.nodes) ? res.nodes : []
      checkedKeys.value = collectVisibleIds(treeData.value)
      await applyChecked()
    } catch (err: any) {
      treeData.value = []
      ElMessage.error(`页面树加载失败：${err?.message || err}`)
    } finally {
      loadingTree.value = false
    }
  }

  const checkAll = () => {
    treeRef.value?.setCheckedKeys(allIds.value)
  }
  const uncheckAll = () => {
    treeRef.value?.setCheckedKeys([])
  }

  const save = async () => {
    if (!selectedAccount.value) {
      ElMessage.warning('请先选择账号')
      return
    }
    const checked = treeRef.value?.getCheckedKeys?.() || []
    const halfChecked = treeRef.value?.getHalfCheckedKeys?.() || []
    const visible = new Set<string>([...checked, ...halfChecked])
    const hidden = allIds.value.filter((id) => !visible.has(id))
    saving.value = true
    try {
      await post('/data/UserMenuVisibilitySave', {
        account: selectedAccount.value.account,
        hidden_ids: hidden,
      })
      ElMessage.success(
        hidden.length ? `已保存，${hidden.length} 个页面对该账号隐藏` : '已保存，该账号显示全部页面',
      )
      const res: any = await post('/data/UserMenuVisibilityTree', {
        account: selectedAccount.value.account,
      })
      treeData.value = Array.isArray(res?.nodes) ? res.nodes : []
      checkedKeys.value = collectVisibleIds(treeData.value)
      await applyChecked()
    } catch (err: any) {
      ElMessage.error(`保存失败：${err?.message || err}`)
    } finally {
      saving.value = false
    }
  }

  onMounted(loadAccounts)
</script>

<template>
  <div class="umv-page">
    <div class="umv-head">
      <div>
        <h3>页面显隐配置</h3>
        <p>以账号为维度勾选页面：勾选表示显示，取消勾选表示隐藏；父级取消勾选会连同其子页面一起隐藏。</p>
      </div>
      <el-button :icon="Refresh" size="small" :loading="loadingUsers" @click="loadAccounts">刷新账号</el-button>
    </div>

    <div class="umv-layout">
      <el-card shadow="never" class="umv-users">
        <template #header>
          <div class="umv-card-head">
            <span>账号列表</span>
            <el-tag size="small" type="info">共 {{ accounts.length }} 个</el-tag>
          </div>
        </template>
        <div class="umv-search">
          <el-input v-model="keyword" size="small" clearable placeholder="搜索账号 / 姓名" @keyup.enter="loadAccounts">
            <template #append>
              <el-button :icon="Search" @click="loadAccounts" />
            </template>
          </el-input>
        </div>
        <el-table
          :data="accounts"
          size="small"
          height="calc(100vh - 320px)"
          v-loading="loadingUsers"
          highlight-current-row
          @row-click="selectAccount"
        >
          <el-table-column prop="account" label="账号" min-width="100" show-overflow-tooltip />
          <el-table-column prop="user_name" label="姓名" min-width="90" show-overflow-tooltip />
        </el-table>
      </el-card>

      <el-card shadow="never" class="umv-tree-card">
        <template #header>
          <div class="umv-card-head">
            <span>
              页面显示 / 隐藏
              <b v-if="selectedAccount" class="umv-current">· {{ selectedAccount.account }}</b>
            </span>
            <div class="umv-actions">
              <el-tag size="small" type="success">显示 {{ visibleCount }}</el-tag>
              <el-tag size="small" type="danger">隐藏 {{ hiddenCount }}</el-tag>
              <el-button size="small" @click="checkAll">全选显示</el-button>
              <el-button size="small" @click="uncheckAll">全部隐藏</el-button>
              <el-button size="small" type="primary" :loading="saving" @click="save">保存</el-button>
            </div>
          </div>
        </template>
        <div class="umv-tree" v-loading="loadingTree">
          <el-tree
            ref="treeRef"
            :data="treeData"
            :props="{ label: 'label', children: 'children' }"
            node-key="id"
            show-checkbox
            check-strictly
            default-expand-all
            :expand-on-click-node="false"
          />
          <el-empty v-if="!treeData.length && !loadingTree" description="请选择左侧账号查看页面权限" />
        </div>
      </el-card>
    </div>
  </div>
</template>

<style scoped>
  .umv-page {
    display: flex;
    flex-direction: column;
    gap: 12px;
    height: 100%;
    padding: 15px;
    box-sizing: border-box;
    background-color: #f5f7fa;
  }

  .umv-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
  }

  .umv-head h3 {
    margin: 0 0 6px;
    font-size: 18px;
    font-weight: 600;
    color: #303133;
  }

  .umv-head p {
    margin: 0;
    font-size: 12.5px;
    color: #7987a1;
  }

  .umv-layout {
    flex: 1;
    min-height: 0;
    display: flex;
    gap: 12px;
  }

  .umv-users {
    width: 300px;
    flex: 0 0 300px;
    display: flex;
    flex-direction: column;
  }

  .umv-users :deep(.el-card__body) {
    display: flex;
    flex-direction: column;
    gap: 10px;
    min-height: 0;
  }

  .umv-tree-card {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
  }

  .umv-tree-card :deep(.el-card__body) {
    min-height: 0;
    overflow: auto;
  }

  .umv-card-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    font-size: 13px;
    font-weight: 600;
    color: #323251;
  }

  .umv-current {
    color: #36b4bd;
    margin-left: 4px;
  }

  .umv-actions {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .umv-search {
    flex-shrink: 0;
  }

  .umv-tree {
    min-height: 200px;
  }
</style>
