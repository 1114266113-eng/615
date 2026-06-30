package com.sunsheen.hearken.bdst.external.api;

import java.util.*;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.sunsheen.jfids.system.bizass.core.ABaseComponent;
import com.sunsheen.jfids.system.bizass.port.IDataPort;
import com.sunsheen.hearken.dev.api.context.ServiceContexts;
import com.sunsheen.hearken.dev.dao.jform.entity.DataSourceType;
import com.sunsheen.jfids.system.bizass.annotation.*;

/**
 * 中医辨证论治组件
 * 参考 Neo4jQueryDataByRescatalogIdComponent 的 neo4j 执行方式
 * 实现 tcm_service.py 的多症状辨证论治功能
 */
@Service("TCMDiagnosisComponent")
@BixComponentPackage(dirname = "hkbdst/tcm", type = "SYSTEM")
public class TCMDiagnosisComponent extends ABaseComponent {

    private static final Logger logger = LoggerFactory.getLogger(TCMDiagnosisComponent.class);

    @Autowired
    @Qualifier("QueryDataForListComponent")
    IDataPort queryDataForList;

    // neo4j 连接ID缓存
    private static String neo4jConnId = null;

    @Override
    @WebRemote
    @Component(name = "TCMDiagnosisComponent", memo = "中医辨证论治组件", type = "data")
    @Params({
        @ParamItem(type = "String", name = "rescatalog_id", comment = "资料集ID，用于获取Neo4j连接配置"),
        @ParamItem(type = "java.util.List", name = "symptom_list", comment = "症状列表"),
        @ParamItem(type = "Integer", name = "max_prescriptions_per_therapy", comment = "每个治法最大方剂数，默认为3")
    })
    @Returns({
        @ReturnItem(type = "java.util.Map", name = "result", comment = "辨证论治结果")
    })
    public Object run(Map param) {
        String rescatalog_id = (String) param.get("rescatalog_id");
        List<String> symptomList = (List<String>) param.get("symptom_list");
        Integer maxPrescriptions = param.get("max_prescriptions_per_therapy") != null
            ? Integer.valueOf(param.get("max_prescriptions_per_therapy").toString())
            : 3;

        if (symptomList == null || symptomList.isEmpty()) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "症状列表不能为空");
            error.put("symptoms", symptomList);
            return error;
        }

        if (rescatalog_id == null || rescatalog_id.isEmpty()) {
            throw new RuntimeException("参数rescatalog_id必传");
        }

        // 初始化 neo4j 数据源
        initNeo4jDataSource(param);

        // 执行辨证论治
        return diagnose(param, symptomList, maxPrescriptions);
    }

    /**
     * 初始化 Neo4j 数据源连接
     * 参考 Neo4jQueryDataByRescatalogIdComponent 的实现方式
     */
    private void initNeo4jDataSource(Map param) {
        String rescatalog_id = (String) param.get("rescatalog_id");

        if (neo4jConnId == null || !neo4jConnId.equals(rescatalog_id)) {
            // 查询连接配置
            Map pa = new HashMap<>();
            pa.put("rescatalog_id", rescatalog_id);
            pa.put("dataId", "RescatalogMsg.select00");
            List<Map<String, Object>> list = (List<Map<String, Object>>) queryDataForList.run(pa);
            if (list == null || list.isEmpty()) {
                throw new RuntimeException("未找到Neo4j连接配置，rescatalog_id=" + rescatalog_id);
            }
            String connect_id = list.get(0).get("connect_id").toString();
            if (!ServiceContexts.getDataSourceAdapter(DataSourceType.NEO4J).containDataSource(connect_id)) {
                ServiceContexts.getDataSourceAdapter(DataSourceType.NEO4J).addDataSource(connect_id, list.get(0));
            }
            neo4jConnId = connect_id;
        }
        param.put("system_persistenceUnit", neo4jConnId);
    }

    /**
     * 根据多个症状进行辨证论治
     */
    private Map<String, Object> diagnose(Map param, List<String> normalizedSymptoms, int maxPrescriptions) {
        // 方案1：查找同时包含所有症状的单个证型
        Map queryParam = new HashMap<>(param);
        queryParam.put("symptom_list", normalizedSymptoms);
        queryParam.put("dataId", "TCMDiagnosis.findInstancesContainingAllSymptoms");
        List<Map<String, Object>> exactMatches = (List<Map<String, Object>>) queryDataForList.run(queryParam);

        List<String> instanceNames = exactMatches.stream()
            .map(r -> (String) r.get("instance_name"))
            .filter(Objects::nonNull)
            .collect(Collectors.toList());

        if (!instanceNames.isEmpty()) {
            // 找到完全匹配的单个证型
            return buildTreeForInstance(param, instanceNames.get(0), normalizedSymptoms, maxPrescriptions);
        }

        // 方案2：多证型组合
        return findInstanceCombination(param, normalizedSymptoms, maxPrescriptions);
    }

    /**
     * 为单个证型实例构建树形结构（完全匹配时使用）
     */
    private Map<String, Object> buildTreeForInstance(Map param, String instanceName,
            List<String> symptomNames, int maxPrescriptions) {
        Map queryParam = new HashMap<>(param);
        queryParam.put("instance_name", instanceName);
        queryParam.put("dataId", "TCMDiagnosis.buildTreeForInstance");
        List<Map<String, Object>> records = (List<Map<String, Object>>) queryDataForList.run(queryParam);

        Map<String, Object> result = new HashMap<>();
        result.put("原始症状", symptomNames.size() > 1 ? symptomNames : symptomNames.get(0));
        result.put("匹配方式", "单个证型");
        result.put("逻辑关系分支", buildLogicBranches(records, maxPrescriptions));

        return result;
    }

    /**
     * 多证型组合：找到所有候选证型，排除被其他证型完全覆盖的
     */
    private Map<String, Object> findInstanceCombination(Map param, List<String> symptomNames, int maxPrescriptions) {
        // 第一步：为每个症状找到可能的证型（包括逻辑关系关联的）
        Map<String, List<String>> symptomToInstances = new LinkedHashMap<>();
        for (String symptom : symptomNames) {
            Map queryParam = new HashMap<>(param);
            queryParam.put("symptom_name", symptom);
            queryParam.put("dataId", "TCMDiagnosis.getInstancesBySymptomWithLogic");
            List<Map<String, Object>> result = (List<Map<String, Object>>) queryDataForList.run(queryParam);
            List<String> instances = result.stream()
                .map(r -> (String) r.get("instance_name"))
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
            if (!instances.isEmpty()) {
                symptomToInstances.put(symptom, instances);
            }
        }

        if (symptomToInstances.isEmpty()) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "未找到任何症状对应的证型");
            error.put("symptoms", symptomNames);
            error.put("原始症状", symptomNames);
            error.put("逻辑关系分支", new ArrayList<>());
            return error;
        }

        // 第二步：构建每个证型包含的症状列表
        Map<String, Set<String>> instanceToSymptoms = new HashMap<>();
        for (Map.Entry<String, List<String>> entry : symptomToInstances.entrySet()) {
            String symptom = entry.getKey();
            for (String inst : entry.getValue()) {
                instanceToSymptoms.computeIfAbsent(inst, k -> new HashSet<>()).add(symptom);
            }
        }

        // 第三步：过滤 - 只保留不被其他证型完全覆盖的证型（按包含症状数量降序）
        List<Map.Entry<String, Set<String>>> instanceList = new ArrayList<>(instanceToSymptoms.entrySet());
        instanceList.sort((a, b) -> Integer.compare(b.getValue().size(), a.getValue().size()));

        List<Map.Entry<String, Set<String>>> filteredInstances = new ArrayList<>();
        Set<String> coveredSymptomsGlobal = new HashSet<>();

        for (Map.Entry<String, Set<String>> entry : instanceList) {
            Set<String> symptomsSet = entry.getValue();
            if (coveredSymptomsGlobal.containsAll(symptomsSet)) {
                continue;
            }
            filteredInstances.add(entry);
            coveredSymptomsGlobal.addAll(symptomsSet);
        }

        if (filteredInstances.isEmpty()) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "未找到任何有效证型");
            error.put("symptoms", symptomNames);
            error.put("原始症状", symptomNames);
            error.put("逻辑关系分支", new ArrayList<>());
            return error;
        }

        // 第四步：获取每个证型的详细信息
        Set<String> remainingSymptoms = new HashSet<>(symptomNames);
        remainingSymptoms.removeAll(coveredSymptomsGlobal);

        List<Map<String, Object>> combinationList = new ArrayList<>();
        for (Map.Entry<String, Set<String>> entry : filteredInstances) {
            String inst = entry.getKey();
            Map<String, Object> detail = getInstanceBasicInfo(param, inst);
            Map<String, Object> fullDetail = getInstanceFullDetail(param, inst, maxPrescriptions);
            detail.putAll(fullDetail);

            Map<String, Object> item = new HashMap<>();
            item.put("证型实例", detail.getOrDefault("证型实例", inst));
            item.put("解释症状", new ArrayList<>(entry.getValue()));
            item.put("病机", detail.get("病机"));
            item.put("病机分析", detail.getOrDefault("病机分析", new HashMap<>()));
            item.put("治法列表", detail.getOrDefault("治法列表", new ArrayList<>()));
            combinationList.add(item);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("原始症状", symptomNames);
        result.put("匹配方式", "多证型组合");
        result.put("证型组合", combinationList);

        Map<String, Object> combinationInfo = new HashMap<>();
        combinationInfo.put("总证型数", combinationList.size());
        combinationInfo.put("总症状数", symptomNames.size());
        combinationInfo.put("覆盖症状数", coveredSymptomsGlobal.size());
        combinationInfo.put("覆盖情况", remainingSymptoms.isEmpty() ? "所有症状均被覆盖" : "部分症状被覆盖");
        result.put("组合说明", combinationInfo);

        if (!remainingSymptoms.isEmpty()) {
            result.put("未匹配症状", new ArrayList<>(remainingSymptoms));
            result.put("建议", "以下症状未能匹配到任何证型，请确认症状名称是否正确");
        }

        return result;
    }

    /**
     * 获取证型实例的基本信息（不含治法方剂）
     */
    private Map<String, Object> getInstanceBasicInfo(Map param, String instanceName) {
        Map queryParam = new HashMap<>(param);
        queryParam.put("instance_name", instanceName);
        queryParam.put("dataId", "TCMDiagnosis.getInstanceBasicInfo");
        List<Map<String, Object>> records = (List<Map<String, Object>>) queryDataForList.run(queryParam);

        if (records == null || records.isEmpty()) {
            return new HashMap<>();
        }

        Map<String, Object> result = new HashMap<>();
        result.put("证型实例", records.get(0).get("证型实例"));
        result.put("症状列表", records.get(0).get("症状列表"));
        result.put("病机", records.get(0).get("病机"));

        Map<String, List<String>> analysisObj = new HashMap<>();
        for (Map<String, Object> record : records) {
            String analysisType = (String) record.get("分析类型");
            String analysisName = (String) record.get("分析名称");
            if (analysisName != null && analysisType != null) {
                analysisObj.computeIfAbsent(analysisType, k -> new ArrayList<>()).add(analysisName);
            }
        }
        result.put("病机分析", analysisObj);
        return result;
    }

    /**
     * 获取证型实例的完整信息，每个治法限制方剂数量
     */
    private Map<String, Object> getInstanceFullDetail(Map param, String instanceName, int maxPrescriptions) {
        Map queryParam = new HashMap<>(param);
        queryParam.put("instance_name", instanceName);
        queryParam.put("dataId", "TCMDiagnosis.getInstanceFullDetail");
        List<Map<String, Object>> records = (List<Map<String, Object>>) queryDataForList.run(queryParam);

        Map<String, Map<String, Object>> therapyMap = new LinkedHashMap<>();

        for (Map<String, Object> record : records) {
            String therapyName = (String) record.get("治法");
            String prescriptionName = (String) record.get("方剂");
            String medicineName = (String) record.get("药物");

            if (therapyName == null) continue;

            therapyMap.computeIfAbsent(therapyName, k -> {
                Map<String, Object> t = new HashMap<>();
                t.put("治法", therapyName);
                t.put("方剂列表", new ArrayList<Map<String, Object>>());
                return t;
            });

            if (prescriptionName == null) continue;

            Map<String, Object> therapy = therapyMap.get(therapyName);
            List<Map<String, Object>> prescriptionList = (List<Map<String, Object>>) therapy.get("方剂列表");

            // 查找是否已有该方剂
            Map<String, Object> existingPrescription = null;
            for (Map<String, Object> p : prescriptionList) {
                if (prescriptionName.equals(p.get("方剂"))) {
                    existingPrescription = p;
                    break;
                }
            }

            if (existingPrescription != null) {
                List<String> medicineList = (List<String>) existingPrescription.get("药物列表");
                if (medicineName != null && !medicineList.contains(medicineName)) {
                    medicineList.add(medicineName);
                }
            } else {
                // 检查是否达到数量限制
                if (prescriptionList.size() >= maxPrescriptions) {
                    continue;
                }
                Map<String, Object> prescriptionObj = new HashMap<>();
                prescriptionObj.put("方剂", prescriptionName);
                List<String> medicineList = new ArrayList<>();
                if (medicineName != null) {
                    medicineList.add(medicineName);
                }
                prescriptionObj.put("药物列表", medicineList);
                prescriptionList.add(prescriptionObj);
            }
        }

        // 添加提示信息
        for (Map<String, Object> therapy : therapyMap.values()) {
            List<Map<String, Object>> prescriptionList = (List<Map<String, Object>>) therapy.get("方剂列表");
            if (prescriptionList.size() == maxPrescriptions) {
                therapy.put("提示", "该治法下还有其他方剂，仅显示前" + maxPrescriptions + "个");
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("治法列表", new ArrayList<>(therapyMap.values()));
        return result;
    }

    /**
     * 构建逻辑关系分支列表
     */
    private List<Map<String, Object>> buildLogicBranches(List<Map<String, Object>> records, int maxPrescriptions) {
        Map<String, List<String>> analysisObj = new HashMap<>();
        Map<String, Map<String, Object>> therapyMap = new LinkedHashMap<>();

        for (Map<String, Object> record : records) {
            String analysisType = (String) record.get("分析类型");
            String analysisName = (String) record.get("分析名称");
            if (analysisName != null && analysisType != null) {
                analysisObj.computeIfAbsent(analysisType, k -> new ArrayList<>()).add(analysisName);
            }

            String therapyName = (String) record.get("治法");
            String prescriptionName = (String) record.get("方剂");
            String medicineName = (String) record.get("药物");

            if (therapyName == null) continue;

            therapyMap.computeIfAbsent(therapyName, k -> {
                Map<String, Object> t = new HashMap<>();
                t.put("治法", therapyName);
                t.put("方剂列表", new ArrayList<Map<String, Object>>());
                return t;
            });

            if (prescriptionName == null) continue;

            Map<String, Object> therapy = therapyMap.get(therapyName);
            List<Map<String, Object>> prescriptionList = (List<Map<String, Object>>) therapy.get("方剂列表");

            if (prescriptionList.size() >= maxPrescriptions) continue;

            Map<String, Object> existingPrescription = null;
            for (Map<String, Object> p : prescriptionList) {
                if (prescriptionName.equals(p.get("方剂"))) {
                    existingPrescription = p;
                    break;
                }
            }

            if (existingPrescription != null) {
                List<String> medicineList = (List<String>) existingPrescription.get("药物列表");
                if (medicineName != null && !medicineList.contains(medicineName)) {
                    medicineList.add(medicineName);
                }
            } else {
                Map<String, Object> prescriptionObj = new HashMap<>();
                prescriptionObj.put("方剂", prescriptionName);
                List<String> medicineList = new ArrayList<>();
                if (medicineName != null) {
                    medicineList.add(medicineName);
                }
                prescriptionObj.put("药物列表", medicineList);
                prescriptionList.add(prescriptionObj);
            }
        }

        String instanceName = records.isEmpty() ? "" : (String) records.get(0).get("证型实例");
        String pathogenesis = records.isEmpty() ? null : (String) records.get(0).get("病机");

        Map<String, Object> instanceObj = new HashMap<>();
        instanceObj.put("证型实例", instanceName);
        instanceObj.put("病机", pathogenesis);
        instanceObj.put("病机分析", analysisObj);
        instanceObj.put("治法列表", new ArrayList<>(therapyMap.values()));

        // 添加提示信息
        for (Map<String, Object> therapy : (List<Map<String, Object>>) instanceObj.get("治法列表")) {
            List<Map<String, Object>> prescriptionList = (List<Map<String, Object>>) therapy.get("方剂列表");
            if (prescriptionList.size() == maxPrescriptions) {
                therapy.put("提示", "该治法下还有其他方剂，仅显示前" + maxPrescriptions + "个");
            }
        }

        if (((List<Map<String, Object>>) instanceObj.get("治法列表")).isEmpty()) {
            instanceObj.remove("治法列表");
        }

        Map<String, Object> branch = new HashMap<>();
        branch.put("复合症状", "症状综合辨证");
        List<Map<String, Object>> instanceList = new ArrayList<>();
        instanceList.add(instanceObj);
        branch.put("证型实例列表", instanceList);

        List<Map<String, Object>> branches = new ArrayList<>();
        branches.add(branch);
        return branches;
    }
}
