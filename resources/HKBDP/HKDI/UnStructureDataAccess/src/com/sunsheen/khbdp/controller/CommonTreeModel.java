package com.sunsheen.khbdp.controller;

import java.io.Serializable;
import java.util.List;

public class CommonTreeModel implements Serializable {
	  private static final long serialVersionUID = 8558391178040552576L;

	    private String id;
	    private String text;
	    private String cls;
	    private Data data;
	    private List<CommonTreeModel> children;
	    private boolean checkbox;
	    private boolean checked;
	    private boolean expanded;
	    private boolean leaf;
	    private String iconCls;
	    private int sequence;
	    private int grade;
	    private String belongto;
	    private String memo;

	    public CommonTreeModel(String id, String text, String memo,int sequence,int grade,String belongto) {
	        super();
	        this.id = id;
	        this.text = text;
	        this.data = new Data(sequence,grade,belongto,memo,id,text,"");
	        this.checkbox = false;
	        this.checked = false;
	        this.expanded = false;
	        this.leaf = true;
	        this.iconCls = "";
	    }

	    public String getId() {
	        return id;
	    }

	    public void setId(String id) {
	        this.id = id;
	    }

	    public String getText() {
	        return text;
	    }

	    public void setText(String text) {
	        this.text = text;
	    }

	    public String getCls() {
	        return cls;
	    }

	    public void setCls(String cls) {
	        this.cls = cls;
	    }

	    public Data getData() {
	        return data;
	    }

	    public void setData(Data data) {
	        this.data = data;
	    }

	    public List<CommonTreeModel> getChildren() {
	        return children;
	    }

	    public void setChildren(List<CommonTreeModel> children) {
	        this.children = children;
	    }

	    public boolean isCheckbox() {
	        return checkbox;
	    }

	    public void setCheckbox(boolean checkbox) {
	        this.checkbox = checkbox;
	    }

	    public boolean isChecked() {
	        return checked;
	    }

	    public void setChecked(boolean checked) {
	        this.checked = checked;
	    }

	    public boolean isExpanded() {
	        return expanded;
	    }

	    public void setExpanded(boolean expanded) {
	        this.expanded = expanded;
	    }

	    public boolean isLeaf() {
	        return leaf;
	    }

	    public void setLeaf(boolean leaf) {
	        this.leaf = leaf;
	    }

	    public String getIconCls() {
	        return iconCls;
	    }

	    public void setIconCls(String iconCls) {
	        this.iconCls = iconCls;
	    }

	    @Override
	    public String toString() {
	        return "{id=" + id + ", text=" + text + ", cls=" + cls
	                + ", data=" + data + ", chilren=" + children + ", checkbox="
	                + checkbox + ", checked=" + checked + ", expanded="
	                + expanded + ", leaf=" + leaf + ", iconCls=" + iconCls
	                + "}";
	    }

	     static class Data implements Serializable {
	        private static final long serialVersionUID = 5945366340623038335L;

	        private int sequence;
	        private int grade;
	        private String belongto;
	        private String memo;
	        private String id;
	        private String text;
	        private String iconcls;

	         public Data(int sequence, int grade, String belongto, String memo, String id, String text, String iconcls) {
	             this.sequence = sequence;
	             this.grade = grade;
	             this.belongto = belongto;
	             this.memo = memo;
	             this.id = id;
	             this.text = text;
	             this.iconcls = iconcls;
	         }

	         public int getSequence() {
	            return sequence;
	        }

	        public void setSequence(int sequence) {
	            this.sequence = sequence;
	        }

	        public int getGrade() {
	            return grade;
	        }

	        public void setGrade(int grade) {
	            this.grade = grade;
	        }

	        public String getBelongto() {
	            return belongto;
	        }

	        public void setBelongto(String belongto) {
	            this.belongto = belongto;
	        }

	        public String getMemo() {
	            return memo;
	        }

	        public void setMemo(String memo) {
	            this.memo = memo;
	        }

	        public String getId() {
	            return id;
	        }

	        public void setId(String id) {
	            this.id = id;
	        }

	        public String getText() {
	            return text;
	        }

	        public void setText(String text) {
	            this.text = text;
	        }

	        public String getIconcls() {
	            return iconcls;
	        }

	        public void setIconcls(String iconcls) {
	            this.iconcls = iconcls;
	        }

	        @Override
	        public String toString() {
	            return "{sequence=" + sequence + ", grade=" + grade + ", belongto="
	                    + belongto + ", memo=" + memo + ", id=" + id + ", text="
	                    + text + ", iconcls=" + iconcls + "}";
	        }
	    }

}