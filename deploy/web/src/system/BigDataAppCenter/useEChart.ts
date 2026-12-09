import { onBeforeUnmount, onMounted, watch, type Ref } from 'vue'
import * as echarts from 'echarts'

/**
 * 轻量 ECharts 封装：init + ResizeObserver 自适应 + 响应式 option 重绘。
 * @param chartRef 顶层 ref（必须在模板中以 ref="xxxRef" 绑定，不能用带点的静态字符串）
 * @param optionRef option 对象或返回 option 的函数
 */
export function useEChart(
  chartRef: Ref<HTMLElement | undefined>,
  optionRef: Ref<echarts.EChartsOption | (() => echarts.EChartsOption)>
) {
  let chart: echarts.ECharts | null = null
  let ro: ResizeObserver | null = null

  const resolve = () =>
    typeof optionRef.value === 'function'
      ? (optionRef.value as () => echarts.EChartsOption)()
      : optionRef.value

  const render = () => {
    if (!chart) return
    chart.setOption(resolve(), true)
    chart.resize()
  }

  onMounted(() => {
    if (!chartRef.value) return
    chart = echarts.init(chartRef.value)
    render()
    ro = new ResizeObserver(() => chart?.resize())
    ro.observe(chartRef.value)
  })

  onBeforeUnmount(() => {
    ro?.disconnect()
    ro = null
    chart?.dispose()
    chart = null
  })

  watch(optionRef, render, { deep: true })

  return { render, getInstance: () => chart }
}
