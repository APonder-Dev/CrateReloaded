#!/usr/bin/env bash
# Writes the classpath of one server API (and what it depends on) to a file, for api-scan.py.
# Usage: api-classpath.sh <groupId:artifactId:version> <output file>
#   e.g. api-classpath.sh org.spigotmc:spigot-api:1.8.8-R0.1-SNAPSHOT target/api-scan/cp-1.8.8.txt
set -euo pipefail
IFS=: read -r GROUP ARTIFACT VERSION <<< "${1:?groupId:artifactId:version}"
OUT=${2:?output file}
mkdir -p "$(dirname "$OUT")"
OUT=$(cd "$(dirname "$OUT")" && pwd)/$(basename "$OUT")
WORK=$(mktemp -d)
trap 'rm -rf "${WORK:?}"' EXIT
cat > "$WORK/pom.xml" <<POM
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>local.apiscan</groupId>
  <artifactId>api-classpath</artifactId>
  <version>1</version>
  <repositories>
    <repository><id>papermc</id><url>https://repo.papermc.io/repository/maven-public/</url></repository>
    <repository><id>spigotmc</id><url>https://hub.spigotmc.org/nexus/content/repositories/snapshots/</url></repository>
    <repository><id>sonatype</id><url>https://oss.sonatype.org/content/repositories/snapshots/</url></repository>
    <repository><id>minecraft</id><url>https://libraries.minecraft.net/</url></repository>
  </repositories>
  <dependencies>
    <dependency><groupId>$GROUP</groupId><artifactId>$ARTIFACT</artifactId><version>$VERSION</version></dependency>
  </dependencies>
</project>
POM
mvn -B -q -f "$WORK/pom.xml" dependency:build-classpath -Dmdep.outputFile="$OUT"
echo "$1 -> $OUT"
