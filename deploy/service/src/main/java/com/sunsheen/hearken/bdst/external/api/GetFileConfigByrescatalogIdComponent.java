package com.sunsheen.hearken.bdst.external.api;

import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service("com.sunsheen.hearken.bdst.external.api.GetFileConfigByrescatalogIdComponent")
@BixComponentPackage(dirname = "hkbdst/filein", type = "SYSTEM")
public class GetFileConfigByrescatalogIdComponent  extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;
    @Override
    @WebRemote
    @Component(name = "com.sunsheen.hearken.bdst.external.api.GetFileConfigByrescatalogIdComponent", memo = "根据资料集id获取文件信息", type = "data")
    @Params({
            @ParamItem(type = "String", name = "rescatalog_id", comment = "资料集ID")
    })
    @Returns({
            @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集数据")
    })
    @Transactional
    public Object run(Map param) {
        param.put("dataId","UnRescatalogRecord.selectFileRescatalogById");
        return queryDataForList.run( param);
    }
}
