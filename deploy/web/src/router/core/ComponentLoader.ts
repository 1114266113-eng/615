/**
 * 组件加载器
 *
 * 负责动态加载 Vue 组件
 *
 * @module router/core/ComponentLoader
 * @author Art Design Pro Team
 */

import { h } from 'vue'

export class ComponentLoader {
  private modules: Record<string, () => Promise<any>>
  /** 缺失的组件路径集合（用于菜单置灰显示） */
  private missingComponents: Set<string> = new Set()

  constructor() {
    // 动态导入 views 目录下所有 .vue 组件
    this.modules = import.meta.glob(['../../views/**/*.vue', '../../system/**/*.vue'])
    let keys = Object.keys(this.modules)
    localStorage.setItem('components', JSON.stringify(keys))
  }

  /**
   * 加载组件
   */
  load(componentPath: string): () => Promise<any> {
    if (!componentPath) {
      return this.createEmptyComponent()
    }

    // 构建可能的路径
    const fullPath = `../../views${componentPath}.vue`
    const fullPathWithIndex = `../../views${componentPath}/index.vue`

    const systemFullPath = `../../system${componentPath}.vue`
    const systemFullPathWithIndex = `../../system${componentPath}/index.vue`

    // 先尝试直接路径，再尝试添加/index的路径
    const module = this.modules[fullPath] || this.modules[fullPathWithIndex]|| this.modules[systemFullPath] || this.modules[systemFullPathWithIndex]
    if (!module) {
      // 记录缺失的组件，用于菜单置灰显示
      this.missingComponents.add(componentPath)
      console.error(
        `[ComponentLoader] 未找到组件: ${componentPath}，尝试过的路径: ${fullPath} 和 ${fullPathWithIndex}`
      )
      return this.createErrorComponent(componentPath)
    }

    return module
  }

  /**
   * 判断组件是否缺失
   * 缺失的组件对应菜单项将在菜单中置灰显示
   */
  isComponentMissing(componentPath: string): boolean {
    return this.missingComponents.has(componentPath)
  }

  /**
   * 加载布局组件
   */
  loadLayout(): () => Promise<any> {
    return () => import('@/views/index/index.vue')
  }

  /**
   * 加载 iframe 组件
   */
  loadIframe(): () => Promise<any> {
    return () => import('@/views/outside/Iframe.vue')
  }

  /**
   * 创建空组件
   */
  private createEmptyComponent(): () => Promise<any> {
    return () =>
      Promise.resolve({
        render() {
          return h('div', {})
        }
      })
  }

  /**
   * 创建错误提示组件
   */
  private createErrorComponent(componentPath: string): () => Promise<any> {
    return () =>
      Promise.resolve({
        render() {
          return h('div', { class: 'route-error', style: 'color: var(--el-text-color-primary);' }, `组件未找到: ${componentPath}`)
        }
      })
  }
}
