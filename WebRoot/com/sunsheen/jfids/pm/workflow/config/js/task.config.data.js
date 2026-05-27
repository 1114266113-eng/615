/**
 * 该文件表示任务节点的配置数据模型。
 */
{       
	    //节点前置拦截器
	   "PreInterceptors": [
               {
            	   "key": "com.sunsheen.jfids.pm.interceptor.TaskProExecutionInterceptor",
            	   "name": "任务执行前的拦截器",
            	   "type": "java"
               }
               ],
	    //节点后置拦截器
	    "PostInterceptors": [
               {
            	   "key": "com.sunsheen.jfids.pm.interceptor.TaskPostExecutionInterceptor",
            	   "name": "任务执行后的拦截器",
            	   "type": "java"
               }
               ],
	    //节点完成拦截器
	    "finishInterceptors": [
	         {
	             "key": "com.sunsheen.jfids.pm.interceptor.TaskFinishExecutionInterceptor",
	             "name": "任务完后后的拦截器",
	             "type": "java"
	         }
	     ],
	     "params": [
	         {
	             "key": "HKPM_WF_TASK_PARTICIPANTS",//任务参与者信息
	             "name": "参与者",
	             "value": "[{type:0,participant:10001,participantName:\"淞幸科技\"},{type:0,participant:10002,participantName:\"成信高科\"}]"
	            	// "value": "[{type:0,participant:\"HKPM_WF_TASK_PARTICIPANTS_STARTOR\",participantName:\"HKPM_WF_TASK_PARTICIPANTS_STARTOR\"}]"//选择流程发起人时
	         },
	         {
	        	 "key": "HKPM_WF_TASK_PARTICIPANTS_CUSTOM",//任务参与者自定义信息
	        	 "name": "任务参与者自定义",
	        	 "value": "[{key:'com.sunsheen.jfids.pm.interceptor.TaskParticipantHandler',name:'参与者分配器',type:'java'}]"
	         },
	         {
	             "key": "HKPM_WF_TASK_TYPE",//任务类型
	             "name": "类型",
	             "value": "4"//默认值：0-一般；2-分支；4-多人(勾选了“启用会签设置”)
	         },
	         {
	             "key": "HKPM_WF_TASK_TYPE_MULTI_RULE",//多人任务规则类型
	             "name": "规则",
	             "value": "0"//0-计数；2-百分比
	         },
	         {
	             "key": "HKPM_WF_TASK_TYPE_MULTI_RULE_VALUE",//多人任务规则值
	             "name": "规则值",
	             "value": "2"//如果“多人任务规则类型”为计数，则该值为大于0的正整数；如果“多人任务规则类型”为百分比，则该值为0-100%之间的数字
	         },
	         {
	        	 "key": "HKPM_WF_TASK_TYPE_MULTI_RULE_TYPE",//多人任务决策类型
	        	 "name": "决策类型",
	        	 "value": "2"//0-一般；2-通过；4-拒绝
	         }
	         ,
	         {
	             "key": "HKPM_WF_TASK_ACTION_URL",//绑定的表单
	             "name": "表单",
	             "value": "com/sunsheen/jfids/pm/demo/index.xhtml"//表单值
	         }
	         ,
	         {
	        	 "key": "HKPM_WF_TASK_BASE_SEND_MSG_ABLE",//是否发送短信
	        	 "name": "是否发送短信",
	        	 "value": "1"//1-是；0-否
	         }
	         ,
	         {
	        	 "key": "HKPM_WF_TASK_BASE_SEND_EMAIL_ABLE",//是否发送邮件
	        	 "name": "是否发送邮件",
	        	 "value": "1"//1-是；0-否
	         }
	         ,
	         {
	        	 "key": "HKPM_WF_TASK_BASE_CHANGE_CURRENT_PARTICIPANT_ABLE",//是否可改变当前任务的参与者
	        	 "name": "是否可改变当前任务的参与者",
	        	 "value": "1"//1-是；0-否
	         }
	         ,
	         {
	        	 "key": "HKPM_WF_TASK_BASE_CHANGE_AFTER_PARTICIPANT_ABLE",//是否可改变后续任务的参与者
	        	 "name": "是否可改变后续任务的参与者",
	        	 "value": "1"//1-是；0-否
	         }
	         ,
	         {
	        	 "key": "HKPM_WF_TASK_BASE_JUMP_FREE_ABLE",//是否可自由跳转
	        	 "name": "是否可自由跳转",
	        	 "value": "1"//1-是；0-否
	         }
	         ,
	         {
	        	 "key": "HKPM_WF_TASK_EVENT_START_CODE",//开始事件代码
	        	 "name": "开始事件代码",
	        	 "value": "print(1);"//BeanShell代码
	         }
	         ,
	         {
	        	 "key": "HKPM_WF_TASK_EVENT_END_CODE",//结束事件代码
	        	 "name": "结束事件代码",
	        	 "value": "print(2);"//BeanShell代码
	         }
	     ]

}