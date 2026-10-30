<script lang="ts" setup>
import { computed, nextTick, ref, watch } from 'vue'
import { ElDialog, ElCard, ElInput, ElButton, ElTable, ElTableColumn, ElPagination, ElTag, ElMessage } from 'element-plus'
import { Search, RefreshLeft } from '@element-plus/icons-vue'
import { getBindUsers } from '@/api/DIConfig/databaseManage'

/** 可查看该数据源的人员（ts_user.user_id 为人员权限表的关联字段） */
interface BindUser {
  user_id: string
  account: string
  user_name?: string
  department_name?: string
}

const props = defineProps<{
  visible: boolean
  selectedUsers: BindUser[]
}>()

const emit = defineEmits<{
  (e: 'update:visible', value: boolean): void
  (e: 'confirm', users: BindUser[]): void
}>()

const searchForm = ref({
  user_name: '',
  department_name: ''
})

const userList = ref<BindUser[]>([])
const pageInfo = ref({
  total: 0,
  pageSize: 10,
  currentPage: 1
})
const loading = ref(false)
const tableRef = ref()

// 已选人员（跨分页保留，弹窗确定后回写给调用方）
const chosen = ref<BindUser[]>([])

const chosenIds = computed(() => new Set(chosen.value.map((item) => item.user_id)))

/** 后端返回的列名大小写不统一（达梦可能返回大写），统一转小写 */
const normalizeRow = (row: any): BindUser => {
  const obj: any = {}
  for (const key in row) {
    obj[String(key).toLowerCase()] = row[key]
  }
  return {
    user_id: String(obj.user_id ?? ''),
    account: obj.account ?? '',
    user_name: obj.user_name ?? '',
    department_name: obj.department_name ?? ''
  }
}

const loadUsers = async () => {
  loading.value = true
  try {
    const res: any = await getBindUsers({
      user_name: searchForm.value.user_name,
      department_name: searchForm.value.department_name,
      start: pageInfo.value.currentPage,
      limit: pageInfo.value.pageSize
    })
    const rows: any[] = Array.isArray(res) ? res : (res?.data || [])
    userList.value = rows.map(normalizeRow).filter((item) => item.user_id)
    pageInfo.value.total = Array.isArray(res) ? userList.value.length : (res?.count ?? userList.value.length)
    await nextTick()
    syncSelection()
  } catch (err: any) {
    userList.value = []
    pageInfo.value.total = 0
    ElMessage.error('查询人员失败：' + (err?.message || '未知错误'))
  } finally {
    loading.value = false
  }
}

/** 分页 / 查询后，把已选人员在本页表格中勾上 */
const syncSelection = () => {
  if (!tableRef.value) return
  userList.value.forEach((row) => {
    tableRef.value.toggleRowSelection(row, chosenIds.value.has(row.user_id))
  })
}

const addUser = (row: BindUser) => {
  if (!row.user_id || chosenIds.value.has(row.user_id)) return
  chosen.value.push(row)
}

const removeUser = (userId: string) => {
  chosen.value = chosen.value.filter((item) => item.user_id !== userId)
}

const handleSelect = (selection: BindUser[], row: BindUser) => {
  if (selection.some((item) => item.user_id === row.user_id)) {
    addUser(row)
  } else {
    removeUser(row.user_id)
  }
}

const handleSelectAll = (selection: BindUser[]) => {
  if (selection.length) {
    userList.value.forEach(addUser)
  } else {
    userList.value.forEach((row) => removeUser(row.user_id))
  }
}

const handleSearch = () => {
  pageInfo.value.currentPage = 1
  loadUsers()
}

const handleReset = () => {
  searchForm.value.user_name = ''
  searchForm.value.department_name = ''
  pageInfo.value.currentPage = 1
  loadUsers()
}

const handlePageChange = () => {
  loadUsers()
}

const handleConfirm = () => {
  emit('confirm', chosen.value.map((item) => ({ ...item })))
  emit('update:visible', false)
}

const handleCancel = () => {
  emit('update:visible', false)
}

