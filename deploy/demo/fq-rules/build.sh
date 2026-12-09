#!/usr/bin/env bash
# 构建飞控研制质量分析页面复杂规则 jar（每个规则一个 jar，供平台复杂规则执行器加载）
set -e
cd "$(dirname "$0")"

SERVICE_CLASSES="../../service/target/classes"
OUT=build/classes
DIST=dist

rm -rf "$OUT" "$DIST"
mkdir -p "$OUT" "$DIST"

javac -encoding UTF-8 -cp "$SERVICE_CLASSES" -d "$OUT" $(find src -name '*.java')

package_jar() {
  local impl="$1"        # 实现类全名
  local jar_name="$2"    # 产物 jar 名
  local tmp="build/tmp-jar"
  rm -rf "$tmp"
  mkdir -p "$tmp/META-INF"
  local path
  path="$(echo "$impl" | tr '.' '/')"
  mkdir -p "$tmp/$(dirname "$path")"
  cp "$OUT/$path.class" "$tmp/$path.class"
  find "$OUT/$(dirname "$path")" -name "$(basename "$path")\$*.class" -exec cp {} "$tmp/$(dirname "$path")/" \; 2>/dev/null || true
  # 公共取值工具类随每个规则 jar 一起打包（规则之间不共享类加载器）
  cp "$OUT/com/hkbdst/rule/fq/FqRuleSupport.class" "$tmp/com/hkbdst/rule/fq/FqRuleSupport.class"
  printf 'implClass=%s\nruleType=fq\n' "$impl" > "$tmp/META-INF/clean-rule.properties"
  (cd "$tmp" && jar cf "../../$DIST/$jar_name" .)
  echo "built $DIST/$jar_name"
}

package_jar "com.hkbdst.rule.fq.FqKpiOverviewRule" "fq-kpi-overview.jar"
package_jar "com.hkbdst.rule.fq.FqProjectUnitCompareRule" "fq-project-unit-compare.jar"
package_jar "com.hkbdst.rule.fq.FqCleanAnomalyDistRule" "fq-clean-anomaly-dist.jar"
package_jar "com.hkbdst.rule.fq.FqMonthlyTrendAdviceRule" "fq-monthly-trend-advice.jar"

ls -la "$DIST"
