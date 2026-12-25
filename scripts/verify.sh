#!/usr/bin/env sh
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
OUT="$ROOT/build/classes"
mkdir -p "$OUT"
find "$ROOT/src/main/java" "$ROOT/src/test/java" -name '*.java' -print > "$ROOT/build/sources.txt"
javac --release 17 -d "$OUT" @"$ROOT/build/sources.txt"
java -cp "$OUT" education.marketplace.service.WeeklyDigestServiceTest
java -cp "$OUT" education.marketplace.MarketplaceDigestApplication demo
