export interface TransferItem{

}

export interface TreeNode{
    id:string;
    text:string;
    children?:TreeNode[];
    disabled?:boolean;
}

export interface MateData{
    metadata_code:string;
    metadata_id:string
    metadata_name:string;
    data_type:string;
}