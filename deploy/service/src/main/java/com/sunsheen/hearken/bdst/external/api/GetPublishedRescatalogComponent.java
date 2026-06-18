package com.sunsheen.hearken.bdst.external.api;

import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service("com.sunsheen.hearken.bdst.external.api.GetPublishedRescatalogComponent")
@BixComponentPackage(dirname = "hkbdst/filein", type = "SYSTEM")
public class GetPublishedRescatalogComponent extends ABaseComponent {

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;
    @Override
    @WebRemote
    @Component(name = "com.sunsheen.hearken.bdst.external.api.GetPublishedRescatalogComponent", memo = "获取已发布的资料集", type = "data")
    @Params({
            @ParamItem(type = "String", name = "rescatalog_id", comment = "资料集ID")
    })
    @Returns({
            @ReturnItem(type = "java.util.Map", name = "result", comment = "资料集数据")
    })
    @Transactional
    public Object run(Map param) {
        param.put("dataId","FileInToBean.selectPublishedRescatalog");
       return   queryDataForList.run( param);
    }
}
