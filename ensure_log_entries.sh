#!/usr/bin/env bash
set -euo pipefail

DB_URL=${1:-${DATABASE_URL:-postgresql://cloudinfra:cloudinfra@localhost:5432/cloudinfra}}
TARGET=${TARGET_LOG_COUNT:-10000}

if ! command -v psql >/dev/null 2>&1; then
  echo "psql command not found. Install PostgreSQL client tools and retry." >&2
  exit 1
fi

COUNT_OUTPUT=$(psql "$DB_URL" -t -A -c "SELECT COUNT(*) FROM log_entries;" 2>/dev/null || true)
if [[ -z "$COUNT_OUTPUT" ]]; then
  echo "Unable to query log_entries table. Ensure the backend has run at least once to initialize the schema." >&2
  exit 1
fi

CURRENT_COUNT=${COUNT_OUTPUT:-0}
if [[ "$CURRENT_COUNT" =~ ^[0-9]+$ ]]; then
  :
else
  echo "Unexpected response when counting log entries: $COUNT_OUTPUT" >&2
  exit 1
fi

echo "Current log entry count: $CURRENT_COUNT"
if (( CURRENT_COUNT >= TARGET )); then
  echo "Dataset already has >= $TARGET entries. No action required."
  exit 0
fi

MISSING=$(( TARGET - CURRENT_COUNT ))
echo "Generating $MISSING synthetic log entries to reach $TARGET..."

psql "$DB_URL" <<SQL
CREATE EXTENSION IF NOT EXISTS pgcrypto;
WITH generated AS (
    SELECT
        gen_random_uuid() AS id,
        concat('scripted-', gen_random_uuid()) AS log_id,
        (now() - interval '24 hours') + (random() * interval '24 hours') AS event_timestamp,
        (ARRAY['billing-api','inventory-service','compliance-engine','edge-gateway','reporting-job'])[1 + floor(random()*5)::int] AS service_name,
        (ARRAY['prod','stage'])[1 + floor(random()*2)::int] AS environment,
        (ARRAY['us-east-1','us-west-2','eu-central-1'])[1 + floor(random()*3)::int] AS region,
        (ARRAY['LOW','MEDIUM','HIGH','CRITICAL'])[1 + floor(random()*4)::int] AS severity,
        (ARRAY['COMPLIANT','WARNING','VIOLATION'])[1 + floor(random()*3)::int] AS compliance_status,
        random() AS r_latency,
        random() AS r_throughput,
        random() AS r_cpu,
        random() AS r_mem
    FROM generate_series(1, $MISSING)
), metrics AS (
    SELECT
        id,
        log_id,
        event_timestamp,
        now() AS ingested_at,
        service_name,
        environment,
        region,
        severity,
        compliance_status,
        CASE severity
            WHEN 'CRITICAL' THEN 800 + r_latency * 700
            WHEN 'HIGH' THEN 500 + r_latency * 300
            WHEN 'MEDIUM' THEN 200 + r_latency * 300
            ELSE 50 + r_latency * 150
        END AS latency_ms,
        50 + r_throughput * 450 AS throughput_rps,
        40 + r_cpu * 55 AS cpu_utilization,
        40 + r_mem * 55 AS memory_utilization,
        CASE WHEN severity IN ('HIGH','CRITICAL') THEN 0.02 + random() * 0.08 ELSE random() * 0.05 END AS error_rate
    FROM generated
), final_rows AS (
    SELECT
        id,
        log_id,
        event_timestamp,
        ingested_at,
        service_name,
        environment,
        region,
        CASE WHEN error_rate > 0.05 THEN 'ERROR' ELSE 'SUCCESS' END AS status,
        severity,
        latency_ms,
        throughput_rps,
        cpu_utilization,
        memory_utilization,
        error_rate,
        compliance_status,
        'CTRL-' || (100 + floor(random()*50)::int) AS compliance_control,
        CASE WHEN compliance_status = 'VIOLATION'
             THEN 'Control drift detected by ensure script'
             ELSE 'Compliant sample record'
        END AS compliance_details,
        CASE WHEN compliance_status = 'VIOLATION'
             THEN 'Apply remediation playbook'
             ELSE 'Monitor via dashboard'
        END AS remediation_action,
        'synthetic' AS category,
        'res-' || (1000 + floor(random()*9000)::int) AS resource_id,
        'platform-observability' AS owner,
        'seed-script' AS source,
        '{}'::text AS raw_payload,
        CASE
            WHEN severity IN ('HIGH','CRITICAL')
              OR latency_ms > 500
              OR compliance_status = 'VIOLATION'
              OR error_rate > 0.05
            THEN true ELSE false
        END AS flagged
    FROM metrics
)
INSERT INTO log_entries (
    id, log_id, event_timestamp, ingested_at, service_name, environment, region,
    status, severity, latency_ms, throughput_rps, cpu_utilization, memory_utilization,
    error_rate, compliance_status, compliance_control, compliance_details,
    remediation_action, category, resource_id, owner, source, raw_payload, flagged
)
SELECT
    id, log_id, event_timestamp, ingested_at, service_name, environment, region,
    status, severity, latency_ms, throughput_rps, cpu_utilization, memory_utilization,
    error_rate, compliance_status, compliance_control, compliance_details,
    remediation_action, category, resource_id, owner, source, raw_payload, flagged
FROM final_rows;
SQL

UPDATED_COUNT=$(psql "$DB_URL" -t -A -c "SELECT COUNT(*) FROM log_entries;" )
echo "Log entry count after script: $UPDATED_COUNT"
