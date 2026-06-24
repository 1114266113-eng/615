<template>
  <div class="screenshot-tool">
    <el-dropdown trigger="click">
      <div class="toolbar-icon">
        <el-icon><Camera /></el-icon>
      </div>
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item command="screenshot" @click="takeScreenshot">
            截图
          </el-dropdown-item>
          <el-dropdown-item command="record" @click="startRecording">
            {{ isRecording ? '停止录像' : '开始录像' }}
          </el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>
  </div>
</template>

<script setup lang="ts">
import { ref, toRaw } from 'vue';
import { ElMessage } from 'element-plus';
import { Camera } from '@element-plus/icons-vue';

const isRecording = ref(false);
let mediaRecorder: MediaRecorder | null = null;
let recordedChunks: Blob[] = [];
const props = defineProps({
  graph: {
    type: Object,
    default: () => ({})
  },
  composer:{
    type: Object,
    default: () => ({})
  }
});
// 截图功能
const takeScreenshot = async () => {
  try {
    // 获取3D画布元素
    const graphElement = document.getElementById('3d-graph');
    if (!graphElement) {
      ElMessage.error('找不到3D画布元素');
      return;
    }

    // 使用html2canvas库进行截图
    const html2canvas = (await import('html2canvas')).default;
    // const canvas = await html2canvas(graphElement, {
    //   scale: 2, // 提高截图质量
    //   useCORS: true, // 允许跨域图片
    //   logging: false
    // });

    // 转换为图片并下载
    const link = document.createElement('a');
    link.download = `screenshot-${Date.now()}.png`;
    const scene = props.graph.scene();
    const camera = props.graph.camera();
    const renderer = props.graph.renderer();
    // renderer.render(scene, camera);
    // console.log(props.composer)
    const composer = toRaw(props.composer)
    composer.render()
    link.href = renderer.domElement.toDataURL("image/jpeg");
    link.click();

    ElMessage.success('截图成功');
  } catch (error) {
    console.error('截图失败:', error);
    ElMessage.error('截图失败，请重试');
  }
};

// 开始录像
const startRecording = async () => {
  if (isRecording.value) {
    // 停止录像
    if (mediaRecorder) {
      mediaRecorder.stop();
      isRecording.value = false;
    }
  } else {
    // 开始录像
    try {
      const stream = await navigator.mediaDevices.getDisplayMedia({
        video: {
          cursor: 'always'
        },
        audio: false
      });

      mediaRecorder = new MediaRecorder(stream);
      recordedChunks = [];

      mediaRecorder.ondataavailable = (event) => {
        if (event.data.size > 0) {
          recordedChunks.push(event.data);
        }
      };

      mediaRecorder.onstop = () => {
        const blob = new Blob(recordedChunks, { type: 'video/webm' });
        const url = URL.createObjectURL(blob);
        
        const link = document.createElement('a');
        link.download = `recording-${Date.now()}.webm`;
        link.href = url;
        link.click();

        // 释放资源
        URL.revokeObjectURL(url);
        stream.getTracks().forEach(track => track.stop());
        ElMessage.success('录像已保存');
      };

      mediaRecorder.start();
      isRecording.value = true;
      ElMessage.info('开始录像');
    } catch (error) {
      console.error('录像失败:', error);
      ElMessage.error('录像失败，请重试');
    }
  }
};
</script>

<style scoped>
.screenshot-tool {
  display: inline-block;
}

.toolbar-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  cursor: pointer;
  transition: all 0.3s ease;
}

.toolbar-icon:hover {
  background-color: rgba(0, 0, 0, 0.05);
}
</style>