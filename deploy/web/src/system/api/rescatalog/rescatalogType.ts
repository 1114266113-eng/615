import request from "@/utils/http";
export function cleanRuleSave(params: any) {
  return request.post({ url: "/data/CleanRuleSave.json", data: params });
}
export function cleanRuleQuery(params: any) {
  return request.post({ url: "/data/CleanRuleQuery.json", data: params });
}
export function cleanRuleSwitch(params: any) {
  return request.post({ url: "/data/CleanRuleSwitch.json", data: params });
}
export function selectNoMetaDataByRescatalogId(params: any) {
  return request.get({
    url: "/data/GridData.json?dataId=Rescatalog.selectNoMetaDataByRescatalogId",
    params,
  });
}
export function selectMetaDataByRescatalogId(params: any) {
  return request.get({
    url: "/data/GridData.json?dataId=Rescatalog.selectMetaDataByRescatalogId",
    params,
  });
}
export function rescatalogFieldQuery(params: any) {
  return request.post({ url: "/data/RescatalogFieldQuery.json", data: params });
}
export function qcRuleQuery(params: any) {
  return request.post({ url: "/json/QcFieldRuleQuery.json", data: params });
}
export function dataOnDemandMeta(params: any) {
  return request.post({ url: "/json/DataOnDemandMeta.json", data: params });
}
export function onDemandSqlQuery(params: any) {
  return request.post({ url: "/data/OnDemandSqlQuery.json", data: params });
}
export function onDemandSqlSave(params: any) {
  return request.post({ url: "/data/OnDemandSqlSave.json", data: params });
}
export function unstructuredSqlGen(params: any) {
  return request.post({ url: "/data/UnstructuredSqlGen.json", data: params });
}
export function unstructuredFileSchema() {
  return request.post({ url: "/data/UnstructuredFileSchema.json" });
}
