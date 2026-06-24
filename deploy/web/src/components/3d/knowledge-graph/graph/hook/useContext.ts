import { ref } from "vue";
import type { NodeItem } from "../types";

const contextMenuVisible = ref(false);
const contextMenuNode = ref<NodeItem | null>(null);
const closeContextMenu = () => {
    contextMenuVisible.value = false;
    contextMenuNode.value = null;
};

const handleContextMenuSelection = (action: string) => {
    if (!contextMenuNode.value) return;

    switch (action) {
        case "focus":
            // focusOnNode(contextMenuNode.value);
            break;
        case "select":
            // selectNode(contextMenuNode.value);
            break;
        case "hide":
            // if (contextMenuNode.value) {
            //     const hideId = contextMenuNode.value[props.nodeKey];
            //     allNodes.value = allNodes.value.filter(
            //         (n) => n[props.nodeKey] !== hideId,
            //     );
            //     allLinks.value = allLinks.value.filter(
            //         (l) => l.source !== hideId && l.target !== hideId,
            //     );
            //     if (useGraph().getGraph()) {
            //         useGraph().getGraph().graphData({
            //             nodes: allNodes.value,
            //             links: allLinks.value,
            //         });
            //         useGraph().getGraph().refresh();
            //     }
            // }
            break;
        case "delete":
            // handleDeleteNode(contextMenuNode.value);
            break;
    }

    closeContextMenu();
};
const useContext = () => {
    return {
        contextMenuVisible,
        contextMenuNode,
        closeContextMenu,
        handleContextMenuSelection
    }
}


export default useContext
