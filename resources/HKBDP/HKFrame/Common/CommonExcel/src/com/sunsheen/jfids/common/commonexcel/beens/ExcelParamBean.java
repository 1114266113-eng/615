package com.sunsheen.jfids.common.commonexcel.beens;

public class ExcelParamBean {
	private String paramName;
	private int row ;
	private int rowNum;
	private int cell;
	private int cellNum;
	private String style;
	
	public ExcelParamBean(){
	}
	
	public ExcelParamBean(String paramName,int row,int rowNum,int cell,int cellNum,String style){
		this.paramName = paramName;
		this.row = row;
		this.rowNum = rowNum;
		this.cell = cell;
		this.cellNum = cellNum;
		this.style = style;
	}
	
	public String getParamName() {
		return paramName;
	}
	public void setParamName(String paramName) {
		this.paramName = paramName;
	}
	public int getRow() {
		return row;
	}
	public void setRow(int row) {
		this.row = row;
	}
	public int getRowNum() {
		return rowNum;
	}
	public void setRowNum(int rowNum) {
		this.rowNum = rowNum;
	}
	public int getCell() {
		return cell;
	}
	public void setCell(int cell) {
		this.cell = cell;
	}
	public int getCellNum() {
		return cellNum;
	}
	public void setCellNum(int cellNum) {
		this.cellNum = cellNum;
	}
	public String getStyle() {
		return style;
	}
	public void setStyle(String style) {
		this.style = style;
	}
}
