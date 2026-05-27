1.修改数据库部署包配置文件persistence.xml方言<property name="hibernate.dialect" value="org.hibernate.dialect.PostgreSQLDialect"/>  
2.修改数据库db_config_connect表中bd_classify为‘默认库’的数据
3.修改xxl-job-executor.properties中配置信息
4.发布
	4.1需要在HKBDST\resources\HKBDP\HKResCatalog\RSCommon\InnerCommon\src\com\sunsheen\hkbp\config\rs目录下：
		Map+数据库类型如Mapkbdb.cfg文件中存储了数据库字段映射类型，com_datatype表中存了元数据定义的数据类型，要匹配对应
	4.2 CommonDBUtils.getUrl()中需要有对应的数据库类型
	4.3 DBClass.cfg中定义了对应类型数据库处理抽象工厂实现类的路径，路径在：com.sunsheen.hkbp.rs.catalog.publish.factorys
	4.4 创建表时ddl语句模板在com\sunsheen\hkbp\rs\catalog\publish\factorys\Velocity\路径下对应的数据库类型，如postgreCreateddl.vm
5.创建默认角色 CREATE ROLE "gpadmin" CREATEDB LOGIN REPLICATION PASSWORD 'Jufeng2010@';
6.默认创建ods\dw\dm模式（表空间）
	CREATE SCHEMA "ods" AUTHORIZATION "gpadmin";
	CREATE SCHEMA "dw" AUTHORIZATION "gpadmin";
	CREATE SCHEMA "dm" AUTHORIZATION "gpadmin";
7.resources\HKDTS\SQLTool\src\com\sunsheen\jfids\hkdts\dataout目录下DATAOUT.vm和DataOut.cfg中的csvPath的路径要修改为实际存储路径
8.调度任务配置保存时会通过http请求TaskSchedulingCenter，将任务状态改为执行中
	地址在\WEB-INF\classes\com\sunsheen\hkbp\xxljob\schedule\api\ScheduleCenter.cfg文件中的BaseUrl
9.调度任务执行器数据在xxl_job_qrtz_trigger_group表中，将address_type设置为1，再将address_list加入ScheduleCenter的部署ip:9999
10.新加的数据库类型com.sunsheen.hearken.common.commondb.CommonDBUtils中，要做对应的处理
11.com_add_type、com_datatype、dh_type、db_config_connect、in_di_type、xxl_job_group、xxl_job_qrtz_trigger_group、xxl_job_user表的数据要保留
12.HKBDST.war\com\sunsheen\jfids\pm\complib目录下是算法的配置文件，xml文件中type：hkda是数据分析，hkdh是数据处理，name要与文件名一致，
保存算法的时候会通过名称去往对应的xml文件中写入数据；
13.要添加数据处理构件要往hkdh.xml文件中写入数据，流程编辑器右边的构件是通过读取xml加载的；
14.算法管理左侧的算法树是加载的HKBDST.war\com\sunsheen\jfids\pm\complib目录下xml文件，根据type=hkda加载的
15.xml文件中可能有使用//进行注释的代码，要修改成/* */或者其他xml注释方式进行注释，否则解析时会报错
16.新增算法分类的时候会往目录下写入新的xml文件，要注意迁移或者其他时候需要处理相关xml文件
17.修改流程服务地址，var ROOTPATH ="localhost:8888/HKBDST";修改为实际地址
	/HKBDST/resources/HKBDP/HKDH/DataHandlerTypeMgr/page/DataHandlerTypeMgr.pix/insertType.pix
	/HKBDST/resources/HKBDP/HKDH/DataHandlerTypeMgr/page/DataHandlerTypeMgr.pix/delType.pix
	/HKBDST/resources/HKBDP/HKDH/DataHandlerTypeMgr/page/DataHandlerTypeMgr.pix/updateType.pix
18.修改sql修改分析流程类型菜单页面地址：
	UPDATE "public"."ts_model" SET  "url" = 'HKBDP/HKDH/DataHandlerTypeMgr/daTypeMgr.xhtml' where "id" = 'dataanalysisprocess';
19.数据采集定时任务调度，改为使用xxljob执行，由于原本执行器会调用pm相关内容依赖太多，所有修改为通过http调用原本的handler进行处理
20.数据连接中需要配置一个名为JRK的连接
21.DAConf.cfg配置中有流程相关的服务配置信息要修改