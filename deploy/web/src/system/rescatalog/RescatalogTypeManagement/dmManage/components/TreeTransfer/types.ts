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
    /** 从 Excel 导入的字段：标记为 true，且 metadata_id 可能以 'excel_new_' 开头表示是新建字段 */
    fromExcel?:boolean;
    /** Excel 推断的字段类型（VARCHAR / NUMBER / DATE / TIMESTAMP ...） */
    excelDataType?:string;
    /** Excel 推断的字段长度 */
    excelDataLength?:number;
}
