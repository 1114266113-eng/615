package com.sunsheen.hearken.hkbdst.filein;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseDialect;
import com.sunsheen.hearken.hkbdst.common.db.util.DatabaseType;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 非结构化资料集采集构件
 */
@Service("MinIOCreateDirComponent")
@BixComponentPackage(dirname = "hkbdst/filein", type = "SYSTEM")
public class MinIOCreateDirComponent extends ABaseComponent {

    @Override
    @WebRemote
    @Component(name = "MinIOCreateDirComponent", memo = "创建MinIO目录组件", type = "data")
    @Params({
        @ParamItem(type = "String", name = "storage_server_ip", comment = "MinIO服务器ip"),
        @ParamItem(type = "String", name = "storage_server_port", comment = "MinIO服务器端口"),
        @ParamItem(type = "String", name = "storage_server_access_key", comment = "MinIO访问密钥"),
        @ParamItem(type = "String", name = "storage_server_secret_key", comment = "MinIO密钥"),
        @ParamItem(type = "String", name = "storage_server_bucket_name", comment = "MinIO桶名称"),
        @ParamItem(type = "String", name = "storage_server_dir_name", comment = "MinIO目录名称"),
        @ParamItem(type = "String", name = "storage_server_dir_path", comment = "MinIO目录路径"),
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "非结构化资料集数据")
    })
    public Object run(Map param) {
        
        
        return true;
    }

    
}
