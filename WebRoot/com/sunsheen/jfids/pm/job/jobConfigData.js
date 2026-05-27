var jobConfigData={
				    		name:{InputFile:"输入文件",OutputFile:"输出文件"},
				    		arrData:[
						              {key:"KeyNode",name:"是否关键节点",value:"false",comb:'text'},{key:'Hold',name:"Run on hosts",value:''},{key:'JobGroup',name:"JobGroup",value:'',comb:'text'},{key:"JobStepCont",name:'JobStepCont',value:'',comb:'number'},
						              {key:'JobQuality',name:"Job Quality",value:'',comb:'text'},{key:'ModeNo',name:"Model no",value:'',comb:'text'},{key:'QueueSelect',name:"Queue name",value:'',comb:'text'},
						              {key:'RunTimeLimit',name:"Max run time(minutes)",value:'',comb:'number'}, 
						              {key:"CpuNum",name:"Cpu number",value:"",comb:"number"},
						              {key:"MemoryLimit",name:"Memory limit(M)",value:"",comb:"number"},
						              {key:'SatId',name:"Satellite id",value:'',comb:'text'},{key:'SubFlag',name:"Job submit flag",value:'',comb:'text'} ,
						              {key:'SubTimeParm',name:"submit timer parm",value:'',comb:'number'},{key:'UserName',name:"Run as user",value:''},{key:'InputNo',name:"InputNo",value: '',comb:'number'},
					                  {key:"OutputNo",name:'OutputNo',value:'',comb:'number'},{key:"InputFileItem1",name:"InputFileItem 1",value:"",type:"InputFile"},{key:"InputFileItem2",name:"InputFileItem 2",value:"",type:"InputFile"},
					               	  {key:"InputFileItem3",name:"InputFileItem 3",value:"",type:"InputFile"},{key:"InputFileItem4",name:"InputFileItem 4",value:"",type:"InputFile"},{key:"OutputFileItem1",name:"OutputFileItem 1",value:"",type:"OutputFile"},
					                  {key:"OutputFileItem2",name:"OutputFileItem 2",value:"",type:"OutputFile"},{key:"OutputFileItem3",name:"OutputFileItem 3",value:"",type:"OutputFile"},{key:"OutputFileItem4",name:"OutputFileItem 4",value:"",type:"OutputFile"},
					                  {key:"RunCommand",name:"应用程序参数",value:""},{key:"Description",name:"描述",value:""}
						              
					                  ],
				    		comb:{
				    			
				    			SubTimeParm:[['2','2'],['3','3'],['5','5'],['6','6'],['11','11'],['12','12']],
				    			JobStepCont:[['1','1'],['2','2'],['3','3'],['4','4'],['5','5'],['6','6'],['7','7'],['8','8'],['9','9'],['10','10'],['11','11'],['12','12'],['13','13'],['14','14'],['15','15'],['16','16'],['17','17'],['18','18'],['19','19'],['20','20'],['21','21']],
				    			InputNo:[['1','1'],['2','2'],['3','3'],['4','4'],['5','5'],['6','6'],['7','7'],['8','8'],['9','9'],['10','10'],['11','11'],['12','12'],['13','13'],['14','14'],['15','15'],['16','16'],['17','17'],['18','18'],['19','19'],['20','20'],
				    			         ['21','21'],['22','22'],['23','23'],['24','24'],['25','25'],['26','26'],['27','27'],['28','28'],['29','29'],['30','30']],
				    			OutputNo:[['1','1'],['2','2'],['3','3'],['4','4'],['5','5'],['6','6'],['7','7'],['8','8'],['9','9'],['10','10'],['11','11'],['12','12'],['13','13'],['14','14'],['15','15'],['16','16'],['17','17'],['18','18'],['19','19'],['20','20'],['21','21']],							    		
				    			SubFlag:[['NORMAL','N'],['CANCEL','C']],
				    			SatId:[['FY3A','FY3A'],['FY3B','FY3B'],['FY3C','FY3C'],['FY1D','FY1D'],['NA17','NA17'],['NA18','NA18'],['COMM','COMM']],
				    			ModeNo:[['FY3A FULL ORBIT','0'],['FY3A MERSI GDS','1'],['FY3A VIRRD GDS','2'],['FY3A VIRRN GDS','3'],['FY3A MWRI ARC','4'],['FY3A MWRI CRDA','5'],['FY3A MWRI CRDD','6'],['FY3A IRAS ARC','7'],['FY3A IRAS CRD','8'],['FY3A MWTS ARC','9'],
				    			        ['FY3A MWTS CRD','10'],['FY3A MWHS ARC','11'],['FY3A MWHS CRD','12'],['FY3A SBUS CRD','13'],['FY3A SEM CRD','14'],['FY3A SIM CRD','15'],['FY3A ERM CRD','16'],['FY3A TOU CRD','17'],['FY3B FULL ORBIT','18'],['FY3B MERSI GDS','19'],['FY3B VIRRD GDS','20'],['FY3B VIRRN GDS','21'],
				    			        ['FY3B MWRI ARC','22'],['FY3B MWRI CRDA','23'],['FY3B MWRI CRDD','24'],['FY3B IRAS ARC','25'],['FY3B IRAS CRD','26'],['FY3B MWTS ARC','27'],['FY3B MWTS CRD','28'],['FY3B MWHS ARC','29'],['FY3B MWHS CRD','30'],['FY3B SBUS CRD','31'],['FY3B SEM CRD','32'],['FY3B SIM CRD','33'],
				    			        ['FY3B ERM CRD','34'],['FY3B TOU CRD','35'],['FY3C FULL ORBIT','36'],['FY3C MERSI GDS','37'],['FY3C VIRRD GDS','38'],['FY3C VIRRN GDS','39'],['FY3C MWRI ARC','40'],['FY3C MWRI CRDA','41'],['FY3C MWRI CRDD','42'],['FY3C IRAS ARC','43'],['FY3C IRAS CRD','44'],['FY3C MWTS ARC','45'],
				    			        ['FY3C MWTS CRD','46'],['FY3C MWHS ARC','47'],['FY3C MWHS CRD','48'],['FY3C SBUS CRD','49'],['FY3C SEM CRD','50'],['FY3C SIM CRD','51'],['FY3C ERM CRD','52'],['FY3C TOU CRD','53']],
				    			QueueSelect:[['PGS','PGS'],['PGSSCH','PGSSCH'],['PGSPROD','PGSPROD']] , 
				    			KeyNode:[['true','true'],['false','false']] , 
				    			JobGroup:[['FY4A','FY4A'],['FY3A','FY3A'],['FY3B','FY3B'],['FY3C','FY3C'],['COMM','COMM']],
				    			RunTimeLimit:[['10','10'],['20','20'],['30','30'],['40','40'],['50','50'],['60','60']],
				    			CpuNum:[['2','2'],['4','4'],['8','8'],['10','10'],['20','20'],['30','30']],
				    			MemoryLimit:[['32','32'],['64','64'],['128','128'],['256','256'],['1024','1024'],['2048','2048']],
				    			JobQuality:[['REAL','R'],['TIME','T']]
				    		}
				    }
					