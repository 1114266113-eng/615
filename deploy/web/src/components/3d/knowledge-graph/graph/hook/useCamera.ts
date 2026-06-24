/*
 * 相机控制
 */

import type { NodeItem } from '../types';
import useGraph from './useGraph'
import { ref } from 'vue'
const isCameraOrbiting = ref(false)
const timer = ref(null);

const camera = ref(null);

const getCamera = () => {
  if(!camera.value) {
    camera.value = useGraph().getGraph().camera();
  }
  return camera.value
}
const toggleCameraOrbit = (timeout) => {
  
  if (!useGraph().getGraph()) return;

  if (isCameraOrbiting.value) {
    stopCameraOrbit();
    isCameraOrbiting.value = false;
  } else {
    cameraAutoOrbit(timeout);
    isCameraOrbiting.value = true;
  }
}; 


const getIsCameraOrbiting = () => {
  return isCameraOrbiting.value
}

const cameraAutoOrbit = (timeout) => {
  let angle = 0;
  if (timer.value) {
    clearInterval(timer.value);
  }
  const camera = getCamera();
  const distance = camera.position.distanceTo({ x: 0, y: 0, z: 0 });
  timer.value = setInterval(() => {
    useGraph().getGraph().cameraPosition({
      x: distance * Math.sin(angle),
      z: distance * Math.cos(angle),
      y: camera.position.y, // 保持y轴位置不变，只做水平旋转
    });
    angle += Math.PI / 300;
  }, 10);
  // 3秒后自动停止
  if (timeout!==null) {
    setTimeout(() => {
      useCamera().stopCameraOrbit();
    }, timeout);
  }
};

const stopCameraOrbit = () => {
  if (timer.value) {
    clearInterval(timer.value);
    timer.value = null;
  }
};

// 聚焦节点
const focusNode = (node: NodeItem, duration: number = 1000) => {
  if (!useGraph().getGraph()) return;

  const distance = 40;
  const distRatio =
    1 + distance / Math.hypot(node.x || 0, node.y || 0, node.z || 0);
  const newPos =
    node.x || node.y || node.z
      ? {
          x: (node.x || 0) * distRatio,
          y: (node.y || 0) * distRatio,
          z: (node.z || 0) * distRatio,
        }
      : { x: 0, y: 0, z: distance }; // special case if node is in (0,0,0)

  // 设置lookAt为节点位置
  const lookAtPos = {
    x: node.x || 0,
    y: node.y || 0,
    z: node.z || 0,
  };

  useGraph().getGraph().cameraPosition(
    newPos, // new position
    lookAtPos, // lookAt ({ x, y, z })
    duration, // ms transition duration
  );
};

// 强制定位节点
const forceNode = (node: NodeItem, duration: number = 1000) => {
  if (!useGraph().getGraph()) return;
  useCamera().stopCameraOrbit();
  const distance = 40;
  const distRatio =
    1 + distance / Math.hypot(node.x || 0, node.y || 0, node.z || 0);
  const newPos =
    node.x || node.y || node.z
      ? {
          x: (node.x || 0) * distRatio,
          y: (node.y || 0) * distRatio,
          z: (node.z || 0) * distRatio,
        }
      : { x: 0, y: 0, z: distance }; // special case if node is in (0,0,0)
  useGraph().getGraph().cameraPosition(
    newPos, // new position
    null, // lookAt ({ x, y, z })
    duration, // ms transition duration
  );
};

const useCamera = () => {
  return {
    focusNode,
    forceNode,
    toggleCameraOrbit,
    stopCameraOrbit,
    cameraAutoOrbit,
    getIsCameraOrbiting,
    getCamera
  }
}

export default useCamera