package  com.sunsheen.hearken.Sunsheen_system.component;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.hearken.dev.dao.jform.config.MultiTransactional;
import com.sunsheen.jfids.system.bizass.annotation.BixComponentPackage;
import com.sunsheen.jfids.system.bizass.annotation.Component;
import com.sunsheen.jfids.system.bizass.annotation.ParamItem;
import com.sunsheen.jfids.system.bizass.annotation.Params;
import com.sunsheen.jfids.system.bizass.annotation.ReturnItem;
import com.sunsheen.jfids.system.bizass.annotation.Returns;
import com.sunsheen.jfids.system.bizass.annotation.WebRemote;
import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;



@Service("DeleteDbConfigComponent")
@BixComponentPackage(dirname = "system/ai", type = "SYSTEM")
public class DeleteDbConfigComponent extends ABaseComponent {

    @Autowired
    @Qualifier("SaveDataComponent")
    IDataPort saveData;


   @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryData;

     @Override
    @MultiTransactional
    @WebRemote(paramsType= {"data","json"})
    @Component(name = "DeleteDbConfigComponent", memo = "删除数据库配置组接口",type = "data")
    @Params({@ParamItem(type = "java.util.Map", name = "data", comment = "数据")})
    @Returns({@ReturnItem(type = "java.util.List", name = "answers", comment = "返回应答列表")}) 
    public Object run(Map param) {
        param.put("dataId", "DbConfig.selectDbConfig");
       List<Map> result = (List<Map>) queryData.run(param);
       if (result.size() > 0) {
        String path = (String)  result.get(0).get("database_driver_jar");
        //获取根路径
           String[] parts = path.split("\\.", 2);
           String rootPath = System.getProperty("user.dir");
           String rootPathWithSlash = rootPath.replaceAll("\\\\", "/");
           if(parts.length > 1){
               boolean deleted = deleteFile(rootPathWithSlash+parts[1]);
               if (!deleted) {
                   throw new RuntimeException("删除文件失败");
               }
           }
       }
       Map<String, Object> map = new HashMap<>();
       param.remove("dataId");
       map.put("data",param);
       map.put("dataId", "DbConfig.deleteDbConfig");
       return saveData.run(map);
    }

    private boolean deleteFile(String pathStr) {
        File file = new File(pathStr);
        if (!file.exists()) {
            return true;
        }
        try {
                Path path = Paths.get(pathStr);
                Files.delete(path);
                return true;
        } catch (Exception e) {
            return false;
        }
    }
}
