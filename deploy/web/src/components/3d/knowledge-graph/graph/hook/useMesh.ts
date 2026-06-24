import { ref } from 'vue'

const mesh = ref(null);
const setMesh = (newMesh) => {
  mesh.value = newMesh;
}
const getMesh = () => {
  return mesh.value
}
