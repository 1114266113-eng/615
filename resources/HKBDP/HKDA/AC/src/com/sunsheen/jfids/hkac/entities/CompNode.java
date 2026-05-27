package com.sunsheen.jfids.hkac.entities;

import java.util.LinkedList;
import java.util.List;

import org.codehaus.jackson.JsonNode;
import org.codehaus.jackson.annotate.JsonProperty;
import org.codehaus.jackson.map.annotate.JsonSerialize;
import org.codehaus.jackson.map.annotate.JsonSerialize.Inclusion;

@JsonSerialize(include = Inclusion.NON_NULL)
public class CompNode {
	
	private boolean leaf = false;
	
	private String belongto;
	
	private String id;
	
	private String memo;
	
	@JsonProperty("text")
	private String name;
	
	@JsonProperty("data")
	private Payload payload;
	
	@JsonSerialize(include=Inclusion.NON_EMPTY)
	private List<CompNode> children;
	
	/**
	 * 获取指定子节点id的节点
	 * @param target
	 * @return
	 */
	public CompNode get(String target) {
		for (CompNode child : children) {
			if (child.getId().equals(target)) {
				return child;
			}
		}
		return null;
	}
	
	public CompNode() {}
	
	public CompNode(String name) {
		this.name = name;
		this.id = name;
		this.children = new LinkedList<>();
		this.payload = new Payload(this);
	}
	
	public CompNode(String name, JsonNode config) {
		this.name = name;
		this.id = name;
		this.children = new LinkedList<CompNode>();
		this.payload = new Payload(this, config);
	}
	
	public CompNode(String name, List<CompNode> children){
		this.name = name;
		this.id = name;
		this.children = children;
		this.payload = new Payload(this);
	}
	
	public void addChild(CompNode compNode) {
		this.children.add(compNode);
	}
	
	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
		if (this.payload != null){
			this.payload.id = id;
		}
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
		if (this.payload != null){
			this.payload.text = name;
		}
	}

	public List<CompNode> getChildren() {
		return children;
	}

	public void setChildren(List<CompNode> children) {
		this.children = children;
	}

	public boolean isLeaf() {
		return leaf;
	}
	

	public String getBelongto() {
		return belongto;
	}

	public void setBelongto(String belongto) {
		this.belongto = belongto;
		if (this.payload != null){
			payload.setBelongto(belongto);
		}
	}

	public void setLeaf(boolean leaf) {
		this.leaf = leaf;
		if (this.payload != null){
			payload.setLeaf(leaf);
		}
	}
	
	public Payload getPayload() {
		return payload;
	}

	public void setPayload(Payload payload) {
		this.payload = payload;
	}
	
	
	
	public String getMemo() {
		return memo;
	}

	public void setMemo(String memo) {
		this.memo = memo;
	}

	
	
	@Override
	public String toString() {
		return "CompNode [leaf=" + leaf + ", belongto=" + belongto + ", id="
				+ id + ", memo=" + memo + ", name=" + name + ", payload="
				+ payload + ", children=" + children + "]";
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result
				+ ((belongto == null) ? 0 : belongto.hashCode());
		result = prime * result + ((id == null) ? 0 : id.hashCode());
		return result;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		CompNode other = (CompNode) obj;
		if (belongto == null) {
			if (other.belongto != null)
				return false;
		} else if (!belongto.equals(other.belongto))
			return false;
		if (id == null) {
			if (other.id != null)
				return false;
		} else if (!id.equals(other.id))
			return false;
		return true;
	}

	@JsonSerialize(include = Inclusion.NON_NULL)
	public static class Payload {
		private String id;
		private String text;
		private String memo;
		private String belongto;
		private boolean leaf;
		private JsonNode config;
		private String type;
		@JsonProperty("class")
		private String implementClass;
		private String classfy;
		private String layer;
		
		public Payload(){}
		
		public Payload(CompNode node){
			this(node, null);
		}
		
		public Payload(CompNode node, JsonNode config) {
			this.id = node.id;
			this.text = node.name;
			this.leaf = node.leaf;
			this.belongto = node.belongto;
			this.memo = node.memo;
			this.config = config;
		}
		
		public Payload(CompNode node, JsonNode config, String type) {
			this(node,config);
			this.type = type;
		}
		public Payload(CompNode node, JsonNode config, String type, String implementClass) {
			this(node,config, type);
			this.implementClass = implementClass;
		}
		
		public String getLayer() {
			return layer;
		}

		public void setLayer(String layer) {
			this.layer = layer;
		}

		public String getClassfy() {
			return classfy;
		}

		public void setClassfy(String classfy) {
			this.classfy = classfy;
		}

		public String getType() {
			return type;
		}

		public void setType(String type) {
			this.type = type;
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
		public boolean isLeaf() {
			return leaf;
		}
		public void setLeaf(boolean leaf) {
			this.leaf = leaf;
		}
		public JsonNode getConfig() {
			return config;
		}
		public void setConfig(JsonNode config) {
			this.config = config;
		}

		public String getBelongto() {
			return belongto;
		}

		public void setBelongto(String belongto) {
			this.belongto = belongto;
		}
		
		public String getImplementClass() {
			return implementClass;
		}

		public void setImplementClass(String implementClass) {
			this.implementClass = implementClass;
		}
		
		

		public String getMemo() {
			return memo;
		}

		public void setMemo(String memo) {
			this.memo = memo;
		}

		@Override
		public String toString() {
			return "Payload [id=" + id + ", text=" + text + ", memo=" + memo
					+ ", belongto=" + belongto + ", leaf=" + leaf + ", config="
					+ config + ", type=" + type + ", implementClass="
					+ implementClass + ", classfy=" + classfy + ", layer="
					+ layer + "]";
		}

	}
	
	

}
