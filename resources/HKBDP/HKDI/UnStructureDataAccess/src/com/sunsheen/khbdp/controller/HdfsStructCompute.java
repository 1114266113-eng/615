package com.sunsheen.khbdp.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

import com.sunsheen.hkbp.commmon.hdfs.tools.CommonHdfs;
import com.sunsheen.hkbp.commmon.hdfs.tools.ContantsHdfs;

public class HdfsStructCompute extends RecursiveTask<CommonTreeModel>{

    private String path;
    private int grade;
    private int sequence;
    private String belongto;
    private CommonTreeModel.Data data;
    private String id;

    public HdfsStructCompute(String path, int grade,int sequence,String belongto) {
        this.path = path;
        this.grade = grade;
        this.id = path.hashCode()+"";
        this.sequence = sequence;
        this.belongto = belongto;
    }

    @Override
    protected CommonTreeModel compute() {
        CommonTreeModel model = new CommonTreeModel(id,CommonHdfs.getName(path),path,sequence,grade,belongto);
        if(CommonHdfs.isDir(path)){
        	model.setLeaf(false);
        	// 设置文件夹的图标
//        	model.setIconCls("");
            List<CommonTreeModel> childrenList = new ArrayList<>();
            String[] childPaths = CommonHdfs.listFiles(new String[]{path},null);
            if(childPaths.length==0){
            	model.setLeaf(true);
            }else{
	            for(int i=0;i<childPaths.length;i++){
	                HdfsStructCompute compute = new HdfsStructCompute(childPaths[i].replace(ContantsHdfs.root,""),grade+1,i+1,id);
	                compute.fork();
	                CommonTreeModel childModel = compute.join();
	                childrenList.add(childModel);
	            }
            }	
            model.setChildren(childrenList);
        }else{
        	// 设置文件的图标
//        	model.setIconCls("");
            model.setChildren(new ArrayList<>());
        }
        return model;
    }

    
    public static void main(String[] args) throws ExecutionException, InterruptedException {
        System.setProperty("HADOOP_USER_NAME", "zdc");//设置用户
        ForkJoinPool forkJoinPool = new ForkJoinPool();
        HdfsStructCompute compute = new HdfsStructCompute("/testuser/zdc",1,1,null);
        CommonTreeModel model = forkJoinPool.submit(compute).get();
        System.out.println(model.toString());
    }
}

