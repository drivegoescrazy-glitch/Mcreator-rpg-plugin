#!/usr/bin/env bash
# Builds the distributable MCreator plugin zip (dist/rpg-stats-plugin-<version>.zip).
#
# Requirements:
#   - An MCreator 2026.3 installation directory (contains jdk/, lib/ and plugins/).
#     Set MCREATOR_HOME to its path, or extract the MCreator release next to this project.
#   - Java 21 is used as --release target so the plugin runs on the Java 21+ runtime bundled with MCreator 2026.3.
#
# Steps:
#   1. Compile plugin/src/main/java against MCreator's libraries.
#   2. Stage plugin.json, lang/, procedures/, the NeoForge 1.21.1 generator.yaml, procedure templates and
#      static templates from plugin/src/main/resources.
#   3. Convert the Java sources of the generated-mod runtime (runtime/src/main/java/__PACKAGE__/rpgstats/*.java)
#      into FreeMarker templates (package ${package}.rpgstats;).
#   4. Package everything into a zip that MCreator loads as a plugin.

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

MC_DIR="${MCREATOR_HOME:-/tmp/mcreator-app/MCreator20263}"
JAVAC="$MC_DIR/jdk/bin/javac"
JAR="$MC_DIR/jdk/bin/jar"
if [ ! -x "$JAVAC" ]; then
	echo "ERROR: MCreator installation not found at $MC_DIR (set MCREATOR_HOME)." >&2
	exit 1
fi

VERSION="$(python3 -c 'import json;print(json.load(open("plugin/plugin.json"))["info"]["version"])')"
BUILD="$ROOT/build/plugin"
STAGE="$BUILD/stage"
CLASSES="$BUILD/classes"
DIST="$ROOT/dist"
OUT="$DIST/rpg-stats-plugin-$VERSION.zip"

rm -rf "$BUILD"
mkdir -p "$CLASSES" "$STAGE" "$DIST"

echo "[1/4] Compiling plugin sources (version $VERSION)"
find plugin/src/main/java -name '*.java' -print0 | xargs -0 "$JAVAC" --release 21 -encoding UTF-8 \
	-cp "$MC_DIR/lib/*" -d "$CLASSES"

echo "[2/4] Staging resources"
cp plugin/plugin.json "$STAGE/plugin.json"
cp -r "$CLASSES"/. "$STAGE/"
mkdir -p "$STAGE/lang" "$STAGE/procedures" "$STAGE/neoforge-1.21.1/templates/rpgstats" \
	"$STAGE/neoforge-1.21.1/procedures"
cp plugin/src/main/resources/lang/texts.properties "$STAGE/lang/texts.properties"
cp plugin/src/main/resources/procedures/*.json "$STAGE/procedures/"
cp plugin/src/main/resources/neoforge-1.21.1/generator.yaml "$STAGE/neoforge-1.21.1/generator.yaml"
cp plugin/src/main/resources/neoforge-1.21.1/procedures/*.java.ftl "$STAGE/neoforge-1.21.1/procedures/"
cp plugin/src/main/resources/neoforge-1.21.1/templates/rpgstats/rpgstats_data.java.ftl \
	"$STAGE/neoforge-1.21.1/templates/rpgstats/rpgstats_data.java.ftl"
mkdir -p "$STAGE/designer"
cp "$ROOT/designer/weapon-designer.html" "$STAGE/designer/weapon-designer.html"
cp "$ROOT/designer/weapon-designer.html" "$DIST/rpg-weapon-designer.html"

echo "[3/4] Converting runtime sources to templates"
for source in runtime/src/main/java/__PACKAGE__/rpgstats/*.java; do
	name="$(basename "$source" .java)"
	if [ "$name" = "RpgStatsData" ]; then
		continue
	fi
	if grep -q '\${' "$source"; then
		echo "ERROR: $source contains a \${ sequence that would be interpreted by FreeMarker." >&2
		exit 1
	fi
	sed 's/^package __PACKAGE__\.rpgstats;$/package ${package}.rpgstats;/' "$source" \
		> "$STAGE/neoforge-1.21.1/templates/rpgstats/$name.java.ftl"
	if ! grep -q '^package \${package}\.rpgstats;$' "$STAGE/neoforge-1.21.1/templates/rpgstats/$name.java.ftl"; then
		echo "ERROR: failed to convert package declaration of $source" >&2
		exit 1
	fi
done

echo "[4/4] Packaging $OUT"
rm -f "$OUT"
"$JAR" --create --file "$OUT" -C "$STAGE" .

echo "Built $OUT"
ls -l "$OUT"
