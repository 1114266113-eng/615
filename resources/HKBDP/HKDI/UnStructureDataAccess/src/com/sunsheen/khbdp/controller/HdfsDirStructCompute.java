package com.sunsheen.khbdp.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

import com.sunsheen.hkbp.commmon.hdfs.tools.CommonHdfs;
import com.sunsheen.hkbp.commmon.hdfs.tools.ContantsHdfs;

public class HdfsDirStructCompute extends RecursiveTask<CommonTreeModel> {

	private String path;
	private int grade;
	private int sequence;
	private String belongto;
	private CommonTreeModel.Data data;
	private String id;

	public HdfsDirStructCompute(String path, int grade, int sequence,
			String belongto) {
		this.path = path;
		this.grade = grade;
		this.id = path.hashCode() + "";
		this.sequence = sequence;
		this.belongto = belongto;
	}

	@Override
	protected CommonTreeModel compute() {
		CommonTreeModel model = new CommonTreeModel(id,
				CommonHdfs.getName(path), path, sequence, grade, belongto);
		if (CommonHdfs.isDir(path)) {
			
			String[] childPaths = CommonHdfs.listFiles(new String[] { path },
					null);
			List<String> childDir = new ArrayList<>();
			for (String s : childPaths) {
				if (CommonHdfs.isDir(s)) {
					childDir.add(s);
				}
			}
			if (childDir.size() > 0) {
				model.setLeaf(false);
				List<CommonTreeModel> childrenList = new ArrayList<>();
				for (int i = 0; i < childDir.size(); i++) {
					HdfsDirStructCompute compute = new HdfsDirStructCompute(
							childDir.get(i).replace(ContantsHdfs.root, ""),
							grade + 1, i + 1, id);
					compute.fork();
					CommonTreeModel childModel = compute.join();
					childrenList.add(childModel);
				}
				model.setChildren(childrenList);
			}
		} else {
			return null;
		}
		return model;
	}

	public static void main(String[] args) throws ExecutionException,
			InterruptedException {
		System.setProperty("HADOOP_USER_NAME", "zdc");// 设置用户
		ForkJoinPool forkJoinPool = new ForkJoinPool();
		HdfsStructCompute compute = new HdfsStructCompute("/testuser/zdc", 1,
				1, null);
		CommonTreeModel model = forkJoinPool.submit(compute).get();
		System.out.println(model.toString());
	}

}
