import { ref } from 'vue'
import type { ForceGraph3DInstance } from '3d-force-graph'
import type { NodeItem } from '../types'
import ForceGraph3D from '3d-force-graph'

const graphRef =ref<ForceGraph3DInstance | null>(null);

const getGraph = () => {
  return graphRef.value
}

const setGraph = (gh: any) =>{
  graphRef.value = gh
}

const useGraph = () => {
  return {
    getGraph,
    setGraph
  }
}


export default useGraph


