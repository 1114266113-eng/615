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
    metadata_id:string;
    metadata_name:string;
    data_type:string;
    /** 从 Excel 导入的字段：标记为 true，metadata_id 以 'excel_new_' 开头表示新建 */
    fromExcel?:boolean;
    /** Excel 推断的字段类型（覆盖原 data_type） */
    excelDataType?:string;
    /** Excel 推断的字段长度 */
    excelDataLength?:number;
}
