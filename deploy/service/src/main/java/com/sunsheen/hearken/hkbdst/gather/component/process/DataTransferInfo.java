package com.sunsheen.hearken.hkbdst.gather.component.process;

import java.util.List;

public class DataTransferInfo {
    private String in_db_config_id;
    private String in_db_config_name;
    private double progress;
    private String statusName;
    /**
     * 状态，数据传输是否完成，0表示正在传输，1表示完成,-1表示失败
     */
    private int status = 0;
    private String speed = "0条";
    private String name;

    //数据总量
    private long size = 0;
    //成功传输的数量
    private long successSize = 0;

    //失败传输的数量
    private long failSize = 0;

    /**
     * 该进度行所属登录用户（进度注册表按用户分组）。
     * 采集的成功/失败发生在异步线程中，届时拿不到当前用户上下文，故在注册时固化到此字段，
     * 供任务结束后的自动移除定位所属列表。
     */
    private String ownerUserId;

    public long getFailSize() {
        return failSize;
    }

    public void setFailSize(long failSize) {
        synchronized (this) {
            this.failSize += failSize;
            if((this.successSize+this.failSize)==this.size){
                if(this.failSize>0){
                    this.status = -1;
                    this.statusName = this.failSize + "条失败";
                } else {
                    this.status = 1;
                    this.statusName = "完成";
                }
            }
        }
        // 采集成功进入终态后，自动从用户进度注册表移除该行，避免同配置历史记录累积
        if (this.status == 1) {
            DataTransferProgress.removeDataTransferInfoIfFinished(this);
        }
    }

    public long getSuccessSize() {
        return successSize;
    }

    public void setSuccessSize(long successSize) {
        synchronized (this) {
            this.successSize += successSize;
            this.speed = this.successSize + "";
            this.progress = (double) this.successSize / this.size * 100;
            if((this.successSize+this.failSize)==this.size){
                if(this.failSize>0){
                    this.status = -1;
                    this.statusName = this.failSize + "条失败";
                } else {
                    this.status = 1;
                    this.statusName = "完成";
                }
            }
        }
        // 采集成功进入终态后，自动从用户进度注册表移除该行，避免同配置历史记录累积
        if (this.status == 1) {
            DataTransferProgress.removeDataTransferInfoIfFinished(this);
        }
    }
    
    public long getSize() {   
        return size;
    }
    public void setSize(long size) {
        this.size = size;
    }
    public String getIn_db_config_id() {
        return in_db_config_id;
    }
    public void setIn_db_config_id(String in_db_config_id) {
        this.in_db_config_id = in_db_config_id;
    }
    public String getIn_db_config_name() {
        return in_db_config_name;
    }
    public void setIn_db_config_name(String in_db_config_name) {
        this.in_db_config_name = in_db_config_name;
    }
    public double getProgress() {
        return progress;
    }
    public void setProgress(double progress) {
        this.progress = progress;
    }
    public void setStatusName(String statusName) {
        this.statusName = statusName;
    }
    public void setStatus(int status) {
        this.status = status;
    }
    public void setSpeed(String speed) {
        this.speed = speed;
    }
    public void setName(String name) {
        this.name = name;
    }
    public String getStatusName() {
        return statusName;
    }

    public String getOwnerUserId() {
        return ownerUserId;
    }

    public void setOwnerUserId(String ownerUserId) {
        this.ownerUserId = ownerUserId;
    }
    public int getStatus() {
        return status;
    }
    public String getSpeed() {
        return speed;
    }
    public String getName() {
        return name;
    }

}
