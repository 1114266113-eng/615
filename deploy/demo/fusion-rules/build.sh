#!/usr/bin/env bash
# 构建融合清洗演示规则 jar（每个规则一个 jar，供平台复杂规则执行器加载）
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
  # 拷贝该实现类及其内部类
  local path
  path="$(echo "$impl" | tr '.' '/')"
  mkdir -p "$tmp/$(dirname "$path")"
  cp "$OUT/$path.class" "$tmp/$path.class"
  find "$OUT/$(dirname "$path")" -name "$(basename "$path")\$*.class" -exec cp {} "$tmp/$(dirname "$path")/" \; 2>/dev/null || true
  printf 'implClass=%s\nruleType=demo\n' "$impl" > "$tmp/META-INF/clean-rule.properties"
  (cd "$tmp" && jar cf "../../$DIST/$jar_name" .)
  echo "built $DIST/$jar_name"
}

package_jar "com.hkbdst.rule.dedup.ExactPrimaryKeyDedup" "dedup-exact-primary.jar"
package_jar "com.hkbdst.rule.dedup.FuzzySimilarityDedup" "dedup-fuzzy.jar"
package_jar "com.hkbdst.rule.transform.TimestampNormalizeTransform" "transform-timestamp.jar"
package_jar "com.hkbdst.rule.transform.DateFormatNormalizeTransform" "transform-date-format.jar"
package_jar "com.hkbdst.rule.anomaly.RequiredFieldNullCheck" "anomaly-nullcheck.jar"

ls -la "$DIST"
