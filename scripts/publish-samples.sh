#!/usr/bin/env bash
# Publishes samples/claim-professional.json and samples/claim-institutional.json to
# rcm.claims.inbound via the Kafka broker running in docker-compose. Requires the
# rcmclaim stack to be up (`docker compose up -d`) and `jq` installed.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SAMPLES_DIR="$SCRIPT_DIR/../samples"
TOPIC="${RCM_INBOUND_TOPIC:-rcm.claims.inbound}"

publish() {
    local file="$1"
    local claim_id
    claim_id=$(jq -r '.claimId' "$file")
    echo "Publishing $(basename "$file") as key=$claim_id to topic $TOPIC"
    # MSYS_NO_PATHCONV: no-op outside Git Bash on Windows; stops it rewriting
    # /opt/kafka/... into a Windows path before it reaches the Linux container.
    printf '%s:%s\n' "$claim_id" "$(jq -c . "$file")" | MSYS_NO_PATHCONV=1 docker compose exec -T kafka \
        /opt/kafka/bin/kafka-console-producer.sh \
        --bootstrap-server localhost:9092 \
        --topic "$TOPIC" \
        --property "parse.key=true" \
        --property "key.separator=:"
}

publish "$SAMPLES_DIR/claim-professional.json"
publish "$SAMPLES_DIR/claim-institutional.json"

echo "Done. GET http://localhost:9080/api/claims to see how they were processed."
