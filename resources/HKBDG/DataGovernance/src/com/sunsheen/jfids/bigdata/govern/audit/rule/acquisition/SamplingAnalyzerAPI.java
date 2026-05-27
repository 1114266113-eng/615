package com.sunsheen.jfids.bigdata.govern.audit.rule.acquisition;

import org.apache.spark.sql.*;
import org.apache.spark.sql.types.*;
import org.apache.spark.api.java.JavaSparkContext;
import org.hibernate.transform.Transformers;
import org.jboss.seam.annotations.Name;

import com.sunsheen.hkbp.dataaccess.db.bean.DBConfig;
import com.sunsheen.jfids.system.database.DBSession;
import com.sunsheen.jfids.util.DataBaseUtil;

import java.util.*;
import java.sql.*;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
	
@Name("SamplingAnalyzerAPI")
@Path("SamplingAnalyzerAPI")
public class SamplingAnalyzerAPI {
   
    @SuppressWarnings("unchecked")
	@GET
	@Path("/cul")
	@Produces(MediaType.APPLICATION_JSON)
    public Map<String, Object> cul(@QueryParam("tableName") String tableName,@QueryParam("col1") String col1, @QueryParam("col2")String col2){
		Map<String, Object> result = new HashMap();
		try{
		result = KingbaseConfidenceAnalyzer.analyzeConfidence("bdst."+tableName, col1, col2);
		}catch(Exception e){
			System.out.println("-----------------");
			e.printStackTrace();
		}
		return result;
    
    }
  
}
