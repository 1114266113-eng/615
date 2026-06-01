import {defineModel} from 'vue'

const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});

const handleClose = () => {
  visible.value = false;
};
export { visible, handleClose };
