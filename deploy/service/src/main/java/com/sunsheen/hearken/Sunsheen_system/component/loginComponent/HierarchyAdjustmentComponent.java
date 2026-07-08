package com.sunsheen.hearken.Sunsheen_system.component.loginComponent;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.annotation.*;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service("HierarchyAdjustmentComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class HierarchyAdjustmentComponent extends ABaseComponent {

    @Override
    @MultiTransactional
    @WebRemote(paramsType = {"data", "json"})
    @Component(name = "HierarchyAdjustmentComponent", memo = "层级调整", type = "data")
    @Params({@ParamItem(type = "java.util.List", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")})
    public Object run(Map param) {
        throw new UnsupportedOperationException("Unimplemented method 'run'");
    }

}
