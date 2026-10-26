# Publishes samples/claim-professional.json and samples/claim-institutional.json to
# rcm.claims.inbound via the Kafka broker running in docker-compose. Requires the
# rcmclaim stack to be up (docker compose up -d).
$ErrorActionPreference = "Stop"

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$SamplesDir = Join-Path $ScriptDir "..\samples"
$Topic = if ($env:RCM_INBOUND_TOPIC) { $env:RCM_INBOUND_TOPIC } else { "rcm.claims.inbound" }

function Publish-Claim {
    param([string]$FilePath)

    $json = Get-Content $FilePath -Raw | ConvertFrom-Json
    $claimId = $json.claimId
    $compact = ($json | ConvertTo-Json -Compress -Depth 20)

    Write-Output "Publishing $(Split-Path -Leaf $FilePath) as key=$claimId to topic $Topic"
    $line = "${claimId}:${compact}"

    $line | docker compose exec -T kafka `
        /opt/kafka/bin/kafka-console-producer.sh `
        --bootstrap-server localhost:9092 `
        --topic $Topic `
        --property "parse.key=true" `
        --property "key.separator=:"
}

Publish-Claim (Join-Path $SamplesDir "claim-professional.json")
Publish-Claim (Join-Path $SamplesDir "claim-institutional.json")

Write-Output "Done. GET http://localhost:9080/api/claims to see how they were processed."
