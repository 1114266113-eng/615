<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { Aim, CircleCheck, DataLine, Refresh, SetUp } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { COORD_CALIBRATION_DIALOG, COORD_CONVERT_DIALOG } from '../components/schemas'

  interface CoordRow {
    name: string
    usage: string
    base: string
    status: string
  }

  const coords = ref<CoordRow[]>([
    { name: 'WGS-84 经纬高', usage: '全局位置基准', base: 'WGS-84 椭球', status: '启用' },
    { name: 'ECEF 地心地固', usage: '位置换算中间量', base: 'WGS-84 椭球', status: '启用' },
    { name: 'ENU / NED 东北天', usage: '局部航迹与空域', base: '场地原点', status: '启用' },
    { name: '机体坐标系', usage: '姿态量与操纵响应', base: '机体轴', status: '启用' },
    { name: '气流坐标系', usage: '迎角 / 侧滑 / 气动参数', base: '速度矢量', status: '启用' },
    { name: '航迹坐标系', usage: '航迹角与航迹分析', base: '速度矢量', status: '启用' }
  ])

  const calibration = {
    site: '某试飞基地 2 号场',
    longitude: '116.4123° E',
    latitude: '39.8123° N',
    height: '45 m',
    rotation: '0°'
  }

  const verifyRows = [
    { state: '平飞', theory: '0.00°', actual: '0.00°', error: '0.00°' },
    { state: '爬升', theory: '15.00°', actual: '14.98°', error: '0.02°' },
    { state: '盘旋', theory: '45.00°', actual: '45.01°', error: '0.01°' },
    { state: '筋斗', theory: '180.00°', actual: '179.97°', error: '0.03°' },
    { state: '大迎角', theory: '24.00°', actual: '24.02°', error: '0.02°' }
  ]

  const calibrateVisible = ref(false)
  const convertVisible = ref(false)
  const convertInitial = ref<Record<string, any>>({})

  const onCalibrateSubmit = () => {
    calibrateVisible.value = false
    ElMessage.success('原点标定已保存（演示数据，未接后端）')
  }

  const openConvert = () => {
    convertInitial.value = {
      source: 'WGS-84',
      target: '机体',
      attitude: '欧拉角',
      input: '经度 116.4123，纬度 39.8123，高程 8120',
      result: 'X=8120.0 m, Y=12.4 m, Z=-3.2 m',
      verify: true
    }
    convertVisible.value = true
  }

  const onConvertSubmit = () => {
    convertVisible.value = false
    ElMessage.success('坐标转换完成（演示数据，未接后端）')
  }
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>空间坐标系治理</h3>
        <p>
          以 WGS-84 椭球为基准，统一 WGS-84、ECEF、ENU/NED、机体、气流、航迹五套坐标系的换算口径；
          地面直角坐标系按试验场地标定原点与旋转角，标定记录留档。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Aim" @click="calibrateVisible = true">
          原点标定
        </ss:HButton>
        <ss:HButton size="small" :icon="SetUp" @click="openConvert">坐标转换</ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="openConvert">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue"><ss:HIcon><Aim /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">5</div>
          <div class="cc-stat-label">统一坐标系</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green"><ss:HIcon><CircleCheck /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">3</div>
          <div class="cc-stat-label">场地标定记录</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange"><ss:HIcon><Refresh /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">1,240</div>
          <div class="cc-stat-label">今日转换次数</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple"><ss:HIcon><DataLine /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">0.03°</div>
          <div class="cc-stat-label">最大姿态误差</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>坐标系与基准</h4>
          <span class="cc-card-sub">全链路统一口径</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="coords" border height="100%">
            <ss:HGridColumn prop="name" label="坐标系" min-width="150" show-overflow-tooltip />
            <ss:HGridColumn prop="usage" label="用途" min-width="160" show-overflow-tooltip />
            <ss:HGridColumn prop="base" label="基准 / 参数" width="130" />
            <ss:HGridColumn prop="status" label="状态" width="80" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" type="success">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>场地原点标定</h4>
          <ss:HButton size="small" type="primary" @click="calibrateVisible = true">修改</ss:HButton>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">试验场地</span>
          <span class="cc-kv-value">{{ calibration.site }}</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">经度 / 纬度</span>
          <span class="cc-kv-value">{{ calibration.longitude }} / {{ calibration.latitude }}</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">高程 / 旋转角</span>
          <span class="cc-kv-value">{{ calibration.height }} / {{ calibration.rotation }}</span>
        </div>

        <div class="cc-card-head" style="margin-top: 14px">
          <h4>典型状态换算验证</h4>
          <span class="cc-card-sub">样例集作为验收用例</span>
        </div>
        <div style="height: 220px">
          <ss:HGridPanel :data="verifyRows" border height="100%">
            <ss:HGridColumn prop="state" label="飞行状态" width="100" />
            <ss:HGridColumn prop="theory" label="理论值" width="100" align="right" />
            <ss:HGridColumn prop="actual" label="计算值" width="100" align="right" />
            <ss:HGridColumn prop="error" label="误差" width="90" align="right" />
          </ss:HGridPanel>
        </div>
        <div class="cc-tip" style="margin-top: 10px">
          大角度机动采用四元数表示，避免万向锁；位置与姿态转换误差均控制在允许范围内。
        </div>
      </div>
    </div>

    <FormDialog
      v-model="calibrateVisible"
      title="场地原点标定"
      :sections="COORD_CALIBRATION_DIALOG"
      submit-text="保存标定"
      @submit="onCalibrateSubmit"
    />
    <FormDialog
      v-model="convertVisible"
      title="坐标转换"
      :sections="COORD_CONVERT_DIALOG"
      :initial="convertInitial"
      submit-text="执行转换"
      @submit="onConvertSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
