export interface SearchFormType {
    [key:string]:any
}

export interface FormItemData {
    type:"text"|"number" |'date',
    prop:string;
    label:string;
}

export interface ColumnItem{
    prop:string;
    label:string;
}