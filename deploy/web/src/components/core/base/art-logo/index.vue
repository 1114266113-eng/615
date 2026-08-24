<!-- 系统logo -->
<template>
  <div class="flex-cc">
    <img :style="logoStyle" src="@imgs/common/logo.svg" alt="logo" class="w-full h-full" v-if="!isDark" />
    <img :style="logoStyle" src="@imgs/common/logo_dark.svg" alt="logo" class="w-full h-full" v-else />
  </div>
</template>

<script setup lang="ts">
  import { useSettingStore } from '@/store/modules/setting'
  defineOptions({ name: 'ArtLogo' })

  interface Props {
    /** logo 大小 */
    size?: number | string
  }

  const props = withDefaults(defineProps<Props>(), {
    size: 36
  })

  const settingStore = useSettingStore()

  const logoStyle = computed(() => ({ width: `${props.size}px` }))
  const isDark = computed(() => settingStore.isDark)
</script>
