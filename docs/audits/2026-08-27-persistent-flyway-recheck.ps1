[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'

function Invoke-ComposeReadOnly {
    param([Parameter(Mandatory)][string]$Sql)

    # Base64 keeps each SELECT intact across PowerShell, Docker, and sh quoting layers.
    $encodedSql = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($Sql))
    $shellCommand = "printf %s $encodedSql | base64 -d | MYSQL_PWD=`$MYSQL_ROOT_PASSWORD mysql --protocol=socket -uroot -N"
    & docker compose exec -T mysql sh -lc $shellCommand
    if ($LASTEXITCODE -ne 0) {
        throw "Read-only Compose MySQL command failed with exit code $LASTEXITCODE."
    }
}

Write-Output 'Compose service state'
& docker compose ps
if ($LASTEXITCODE -ne 0) { throw "docker compose ps failed with exit code $LASTEXITCODE." }

$backendContainer = (& docker compose ps -q backend).Trim()
if ([string]::IsNullOrWhiteSpace($backendContainer)) { throw 'Compose backend container was not found.' }

Write-Output 'Backend image and startup command'
& docker inspect --format '{{.Image}}|{{json .Config.Entrypoint}}|{{json .Config.Cmd}}|{{.State.Health.Status}}' $backendContainer
if ($LASTEXITCODE -ne 0) { throw "docker inspect failed with exit code $LASTEXITCODE." }

$envJson = (& docker inspect --format '{{json .Config.Env}}' $backendContainer).Trim()
if ($LASTEXITCODE -ne 0) { throw "docker inspect environment read failed with exit code $LASTEXITCODE." }
$runtimeEnv = $envJson | ConvertFrom-Json
$runtimeFlyway = @($runtimeEnv | Where-Object { $_ -eq 'FLYWAY_ENABLED=false' })
if ($runtimeFlyway.Count -ne 1) { throw 'Expected normal backend runtime to retain exactly FLYWAY_ENABLED=false.' }
Write-Output 'FLYWAY_ENABLED=false'

Write-Output 'Backend health'
(Invoke-RestMethod -Uri 'http://127.0.0.1:8080/actuator/health' -Method Get | ConvertTo-Json -Compress)

Write-Output 'Flyway history (read-only)'
Invoke-ComposeReadOnly 'SELECT installed_rank, version, description, type, installed_on, success FROM erp.flyway_schema_history ORDER BY installed_rank'

Write-Output 'sales_order_item timestamp columns (read-only)'
Invoke-ComposeReadOnly 'SELECT ORDINAL_POSITION, COLUMN_NAME, IS_NULLABLE, DATA_TYPE, COLUMN_TYPE FROM information_schema.columns WHERE table_schema = ''erp'' AND table_name = ''sales_order_item'' AND COLUMN_NAME IN (''created_at'', ''updated_at'') ORDER BY ORDINAL_POSITION'

Write-Output 'Business row counts (read-only)'
Invoke-ComposeReadOnly 'SELECT ''sales_order'', COUNT(*) FROM erp.sales_order UNION ALL SELECT ''sales_order_item'', COUNT(*) FROM erp.sales_order_item UNION ALL SELECT ''inventory_item'', COUNT(*) FROM erp.inventory_item UNION ALL SELECT ''product_bom'', COUNT(*) FROM erp.product_bom UNION ALL SELECT ''product_bom_item'', COUNT(*) FROM erp.product_bom_item UNION ALL SELECT ''sys_audit_log'', COUNT(*) FROM erp.sys_audit_log UNION ALL SELECT ''sales_order_item_null_timestamps'', COUNT(*) FROM erp.sales_order_item WHERE created_at IS NULL OR updated_at IS NULL'
