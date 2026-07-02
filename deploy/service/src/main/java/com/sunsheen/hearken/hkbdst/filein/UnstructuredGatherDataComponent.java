package com.sunsheen.hearken.hkbdst.filein;


import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.apache.commons.beanutils.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.hearken.dev.service.utils.InterfaceUtils;
import com.sunsheen.hearken.hkbdst.filein.componnet.BdstInFileConfig;
import com.sunsheen.hearken.hkbdst.filein.componnet.FileInfo;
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
        //文件上传到存储系统
        Map uploadResult = uploadFilesToStorage(files,cfg);

        return uploadResult;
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

    private Map uploadFilesToStorage(List<FileInfo> files, BdstInFileConfig cfg) {
        // TODO Auto-generated method stub
        String inway = cfg.getInway();
        String getComponentName = "TransferFilesForm" + inway + "Component";
        IDataPort uploadFileComponent = inter.getIDataPortByComponentName(getComponentName);
        //上传成功文件数
        int successCount = 0;
        //上传失败文件数
        int failCount = 0;
        List<Map<String, Object>> mapList = new ArrayList<>();
        for (FileInfo file : files) {
            if(file.isDirectory()){
                continue;
            }
            Object result = uploadFileComponent.run(cfg,file);
            if (result == null) {
                throw new RuntimeException("TransferFilesFormComponent 失败");
            }
            UploadedMsg um = (UploadedMsg) result;
            if(um.getCode()==1){
                successCount++;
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
                
                if(file.getFile_id()==null){
                    savedata.run("FileInDbcon.insertFile",map);
                }else{
                    map.put("file_id", file.getFile_id());
                    savedata.run("FileInDbcon.updateFile",map);
                }
                
                mapList.add(map);
            }else{
                failCount++;
            }
        }
        Map ret = new HashMap<>();
        ret.put("successCount", successCount);
        ret.put("failCount", failCount);
        ret.put("mapList", mapList);
        return ret;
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
