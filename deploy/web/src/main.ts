import App from './App.vue'
import { createApp } from 'vue'
import { initStore } from './store'                 // Store
import { initRouter } from './router'               // Router
import language from './locales'                    // 国际化
import '@styles/core/tailwind.css'                  // tailwind
import '@styles/index.scss'                         // 样式
import '@utils/sys/console'                      // 控制台输出内容
import { setupGlobDirectives } from './directives'
import { setupErrorHandle } from './utils/sys/error-handle'
// @ts-ignore
import ClIconSelect from "cl-icon-select";
import ElementPlus from "element-plus";
import 'element-plus/dist/index.css'

import { ElLoading } from 'element-plus'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import JFUI, { getAxiosInstance } from 'hearken-web-jfui'
import 'hearken-web-jfui/dist/hearken-web-jfui.css'
import './style.css'
document.addEventListener(
  'touchstart',
  function () {},
  { passive: false }
)

const app = createApp(App)
initStore(app)
initRouter(app)
setupGlobDirectives(app)
setupErrorHandle(app)

for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.use(language)
app.use(ElementPlus);
app.use(ClIconSelect);
app.use(JFUI)
app.directive('loading', ElLoading.directive)

/**
 * 平台表格组件（HGridPaging）用自己的 axios 实例拉取 GridData 数据，
 * 达梦数据库返回的结果列名是大写（如 RESCATALOG_NAME），而页面列定义按小写字段取值，
 * 导致「有数据但单元格空白」。这里在该实例上统一把表格行字段名转小写后再交给组件渲染。
 */
getAxiosInstance().interceptors.response.use((response) => {
  if (String(response.config.url || '').includes('/data/GridData.json')) {
    const rows = response.data?.data?.data
    if (Array.isArray(rows)) {
      response.data.data.data = rows.map((row: Record<string, unknown>) => {
        const normalized: Record<string, unknown> = {}
        Object.keys(row).forEach((key) => {
          normalized[key.toLowerCase()] = row[key]
        })
        return normalized
      })
    }
  }
  return response
})

app.mount('#app')