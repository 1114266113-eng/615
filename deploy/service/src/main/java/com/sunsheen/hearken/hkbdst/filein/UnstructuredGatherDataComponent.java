package com.sunsheen.hearken.hkbdst.filein;


import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.apache.commons.beanutils.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.service.utils.InterfaceUtils;
import com.sunsheen.hearken.hkbdst.filein.componnet.BdstInFileConfig;
import com.sunsheen.hearken.hkbdst.filein.componnet.FileInfo;
import com.sunsheen.hearken.hkbdst.filein.componnet.FileTransferInfo;
import com.sunsheen.hearken.hkbdst.filein.componnet.FileTransferProgress;
import com.sunsheen.hearken.hkbdst.filein.componnet.UploadedMsg;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 非结构化资料集采集构件
 */
@Service("UnstructuredGatherDataComponent")
@BixComponentPackage(dirname = "hkbdst/filein", type = "SYSTEM")
public class UnstructuredGatherDataComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    @Autowired
    InterfaceUtils inter;

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort savedata;

    @Autowired
    @Qualifier("taskExecutor")
    private Executor taskExecutor;

    @Override
    @WebRemote
    @Component(name = "UnstructuredGatherDataComponent", memo = "获取非结构化资料集数据", type = "data")
    @Params({
        @ParamItem(type = "String", name = "in_file_config_id", comment = "非结构化资料集记录ID")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "非结构化资料集数据")
    })
    public Object run(Map param) {
        String in_file_config_id = (String) param.get("in_file_config_id");
        if (in_file_config_id == null || in_file_config_id.trim().isEmpty()) {
            throw new RuntimeException("in_file_config_id不能为空");
        }

        Map map = new HashMap<>();
        map.put("in_file_config_id", in_file_config_id);
        map.put("dataId", "FileInDbcon.getConfig");
        List<Map<String, Object>> resultList = (List<Map<String, Object>>) queryDataForList.run(map);
        if (resultList == null || resultList.isEmpty()) {
            throw new RuntimeException("未找到非结构化资料集配置，in_file_config_id=" + in_file_config_id);
        }
        //采集配置信息
        BdstInFileConfig cfg = new BdstInFileConfig();
        try {
            BeanUtils.copyProperties(cfg, resultList.get(0));
        } catch (Exception e) {
            // TODO Auto-generated catch block
            throw new RuntimeException("BeanUtils.copyProperties 失败", e);
        }
        //已经采集过的非结构化数据
        map.put("rescatalog_id", cfg.getRescatalog_id());
        map.put("dataId", "FileInDbcon.getFileRecord");
        List<Map<String, Object>> gatheredDataList = (List<Map<String, Object>>) queryDataForList.run(map);
        
        //获取文件列表
        List<FileInfo> files = getFileList(cfg);
        //采集方式，筛选文件
        files = filterFiles(files,gatheredDataList,cfg.getIncremental());
        //插入采集记录
        String bdst_in_config_record_id = insertGatheredData(files.size(),cfg);
        //文件上传到存储系统，并更新数据库记录
        uploadFilesToStorage(files,cfg,bdst_in_config_record_id);
        return "任务启动成功，" + files.size() + "个文件开始采集";
    }

    private String insertGatheredData(int size, BdstInFileConfig cfg) {
        // TODO Auto-generated method stub
        //插入采集记录
        String bdst_in_config_record_id = UUID.randomUUID().toString().replaceAll("-","");
        Map<String, Object> map = new HashMap<>();
        map.put("bdst_in_config_id", cfg.getIn_file_config_id());
        map.put("data_count", size);
        map.put("bdst_in_config_record_id", bdst_in_config_record_id);
        //执行插入操作
        savedata.run("FileInDbcon.insertRecordData",map);
        return bdst_in_config_record_id;
    }

    private List<FileInfo> filterFiles(List<FileInfo> files, List<Map<String, Object>> gatheredDataList, String incremental) {
        // TODO Auto-generated method stub
        List<FileInfo> newFiles = new ArrayList<>();
        for (FileInfo file : files) {
            if(file.isDirectory()){
                continue;
            }
            String originFilePath = file.getDirectory() +  file.getName();
            //本次是否采集
            boolean isGathered = true;
            for (Map<String, Object> map : gatheredDataList) {
                String originFilePath_1 = map.get("origin_file_path").toString() +  map.get("origin_file_name").toString();
                if(!originFilePath_1.equals(originFilePath)){
                    continue;
                }
                file.setOldIndex(map);//设置旧文件索引
                file.setFile_id(map.get("file_id").toString());
                file.setFirstGathered(false);
                if(incremental.equals("0")){//增量采集
                    long i1 = (long)map.get("file_modifyTime");
                    long i2 = file.getModifyTime();
                    if(i1==i2){ 
                        isGathered = false;
                        break;
                    }
                }else{
                    isGathered = true;
                    break;
                }  
            }
            if(isGathered){
                newFiles.add(file);
            }
        }
        return newFiles;
    }

    private void uploadFilesToStorage(List<FileInfo> files, BdstInFileConfig cfg,String bdst_in_config_record_id) {
        String inway = cfg.getInway();
        String getComponentName = "TransferFilesForm" + inway + "Component";
        IDataPort uploadFileComponent = inter.getIDataPortByComponentName(getComponentName);
        //进度条
        FileTransferInfo fileTransferInfo = new FileTransferInfo();
        fileTransferInfo.setFileInfoList(files);
        fileTransferInfo.setIn_file_config_id(cfg.getIn_file_config_id());
        fileTransferInfo.setIn_file_config_name(cfg.getIn_file_config_name());
        fileTransferInfo.setRescatalog_id(cfg.getRescatalog_id());
        FileTransferProgress.addFileInfoListForCurrentUser(List.of(fileTransferInfo));

        String currentUserId = ServiceContexts.getSystemAdapter().getCurrentUser().getAccount();
        long startTime = System.currentTimeMillis();
        for (FileInfo file : files) {
            file.setStatusName("未开始");
            taskExecutor.execute(() -> uploadSingleFile(file, cfg, uploadFileComponent,currentUserId,bdst_in_config_record_id,startTime));
        }
    }

    private void uploadSingleFile(FileInfo file, BdstInFileConfig cfg, IDataPort uploadFileComponent,String currentUserId,String bdst_in_config_record_id,long startTime) {
        try{
            uploadFileComponent.run(cfg, file);
            UploadedMsg um = file.getUploadedMsg();
            Map<String, Object> map = buildFileMap(file, cfg, um);
            if (file.getStatus() == 1) {
                if (file.getFile_id() == null) {
                    savedata.run("FileInDbcon.insertFile", map);
                    //文件数量+1
                    savedata.run("FileInDbcon.updateFileCount",map);
                } else {
                    map.put("file_id", file.getFile_id());
                    savedata.run("FileInDbcon.updateFile", map);
                }
            } else {
                map.put("bdst_in_config_record_id", bdst_in_config_record_id);
                savedata.run("FileInDbcon.inserterror", map);
            }
            //更新采集记录
            Map<String, Object> map_1 = new HashMap<>();
            map_1.put("bdst_in_config_record_id", bdst_in_config_record_id);
            map_1.put("duration_time", System.currentTimeMillis() - startTime);         
            savedata.run("FileInDbcon.updateRecordData",map_1);
        }finally{
            //上传完成后，移除进度条。现在统一由前端手动掉接口清理
            // FileTransferProgress.removeFileInfoListForUser(cfg.getIn_file_config_id(),file,currentUserId);
        }
    }

    private Map<String, Object> buildFileMap(
        FileInfo file, BdstInFileConfig cfg, UploadedMsg um) {

        Map<String, Object> map = new HashMap<>();
        map.put("in_file_config_id", cfg.getIn_file_config_id());
        map.put("rescatalog_id", cfg.getRescatalog_id());
        map.put("origin_file_name", file.getName());
        map.put("origin_file_path", file.getDirectory());
        map.put("file_modifyTime", file.getModifyTime());
        map.put("file_size", file.getSize());
        map.put("file_type", file.getFileType());
        map.put("storage_id", cfg.getStorage_id());
        map.put("file_path", um.getFile_path());
        map.put("file_download_url", um.getFile_download_url());
        map.put("file_name", um.getFile_name());
        map.put("msg", um.getMsg());
        return map;
    }

    private List<FileInfo> getFileList(BdstInFileConfig tableConfig) {
        String inway = tableConfig.getInway();
        String getComponentName = inway + "GetFileListComponent";
        IDataPort getFileListComponent = inter.getIDataPortByComponentName(getComponentName);

        List<FileInfo> files = (List<FileInfo>) getFileListComponent.run(tableConfig);
        
        // 根据文件名规则进行过滤
        String filenameRule = tableConfig.getFilename_rule();
        if (filenameRule != null && !filenameRule.trim().isEmpty()) {
            Pattern pattern = Pattern.compile(filenameRule);
            files.removeIf(file -> !pattern.matcher(file.getName()).matches());
        }
        
        return files;
    }

    
}