/** 每次打开弹窗，以调用方当前已绑定人员为初始值 */
const init = () => {
  chosen.value = (props.selectedUsers || [])
    .filter((item) => item?.user_id)
    .map((item) => ({ ...item, user_id: String(item.user_id) }))
  searchForm.value.user_name = ''
  searchForm.value.department_name = ''
  pageInfo.value.currentPage = 1
  loadUsers()
}

watch(
  () => props.visible,
  (val) => {
    if (val) init()
  }
)
</script>

<template>
  <ElDialog :model-value="visible" title="权限绑定人员" width="920px" top="6vh" append-to-body
    :close-on-click-modal="false" @close="handleCancel">
    <div class="bind-dialog">
      <ElCard class="bind-dialog__panel" shadow="never">
        <template #header>
          <span>人员列表</span>
        </template>
        <div class="bind-dialog__search">
          <ElInput v-model="searchForm.user_name" placeholder="姓名" clearable size="small" class="bind-dialog__input" />
          <ElInput v-model="searchForm.department_name" placeholder="所属单位" clearable size="small"
            class="bind-dialog__input bind-dialog__input--wide" />
          <ElButton type="primary" size="small" @click="handleSearch">
            <el-icon>
              <Search />
            </el-icon>
            查询
          </ElButton>
          <ElButton size="small" @click="handleReset">
            <el-icon>
              <RefreshLeft />
            </el-icon>
            重置
          </ElButton>
        </div>
        <div class="bind-dialog__table">
          <ElTable ref="tableRef" v-loading="loading" :data="userList" row-key="user_id" height="100%" size="small"
            border @select="handleSelect" @select-all="handleSelectAll">
            <ElTableColumn type="selection" width="46" />
            <ElTableColumn prop="user_name" label="姓名" min-width="90" show-overflow-tooltip />
            <ElTableColumn prop="account" label="账号" min-width="90" show-overflow-tooltip />
            <ElTableColumn prop="department_name" label="所属单位" min-width="110" show-overflow-tooltip />
          </ElTable>
        </div>
        <div class="bind-dialog__paging">
          <ElPagination v-model:current-page="pageInfo.currentPage" v-model:page-size="pageInfo.pageSize"
            :page-sizes="[10, 20, 30, 50]" :pager-count="5" small layout="total, sizes, prev, pager, next"
            :total="pageInfo.total" @size-change="handlePageChange" @current-change="handlePageChange" />
        </div>
      </ElCard>

      <ElCard class="bind-dialog__panel bind-dialog__panel--chosen" shadow="never">
        <template #header>
          <span>已选人员（{{ chosen.length }}）</span>
        </template>
        <div class="bind-dialog__chosen">
          <span v-if="!chosen.length" class="bind-dialog__empty">暂无已选人员，请在左侧勾选</span>
          <ElTag v-for="item in chosen" :key="item.user_id" class="bind-dialog__tag" size="small" closable
            @close="removeUser(item.user_id)">
            {{ item.user_name ? `${item.user_name}（${item.account}）` : item.account }}
          </ElTag>
        </div>
      </ElCard>
    </div>
    <template #footer>
      <ElButton @click="handleCancel">取消</ElButton>
      <ElButton type="primary" @click="handleConfirm">确定</ElButton>
    </template>
  </ElDialog>
</template>

<style scoped>
.bind-dialog {
  display: flex;
  gap: 12px;
  height: 460px;
}

.bind-dialog__panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.bind-dialog__panel--chosen {
  flex: 0 0 260px;
}

.bind-dialog__panel :deep(.el-card__header) {
  padding: 8px 12px;
  font-size: 13px;
  font-weight: 600;
}

.bind-dialog__panel :deep(.el-card__body) {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
  padding: 10px 12px;
}

.bind-dialog__search {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.bind-dialog__input {
  width: 100px;
}

.bind-dialog__input--wide {
  width: 130px;
}

.bind-dialog__table {
  flex: 1;
  min-height: 0;
}

.bind-dialog__paging {
  display: flex;
  justify-content: flex-end;
  margin-top: 10px;
}

.bind-dialog__chosen {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  display: flex;
  flex-wrap: wrap;
  align-content: flex-start;
  gap: 6px;
}

.bind-dialog__tag {
  max-width: 100%;
}

.bind-dialog__empty {
  color: #909399;
  font-size: 12px;
}
</style>
