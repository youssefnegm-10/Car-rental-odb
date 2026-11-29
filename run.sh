#!/usr/bin/env bash
# Usage: ./run.sh [gui|demo|test]     (default: gui)
# Needs Java 8+ (JDK). Downloads the ObjectDB + JPA jars into lib/ on first run.
set -e
cd "$(dirname "$0")"
mkdir -p lib out
[ -f lib/objectdb.jar ] || curl -fsSL -o lib/objectdb.jar https://m2.objectdb.com/com/objectdb/objectdb/2.9.6/objectdb-2.9.6.jar
[ -f lib/javax.persistence-api-2.2.jar ] || curl -fsSL -o lib/javax.persistence-api-2.2.jar https://repo1.maven.org/maven2/javax/persistence/javax.persistence-api/2.2/javax.persistence-api-2.2.jar
SEP=":"; case "$(uname -s)" in MINGW*|CYGWIN*|MSYS*) SEP=";";; esac
CP="lib/objectdb.jar${SEP}lib/javax.persistence-api-2.2.jar"
javac -cp "$CP" -d out *.java
case "${1:-gui}" in
  gui)  java -cp "out${SEP}${CP}" CarRentalApp ;;
  demo) java -cp "out${SEP}${CP}" Main ;;
  test) java -cp "out${SEP}${CP}" CrudTest ;;
  *) echo "Usage: ./run.sh [gui|demo|test]"; exit 1 ;;
esac
