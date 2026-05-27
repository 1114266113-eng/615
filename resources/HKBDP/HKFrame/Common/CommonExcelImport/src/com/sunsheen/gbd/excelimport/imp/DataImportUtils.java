package com.sunsheen.gbd.excelimport.imp;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import org.jboss.seam.ScopeType;
import org.jboss.seam.annotations.Name;
import org.jboss.seam.annotations.Scope;
import org.jboss.seam.annotations.remoting.WebRemote;

import com.sunsheen.gbd.excelimport.configuration.Context;
import com.sunsheen.gbd.excelimport.handler.PagedExcelResourceHandler;
import com.sunsheen.gbd.excelimport.strategy.PagedExcelResultCollector;
import com.sunsheen.hearken.common.logic.utils.BatchUtil;
import com.sunsheen.hearken.common.logic.utils.CommonUtils;
import com.sunsheen.jfids.system.base.composite.dao.IDao;
import com.sunsheen.jfids.system.config.Configs;
import com.sunsheen.jfids.system.security.login.Session;
import com.sunsheen.jfids.util.CommonUtil;

/**
 * 数据导入实用程序
 * @filename:
 * @filedescription:
 * @copyright:版权所有(C)2009-2050
 * @company:成都淞幸科技有限责任公司
 * @summary:
 * @othersummary:
 * @finisheddate:
 * @modifyrecords:
 * @version:1.0.0
 * @date:wugz/2015-3-5
 */
@Name("com.sunsheen.gbd.imp.DataImportUtils")
@Scope(ScopeType.SESSION)
public class DataImportUtils {
	public static final IDao dao = CommonUtil.getServiceFromScaDomain("DaoComponent",IDao.class);
	static{
		PagedExcelResourceHandler.loadResource("com/sunsheen/gbd/excelimport/imp/main_imp.xml");
	}

	/**
	 * 数据导入
	 * @param impConfigId Excel文件配置ID
	 * @param dataConfigId 数据文件配置ID
	 * @param file 服务器文件名
	 * @return
	 */
	@WebRemote
	public Map<String, Object> doImport(String impConfigId,String dataConfigId, String file, String changeType){
		 String retConfigId="";
		Map<String, Object> map=new HashMap<String, Object>();
		String impPath = Configs.get(impConfigId)+File.separator+file;
		Map<String, Object> batchMap = BatchUtil.getBatch();  //生成批次号、主键
		PagedExcelResultCollector result=null;
		try{
			Context ctx=Context.getContext();
			ctx.addSession(dao.getSession());
			ctx.addUser(Session.getCurrUser().getId(),Session.getCurrUser().getUsername());
			//ctx.addOrganization(Session.getCurrUser().getDepart().get(0).getId(),Session.getCurrUser().getDepart().get(0).getText());
			ctx.setRetconfigid(retConfigId);
			ctx.setBatchNum(batchMap.get("inbatid").toString());
			PagedExcelResourceHandler hander=new PagedExcelResourceHandler(dataConfigId,impPath,ctx);
			result=hander.handle();
			int successRow = result.getSuccessRow()-2;//除去表头2行
			int failureRow = result.getFailureRow();
			System.out.println(successRow+","+failureRow);
			if(result.isSuccess()){
				map.put(CommonUtils.RETCODE,"1");
				map.put(CommonUtils.RETMSG,"数据全部导入成功");
			}else{
				if (successRow > 0) {
					map.put(CommonUtils.RETCODE, "1");
					map.put(CommonUtils.RETMSG,"数据导入成功"+successRow +"条，失败"+failureRow+"条。");
				} else {
					map.put(CommonUtils.RETCODE, "0");
					map.put(CommonUtils.RETMSG,hander.getErrorMsg());
				}
				//返回错误信息
				map.put("errormsg", hander.getErrorMsg());
				//返回重复的记录
				map.put("repeatData",hander.getRepeatListData());
			}
			batchMap = BatchUtil.packBatchData(batchMap, dataConfigId, successRow, failureRow, "手动上报（结构化数据）", changeType, Session.getCurrUser());  //获取组装后的批次信息
			CommonUtils.saveDataBySqlMap("Batch.insert", batchMap);  //保存批次数据
			//返回批次信息
			map.put("batch", batchMap);
		}catch(InstantiationException e){
			e.printStackTrace();
			map.put(CommonUtils.RETCODE,"0");
			map.put(CommonUtils.RETMSG,"数据导入失败:"+e);
		}catch(IllegalAccessException e){
			e.printStackTrace();
			map.put(CommonUtils.RETCODE,"0");
			map.put(CommonUtils.RETMSG,"数据导入失败:"+e);
		}catch(ClassNotFoundException e){
			e.printStackTrace();
			map.put(CommonUtils.RETCODE,"0");
			map.put(CommonUtils.RETMSG,"数据导入失败:"+e);
		}catch(Exception e){
			e.printStackTrace();
			map.put(CommonUtils.RETCODE,"0");
			map.put(CommonUtils.RETMSG,"数据导入失败:"+e);
		}
		System.out.println("返回给页面的消息："+map);
		return map;
	}
}
