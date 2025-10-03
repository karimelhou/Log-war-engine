#!/bin/sh
set -euo pipefail
: "${DATASET:=/data/logs_S.csv}"
: "${QUERIES:=/queries/suite_public.json}"
: "${RUNS:=5}"
INDEX_DIR=/tmp/index
OUT_DIR=/out
mkdir -p "${OUT_DIR}"
LOG_FILE=${OUT_DIR}/run_log.txt
LAT_FILE=${OUT_DIR}/latencies.csv
SUMMARY_FILE=${OUT_DIR}/summary.json
: >"${LOG_FILE}"
: >"${LAT_FILE}"
TMP_QUERIES=/tmp/queries_list.jsonl

log() {
  echo "[$(date -Iseconds)] $*" | tee -a "${LOG_FILE}" >&2
}

measure_build() {
  log "Building index from ${DATASET}"
  START=$(date +%s%3N)
  if ! /usr/bin/time -f "%e %M" -o /tmp/build_metrics \
    java -jar /app/engine.jar build --data "${DATASET}" --index "${INDEX_DIR}" >>"${LOG_FILE}" 2>&1; then
    log "Build failed"
    exit 1
  fi
  END=$(date +%s%3N)
  BUILD_MS=$((END - START))
  RSS_KB=$(cut -d' ' -f2 /tmp/build_metrics)
  RSS_MB=$((RSS_KB / 1024))
  echo "BUILD_MS=${BUILD_MS}" >>"${LOG_FILE}"
  echo "RSS_MB=${RSS_MB}" >>"${LOG_FILE}"
  echo "${BUILD_MS},${RSS_MB}" > /tmp/build_summary
}

run_queries() {
  log "Running query suite ${QUERIES} for ${RUNS} runs"
  echo "run,type,index,latency_ms" >"${LAT_FILE}"
  jq -c '.[]' "${QUERIES}" >"${TMP_QUERIES}"
  RUN=1
  while [ ${RUN} -le ${RUNS} ]; do
    log "Run ${RUN}"
    IDX=0
    while IFS= read -r line; do
      [ -z "${line}" ] && continue
      TYPE=$(echo "${line}" | jq -r '.type')
      T1=$(echo "${line}" | jq -r '.t1')
      T2=$(echo "${line}" | jq -r '.t2')
      START=$(date +%s%3N)
      case "${TYPE}" in
        q1)
          java -jar /app/engine.jar q1 --index "${INDEX_DIR}" --t1 "${T1}" --t2 "${T2}" >/dev/null
          ;;
        q2)
          K=$(echo "${line}" | jq -r '.k')
          java -jar /app/engine.jar q2 --index "${INDEX_DIR}" --t1 "${T1}" --t2 "${T2}" --k "${K}" >/dev/null
          ;;
        q3)
          USER=$(echo "${line}" | jq -r '.user')
          ACTION=$(echo "${line}" | jq -r '.action')
          java -jar /app/engine.jar q3 --index "${INDEX_DIR}" --t1 "${T1}" --t2 "${T2}" --user "${USER}" --action "${ACTION}" >/dev/null
          ;;
        *)
          log "Unknown query type ${TYPE}"
          exit 1
          ;;
      esac
      END=$(date +%s%3N)
      LAT=$((END - START))
      echo "${RUN},${TYPE},${IDX},${LAT}" >>"${LAT_FILE}"
      IDX=$((IDX + 1))
    done <"${TMP_QUERIES}"
    RUN=$((RUN + 1))
  done
}

summarize() {
  python3 - "$LAT_FILE" /tmp/build_summary "$SUMMARY_FILE" <<'PY'
import csv
import json
import sys

def percentile(values, p):
    if not values:
        return 0.0
    values = sorted(values)
    k = (len(values) - 1) * p
    f = int(k)
    c = min(f + 1, len(values) - 1)
    if f == c:
        return float(values[f])
    d0 = values[f] * (c - k)
    d1 = values[c] * (k - f)
    return float(d0 + d1)

lat_file, build_summary, summary_file = sys.argv[1:4]
by_type = {}
with open(lat_file, newline='') as f:
    reader = csv.DictReader(f)
    for row in reader:
        typ = row['type']
        lat = float(row['latency_ms'])
        by_type.setdefault(typ, []).append(lat)
with open(build_summary) as f:
    build_ms, rss_mb = f.read().strip().split(',')
summary = {
    'build_ms': int(build_ms),
    'rss_mb': int(rss_mb),
}
for typ, values in by_type.items():
    summary[typ.upper()] = {
        'p50_ms': round(percentile(values, 0.5), 3),
        'p95_ms': round(percentile(values, 0.95), 3)
    }
with open(summary_file, 'w') as f:
    json.dump(summary, f)
PY
}

measure_build
run_queries
summarize
log "Done"
