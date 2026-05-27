package com.sunsheen.hkbdp.hkdi.hdfs;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.Serializable;
import java.net.URI;
import java.net.URISyntaxException;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.system.servlet.Servlet;

/*
 * 获取所有文件名以及所在文件夹，组装成平台Tree的数据源
 */
@Servlet(value = "/getFileInfoToTreeDataSourceServlet.svt", anonymous = true)
public class GetFileInfoToTreeDataSourceServlet extends HttpServlet{

	private static final long serialVersionUID = -3962499779040918993L;
	private Configuration conf;
	private URI uri;
	private String hadoopUserName;

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		doPost(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		resp.setContentType("application/json;charset=UTF-8");
		
		req.setCharacterEncoding("UTF-8");
		conf = new Configuration();
//		String userName = Session.getCurrUser().getAccount();//hdfs
		String userName ="hdfs";
		System.setProperty("HADOOP_USER_NAME", userName);
		String path = Configs.get("Hadoop.UseFolder");
		String hdfsUri = Configs.get("Hadoop.HDFS_URI");
		if (hdfsUri.endsWith("/")) {
			hdfsUri.substring(0, hdfsUri.length() - 1);
		}
		PrintWriter out = resp.getWriter();
		try {
			uri = new URI(hdfsUri);
			FileSystem remote = FileSystem.get(uri, conf);
//			FileStatus[] status = remote.globStatus(new Path(uri.toString()+ "/" + path + "/"+userName));
			FileStatus[] status = remote.globStatus(new Path(uri.toString()+ "/" + path));
			List<Tree> list = new ArrayList<>();
			int index = 1;
			for (FileStatus fileStatu : status) {
				getAllFileInfoByHdfs(remote, fileStatu, list, index, null);
			}
			out.write(JSON.toJSONString(list, SerializerFeature.WriteNullListAsEmpty, 
												SerializerFeature.WriteNullStringAsEmpty));
			out.flush();
			out.close();
		} catch (URISyntaxException e) {
			e.printStackTrace();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	
	private List<Tree> getAllFileInfoByHdfs(FileSystem fs, FileStatus fileStatu, List<Tree> list, int index, Tree t) throws FileNotFoundException, IOException {
		if (fileStatu.isDirectory()) {
			Tree tree = new Tree();
			String dirName = fileStatu.getPath().getName();
			tree.data.text = dirName;
			tree.data.id = fileStatu.getPath().toString().replace(uri.toString(), "");
			tree.id = fileStatu.getPath().toString().replace(uri.toString(), "");
			Date date = new Date(fileStatu.getModificationTime());
			SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			tree.data.memo = dateFormat.format(date);
			double size = fs.getContentSummary(fileStatu.getPath()).getLength() / 1000d;
			DecimalFormat df = new DecimalFormat("0.00");
			tree.data.size = String.valueOf(df.format(size)) + "KB";
			if (size >= 1000) {
				size = size / 1000f;
				tree.data.size = String.valueOf(df.format(size)) + "MB";
			}
			if (size >= 1000) {
				size = size / 1000f;
				tree.data.size = String.valueOf(df.format(size)) + "GB";
			}
			tree.text = dirName;
			tree.iconCls = "";
			tree.data.iconcls = "";
			tree.data.sequence = 0;
			tree.leaf = false;
			tree.checkbox = false;
			tree.cls = fileStatu.getGroup().toString();
			tree.expanded = false;
			tree.data.grade = index;
			if (t != null) {
				tree.data.belongto = t.id;
			}
			list.add(tree);
			
			FileStatus[] status = fs.listStatus(fileStatu.getPath());
			if (status.length > 0) {
				List<Tree> l = new ArrayList<>();
				tree.children = l;
				index++;
				for (FileStatus f : status) {
					getAllFileInfoByHdfs(fs, f, l, index, tree);
				}
			}
			else {
				tree.leaf = true;
				tree.iconCls = "x-tree-ec-icon x-tree-elbow-plus";
//				tree.data.iconcls="x-tree-ec-icon x-tree-elbow-minus";
			}
		}
		else if (fileStatu.isFile()) {
			Tree tree = new Tree();
			String fileName = fileStatu.getPath().getName();
			fileStatu.getPath();
			tree.data.text = fileName;
			tree.data.id = fileStatu.getPath().toString().replace(uri.toString(), "");
			tree.id = fileStatu.getPath().toString().replace(uri.toString(), "");
			tree.data.sequence = 0;
//			tree.iconCls = "office_page_white_text_png";
			Date date = new Date(fileStatu.getModificationTime());
			SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			tree.data.memo = dateFormat.format(date);
			double size = fs.getContentSummary(fileStatu.getPath()).getLength() / 1000d;
			DecimalFormat df = new DecimalFormat("0.00");
			tree.data.size = String.valueOf(df.format(size) + "KB");
			if (size >= 1000) {
				size = size / 1000d;
				
				tree.data.size = String.valueOf(df.format(size)) + "MB";
			}
			if (size >= 1000) {
				size = size / 1000d;
				tree.data.size = String.valueOf(df.format(size)) + "GB";
			}
			tree.text = fileName;
			tree.leaf = true;
			tree.checkbox = false;
			tree.cls = fileStatu.getGroup().toString();
			if (t != null) {
				tree.data.belongto = t.id;
			}
			tree.expanded = false;
			tree.data.grade = index;
			list.add(tree);
		}
		return list;
	}

	/**
	 * 前台平台Tree需要的数据格式封装
	 *
	 */
	private static class Tree implements Serializable{
	
		private static final long serialVersionUID = 8558391178040552576L;
		
		private String id;
		private String text;
		private String cls;
		private String uiProvider = "col";
		private Data data;
		private Tree father;
		private List<Tree> children;
		private boolean checkbox;
		private boolean checked;
		private boolean expanded;
		private boolean leaf;
		private String iconCls;
		
		public Tree() {
			this.data = new Data();
		}
		
		public Tree getFather() {
			return father;
		}

		public void setFather(Tree father) {
			this.father = father;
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

		public List<Tree> getChildren() {
			return children;
		}

		public void setChildren(List<Tree> children) {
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

		private static class Data implements Serializable{

			private static final long serialVersionUID = 5945366340623038335L;
			
			private int sequence;
			private int grade;
			private String belongto;
			private String memo;
			private String id;
			private String text;
			private String iconcls;
			private String size;
			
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
				return "{sequence=" + sequence + ", grade=" + grade
						+ ", belongto=" + belongto + ", memo=" + memo + ", id="
						+ id + ", text=" + text + ", iconcls=" + iconcls + "}";
			}

			public String getSize() {
				return size;
			}

			public void setSize(String size) {
				this.size = size;
			}
			
		}

		@Override
		public String toString() {
			return "{id=" + id + ", text=" + text + ", cls=" + cls
					+ ", data=" + data + ", chilren=" + children + ", checkbox="
					+ checkbox + ", checked=" + checked + ", expanded="
					+ expanded + ", leaf=" + leaf + ", iconCls=" + iconCls
					+ "}";
		}

		public String getUiProvider() {
			return uiProvider;
		}

		public void setUiProvider(String uiProvider) {
			this.uiProvider = uiProvider;
		}
		
	}

}
