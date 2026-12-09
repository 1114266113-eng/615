export interface DialogOption {
  label: string
  value: any
}

export interface DialogField {
  prop: string
  label: string
  type?:
    | 'input'
    | 'textarea'
    | 'number'
    | 'select'
    | 'switch'
    | 'date'
    | 'datetime'
    | 'time-range'
    | 'checkbox-group'
    | 'radio-group'
    | 'upload'
    | 'static'
  placeholder?: string
  options?: DialogOption[]
  span?: number
  required?: boolean
  disabled?: boolean
  min?: number
  max?: number
  step?: number
  rows?: number
  accept?: string
  unit?: string
  tip?: string
  default?: any
}

export interface DialogSection {
  title: string
  fields: DialogField[]
}
