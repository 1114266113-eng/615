<script lang="ts" setup>
import { ref, reactive, onMounted } from 'vue'
// import * as oper from '@/api/database' // 假设的后端 API

// 数据模型 —— 符合 2.1 表单组件使用规范
interface DbConnection {
    id: string
    dbName: string
    dbType: string // 'mysql' | 'postgresql' | 'oracle'
    host: string
    port: number
    status: number // 0: 禁用 1: 启用
    createTime: string
}

// 列表数据源
const listData = ref<DbConnection[]>([])
// 搜索条件
const searchForm = reactive({
    keyword: '',
    dbType: ''
})
// 分页参数
const pagination = reactive({
    page: 1,
    pageSize: 10,
    total: 0
})
// 对话框控制
const dialogVisible = ref(false)
const dialogTitle = ref('')
const isEdit = ref(false)
const editId = ref('')

// 表单数据 —— 遵循 2.4 表单校验规范
const formData = reactive({
    dbName: '',
    dbType: 'mysql',
    host: '',
    port: 3306,
    dbNameDetail: '',
    username: '',
    password: ''
})

// 表单校验规则 —— 遵循 2.4.3 校验规则配置规范
const formRules = {
    dbName: [
        { required: true, message: '请输入连接名称', trigger: 'blur' },
        { min: 2, max: 50, message: '长度在 2 到 50 个字符', trigger: 'blur' }
    ],
    dbType: [
        { required: true, message: '请选择数据库类型', trigger: 'change' }
    ],
    host: [
        { required: true, message: '请输入主机地址', trigger: 'blur' }
    ],
    port: [
        { required: true, message: '请输入端口号', trigger: 'blur' },
        { pattern: /^\d{1,5}$/, message: '端口号必须为数字格式', trigger: 'blur' }
    ],
    username: [
        { required: true, message: '请输入用户名', trigger: 'blur' }
    ],
    password: [
        { required: true, message: '请输入密码', trigger: 'blur' }
    ]
}

// 查询列表 —— 模拟数据
const queryList = () => {
    // const res = await oper.getList({ keyword: searchForm.keyword, dbType: searchForm.dbType, page: pagination.page, pageSize: pagination.pageSize })
    // listData.value = res.records
    // pagination.total = res.total

    // 示例占位数据
    listData.value = [
        { id: '1', dbName: '生产库', dbType: 'mysql', host: '192.168.1.100', port: 3306, status: 1, createTime: '2024-01-01 12:00:00' },
        { id: '2', dbName: '测试库', dbType: 'postgresql', host: '192.168.1.200', port: 5432, status: 0, createTime: '2024-02-15 15:30:00' }
    ]
    pagination.total = 2
}

// 新增弹窗
const handleAdd = () => {
    isEdit.value = false
    dialogTitle.value = '新增数据库连接'
    Object.assign(formData, { dbName: '', dbType: 'mysql', host: '', port: 3306, dbNameDetail: '', username: '', password: '' })
    dialogVisible.value = true
}

// 编辑弹窗
const handleEdit = (row: DbConnection) => {
    isEdit.value = true
    editId.value = row.id
    dialogTitle.value = '编辑数据库连接'
    Object.assign(formData, {
        dbName: row.dbName,
        dbType: row.dbType,
        host: row.host,
        port: row.port,
        username: '',
        password: ''
    })
    dialogVisible.value = true
}

// 保存表单
const handleSave = async () => {
    // 此处应有表单校验通过后的 API 调用
    // if (isEdit.value) {
    //     await oper.update(editId.value, formData)
    // } else {
    //     await oper.add(formData)
    // }
    // dialogVisible.value = false
    // queryList()
    console.log('保存表单:', formData)
    dialogVisible.value = false
}

// 删除操作
const handleDelete = (row: DbConnection) => {
    // await oper.remove(row.id)
    // queryList()
    console.log('删除:', row.id)
}

// 启用/禁用 状态切换 —— 遵循 2.6 确认对话框规范
const handleStatusChange = (row: DbConnection) => {
    const newStatus = row.status === 1 ? 0 : 1
    // await oper.updateStatus(row.id, newStatus)
    // row.status = newStatus
    console.log('变更状态:', row.id, newStatus)
}

// 测试连接
const handleTestConn = async (row: DbConnection) => {
    // const result = await oper.testConnection(row.id)
    // ss:message(result ? '连接成功' : '连接失败')
    console.log('测试连接:', row.id)
}

// 分页变更
const handlePageChange = (page: number, pageSize: number) => {
    pagination.page = page
    pagination.pageSize = pageSize
    queryList()
}


onMounted(() => {
    queryList()
})
</script>

<template>
    <!-- 页面根容器：ss:HViewPort —— 遵循 1.1 组件前缀规范 -->
    <ss:HViewPort>
        <!-- 操作栏 —— 遵循 3.2 布局规范 -->
        <ss:ViewportTitle title="数据库连接管理">
            <template #toolbar>
                <ss:Button
                    class="btn btn-primary"
                    icon="plus"
                    @click="handleAdd"
                >
                    新增连接
                </ss:Button>
            </template>
        </ss:ViewportTitle>

        <!-- 搜索区域 —— 遵循 2.1.3 搜索表单规范 -->
        <ss:Card class="no-border-m" title="搜索条件">
            <ss:Row :gutter="16" flex="true">
                <ss:Col :span="8">
                    <ss:FormItem label="名称/地址">
                        <ss:Input
                            v-model="searchForm.keyword"
                            placeholder="请输入搜索关键词"
                            clearable
                        />
                    </ss:FormItem>
                </ss:Col>
                <ss:Col :span="6">
                    <ss:FormItem label="数据库类型">
                        <ss:Select
                            v-model="searchForm.dbType"
                            placeholder="请选择"
                            clearable
                        >
                            <ss:Option value="mysql" label="MySQL" />
                            <ss:Option value="postgresql" label="PostgreSQL" />
                            <ss:Option value="oracle" label="Oracle" />
                        </ss:Select>
                    </ss:FormItem>
                </ss:Col>
                <ss:Col :span="4">
                    <ss:Button class="btn btn-primary" @click="queryList">
                        查询
                    </ss:Button>
                    <ss:Button class="btn btn-default" @click="searchForm.keyword = ''; searchForm.dbType = ''; queryList()">
                        重置
                    </ss:Button>
                </ss:Col>
            </ss:Row>
        </ss:Card>

        <!-- 数据列表 —— 遵循 4.1 ss:ListView 组件规范 -->
        <ss:ListView
            :dataSource="listData"
            :pagination="pagination"
            :pageChange="handlePageChange"
            rowKey="id"
        >
            <ss:ListViewColumn
                label="连接名称"
                prop="dbName"
                width="160"
            />
            <ss:ListViewColumn
                label="数据库类型"
                prop="dbType"
                width="120"
            >
                <template #default="{ row }">
                    <ss:Tag v-if="row.dbType === 'mysql'" color="blue">MySQL</ss:Tag>
                    <ss:Tag v-else-if="row.dbType === 'postgresql'" color="green">PostgreSQL</ss:Tag>
                    <ss:Tag v-else color="orange">Oracle</ss:Tag>
                </template>
            </ss:ListViewColumn>
            <ss:ListViewColumn
                label="主机地址"
                prop="host"
                width="160"
            />
            <ss:ListViewColumn
                label="端口"
                prop="port"
                width="80"
            />
            <ss:ListViewColumn
                label="创建时间"
                prop="createTime"
                width="180"
            />
            <ss:ListViewColumn
                label="状态"
                width="100"
            >
                <template #default="{ row }">
                    <ss:Switch
                        :model-value="row.status === 1"
                        active-text="启用"
                        inactive-text="禁用"
                        @change="handleStatusChange(row)"
                    />
                </template>
            </ss:ListViewColumn>
            <ss:ListViewColumn
                label="操作"
                width="280"
                fixed="right"
            >
                <template #default="{ row }">
                    <ss:Button class="btn btn-link" @click="handleEdit(row)">
                        编辑
                    </ss:Button>
                    <ss:Button class="btn btn-link" @click="handleTestConn(row)">
                        测试连接
                    </ss:Button>
                    <ss:PopConfirm
                        title="确认删除"
                        content="确定删除该数据库连接吗？此操作不可恢复。"
                        @confirm="handleDelete(row)"
                    >
                        <ss:Button class="btn btn-link btn-link-danger">
                            删除
                        </ss:Button>
                    </ss:PopConfirm>
                </template>
            </ss:ListViewColumn>
        </ss:ListView>

        <!-- 新增/编辑 表单对话框 —— 遵循 2.2 ss:FormDialog 组件规范 -->
        <ss:FormDialog
            v-model:visible="dialogVisible"
            :title="dialogTitle"
            :rules="formRules"
            :model="formData"
            width="600px"
            @ok="handleSave"
        >
            <ss:FormItem label="连接名称" prop="dbName">
                <ss:Input v-model="formData.dbName" placeholder="请输入连接名称（如：生产库）" />
            </ss:FormItem>
            <ss:FormItem label="数据库类型" prop="dbType">
                <ss:Select v-model="formData.dbType" placeholder="请选择数据库类型">
                    <ss:Option value="mysql" label="MySQL" />
                    <ss:Option value="postgresql" label="PostgreSQL" />
                    <ss:Option value="oracle" label="Oracle" />
                </ss:Select>
            </ss:FormItem>
            <ss:FormItem label="主机地址" prop="host">
                <ss:Input v-model="formData.host" placeholder="请输入主机地址" />
            </ss:FormItem>
            <ss:Row :gutter="16">
                <ss:Col :span="12">
                    <ss:FormItem label="端口" prop="port">
                        <ss:Input v-model="formData.port" placeholder="请输入端口号" />
                    </ss:FormItem>
                </ss:Col>
                <ss:Col :span="12">
                    <ss:FormItem label="数据库名称">
                        <ss:Input v-model="formData.dbNameDetail" placeholder="数据库实例名" />
                    </ss:FormItem>
                </ss:Col>
            </ss:Row>
            <ss:Row :gutter="16">
                <ss:Col :span="12">
                    <ss:FormItem label="用户名" prop="username">
                        <ss:Input v-model="formData.username" placeholder="请输入用户名" />
                    </ss:FormItem>
                </ss:Col>
                <ss:Col :span="12">
                    <ss:FormItem label="密码" prop="password">
                        <ss:Input
                            v-model="formData.password"
                            type="password"
                            placeholder="请输入密码"
                            show-password
                        />
                    </ss:FormItem>
                </ss:Col>
            </ss:Row>
        </ss:FormDialog>
    </ss:HViewPort>
</template>