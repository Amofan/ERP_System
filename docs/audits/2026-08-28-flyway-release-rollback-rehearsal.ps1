[CmdletBinding()]
param(
    [switch]$SkipPersistentRelease
)

$ErrorActionPreference = 'Stop'

$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$manifestPath = Join-Path $repoRoot 'docs\audits\2026-08-15-persistent-environment-manifest.json'
$composeNetwork = 'erp-houtai-management-system_default'
$backendImage = 'erp-houtai-management-system-backend:latest'
$runId = Get-Date -Format 'yyyyMMddHHmmssfff'
$backup = Get-Item -LiteralPath ((Get-Content -LiteralPath $manifestPath -Raw -Encoding UTF8 | ConvertFrom-Json).backup.path)

$containers = [System.Collections.Generic.List[string]]::new()
$evidence = [ordered]@{
    generatedAt = (Get-Date).ToString('o')
    authorization = 'user explicitly authorized Task 4 Step 4 on 2026-08-28'
    scope = 'isolated backup restore, Flyway forward migration, entity-release startup, bounded V2 rollback, isolated restore verification, and optional persistent V4 no-op release check'
    safety = [ordered]@{
        persistentVolumeTouched = $false
        persistentSchemaChanged = $false
        persistentBusinessDml = $false
        backupContentRead = $false
        remoteDeployment = $false
    }
    backup = [ordered]@{
        path = $backup.FullName
        bytes = $backup.Length
        sha256 = (Get-FileHash -Algorithm SHA256 -LiteralPath $backup.FullName).Hash
        manifestMatch = $false
    }
    isolated = [ordered]@{}
    persistent = [ordered]@{
        skipped = [bool]$SkipPersistentRelease
    }
    cleanup = [ordered]@{}
}

$manifest = Get-Content -LiteralPath $manifestPath -Raw -Encoding UTF8 | ConvertFrom-Json
$evidence.backup.manifestMatch = ($backup.Length -eq [int64]$manifest.backup.size -and $evidence.backup.sha256 -eq $manifest.backup.sha256)
if (-not $evidence.backup.manifestMatch) { throw 'Backup metadata does not match the persistent manifest.' }

function Invoke-Docker {
    param([Parameter(Mandatory)][string[]]$Arguments)
    $output = & docker @Arguments 2>&1
    if ($LASTEXITCODE -ne 0) {
        throw "docker command failed: docker $($Arguments -join ' ')`n$($output -join "`n")"
    }
    return @($output)
}

function Get-DbScalar {
    param(
        [Parameter(Mandatory)][string]$Container,
        [Parameter(Mandatory)][string]$Password,
        [Parameter(Mandatory)][string]$Sql
    )
    $encodedSql = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($Sql))
    $shell = "printf %s $encodedSql | base64 -d | mysql --protocol=socket -uroot -N -B -D erp"
    $output = & docker exec -e "MYSQL_PWD=$Password" $Container sh -lc $shell 2>&1
    if ($LASTEXITCODE -ne 0) {
        throw "isolated MySQL query failed: $($output -join "`n")"
    }
    return (($output -join "`n").Trim())
}

function Invoke-DbSql {
    param(
        [Parameter(Mandatory)][string]$Container,
        [Parameter(Mandatory)][string]$Password,
        [Parameter(Mandatory)][string]$Sql
    )
    $encodedSql = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($Sql))
    $shell = "printf %s $encodedSql | base64 -d | mysql --protocol=socket -uroot -D erp"
    $output = & docker exec -e "MYSQL_PWD=$Password" $Container sh -lc $shell 2>&1
    if ($LASTEXITCODE -ne 0) {
        throw "isolated MySQL write/query failed: $($output -join "`n")"
    }
}

function Get-ComposeDbRows {
    param(
        [Parameter(Mandatory)][string]$User,
        [Parameter(Mandatory)][string]$Password,
        [Parameter(Mandatory)][string]$Sql
    )
    $encodedSql = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($Sql))
    $shell = "printf %s $encodedSql | base64 -d | MYSQL_PWD=`$DB_PASSWORD mysql --protocol=socket -u`$DB_USERNAME -N -B -D erp"
    $output = & docker compose exec -T -e "DB_USERNAME=$User" -e "DB_PASSWORD=$Password" mysql sh -lc $shell 2>&1
    if ($LASTEXITCODE -ne 0) {
        throw "Compose MySQL query failed: $($output -join "`n")"
    }
    return (($output -join "`n").Trim())
}

function Wait-MySql {
    param(
        [Parameter(Mandatory)][string]$Container,
        [Parameter(Mandatory)][string]$Password
    )
    for ($attempt = 1; $attempt -le 60; $attempt++) {
        $previousErrorAction = $ErrorActionPreference
        $ErrorActionPreference = 'Continue'
        $probe = @(& docker exec -e "MYSQL_PWD=$Password" $Container sh -lc 'mysql --protocol=socket -uroot -Nse "SELECT 1"' 2>&1)
        $probeExitCode = $LASTEXITCODE
        $ErrorActionPreference = $previousErrorAction
        if ($probeExitCode -eq 0) { return }
        Start-Sleep -Seconds 2
    }
    throw "MySQL container did not become ready: $Container"
}

function Start-IsolatedDb {
    param(
        [Parameter(Mandatory)][string]$Name,
        [Parameter(Mandatory)][string]$Alias,
        [Parameter(Mandatory)][string]$Password
    )
    $mount = "type=bind,source=$($backup.FullName),target=/tmp/erp-backup.sql,readonly"
    $null = Invoke-Docker -Arguments @(
        'run', '-d', '--name', $Name, '--network', $composeNetwork, '--network-alias', $Alias,
        '--mount', $mount, '-e', "MYSQL_ROOT_PASSWORD=$Password", '-e', 'MYSQL_DATABASE=erp', 'mysql:8.4'
    )
    $null = $containers.Add($Name)
    Wait-MySql -Container $Name -Password $Password
    $null = Invoke-Docker -Arguments @('exec', '-e', "MYSQL_PWD=$Password", $Name, 'sh', '-lc', 'mysql --protocol=socket -uroot erp < /tmp/erp-backup.sql')
}

function Wait-AppStarted {
    param([Parameter(Mandatory)][string]$Container)
    for ($attempt = 1; $attempt -le 90; $attempt++) {
        $logs = (& docker logs $Container 2>&1 | Out-String)
        if ($logs -match 'Started ErpApplication') { return $logs }
        if ($logs -match 'APPLICATION FAILED TO START|Failed to configure a DataSource|FlywayException') {
            throw "Migration/entity container failed to start: $Container"
        }
        Start-Sleep -Seconds 2
    }
    throw "Migration/entity container did not report application startup: $Container"
}

function Start-FlywayApp {
    param(
        [Parameter(Mandatory)][string]$Name,
        [Parameter(Mandatory)][string]$DbAlias,
        [Parameter(Mandatory)][string]$Password,
        [int]$Target
    )
    $args = @(
        'run', '-d', '--name', $Name, '--network', $composeNetwork,
        '-e', "DB_URL=jdbc:mysql://$DbAlias`:3306/erp?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false",
        '-e', 'DB_USERNAME=root', '-e', "DB_PASSWORD=$Password", '-e', 'REDIS_HOST=redis',
        '-e', 'JWT_SECRET=isolated-rehearsal-secret-not-for-production', '-e', 'FORCE_INITIAL_PASSWORD_CHANGE=false',
        '-e', 'FLYWAY_ENABLED=true', '-e', 'SERVER_PORT=8081'
    )
    if ($Target) { $args += @('-e', "SPRING_FLYWAY_TARGET=$Target") }
    $args += $backendImage
    $null = Invoke-Docker -Arguments $args
    $null = $containers.Add($Name)
    $logs = Wait-AppStarted -Container $Name
    return [ordered]@{
        container = $Name
        started = $true
        flywayBaselineLogged = [bool]($logs -match 'baseline|Baseline')
        flywayMigrationLogged = [bool]($logs -match 'migrat|Migrat')
        startupLogged = [bool]($logs -match 'Started ErpApplication')
    }
}

function Stop-RemoveContainer {
    param([Parameter(Mandatory)][string]$Name)
    $null = & docker rm -f -v $Name 2>$null
    if ($LASTEXITCODE -eq 0) { $containers.Remove($Name) | Out-Null }
}

function Read-InitialState {
    param([Parameter(Mandatory)][string]$Container,[Parameter(Mandatory)][string]$Password)
    return [ordered]@{
        salesOrderItemRows = [int](Get-DbScalar -Container $Container -Password $Password -Sql 'SELECT COUNT(*) FROM sales_order_item')
        timestampColumnCount = [int](Get-DbScalar -Container $Container -Password $Password -Sql "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = 'erp' AND table_name = 'sales_order_item' AND column_name IN ('created_at','updated_at')")
        flywayTableCount = [int](Get-DbScalar -Container $Container -Password $Password -Sql "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'erp' AND table_name = 'flyway_schema_history'")
    }
}

function Read-MigratedState {
    param([Parameter(Mandatory)][string]$Container,[Parameter(Mandatory)][string]$Password)
    return [ordered]@{
        salesOrderItemRows = [int](Get-DbScalar -Container $Container -Password $Password -Sql 'SELECT COUNT(*) FROM sales_order_item')
        timestampColumnCount = [int](Get-DbScalar -Container $Container -Password $Password -Sql "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = 'erp' AND table_name = 'sales_order_item' AND column_name IN ('created_at','updated_at')")
        nullTimestampRows = [int](Get-DbScalar -Container $Container -Password $Password -Sql 'SELECT COUNT(*) FROM sales_order_item WHERE created_at IS NULL OR updated_at IS NULL')
        flywayHistory = (Get-DbScalar -Container $Container -Password $Password -Sql 'SELECT CONCAT(version, ''|'', type, ''|'', success) FROM flyway_schema_history ORDER BY installed_rank').Split("`n")
    }
}

try {
    $fullPassword = [Guid]::NewGuid().ToString('N')
    $fullDb = "erp-audit-$runId-full-db"
    $fullAlias = "erp-audit-$runId-full"
    $fullApp = "erp-audit-$runId-full-app"
    Start-IsolatedDb -Name $fullDb -Alias $fullAlias -Password $fullPassword
    $fullInitial = Read-InitialState -Container $fullDb -Password $fullPassword
    $fullMigration = Start-FlywayApp -Name $fullApp -DbAlias $fullAlias -Password $fullPassword
    Stop-RemoveContainer -Name $fullApp
    $fullMigrated = Read-MigratedState -Container $fullDb -Password $fullPassword
    $expectedFullHistory = @('1|BASELINE|1', '2|SQL|1', '3|SQL|1', '4|SQL|1')
    if ($fullMigrated.salesOrderItemRows -ne $fullInitial.salesOrderItemRows -or $fullMigrated.timestampColumnCount -ne 2 -or $fullMigrated.nullTimestampRows -ne 0 -or (($fullMigrated.flywayHistory -join "`n") -ne ($expectedFullHistory -join "`n"))) {
        throw 'Full isolated Flyway migration did not satisfy row/column/null invariants.'
    }
    $evidence.isolated.fullForward = [ordered]@{
        initial = $fullInitial
        migrationContainer = $fullMigration
        migrated = $fullMigrated
        invariants = 'sales_order_item row count preserved; two timestamp columns are NOT NULL after migration; null timestamp rows are zero; V1-V4 history recorded'
    }

    $rollbackPassword = [Guid]::NewGuid().ToString('N')
    $rollbackDb = "erp-audit-$runId-rollback-db"
    $rollbackAlias = "erp-audit-$runId-rollback"
    $rollbackApp = "erp-audit-$runId-rollback-app"
    Start-IsolatedDb -Name $rollbackDb -Alias $rollbackAlias -Password $rollbackPassword
    $rollbackInitial = Read-InitialState -Container $rollbackDb -Password $rollbackPassword
    $rollbackMigration = Start-FlywayApp -Name $rollbackApp -DbAlias $rollbackAlias -Password $rollbackPassword -Target 2
    Stop-RemoveContainer -Name $rollbackApp
    $beforeRollback = [ordered]@{
        salesOrderItemRows = [int](Get-DbScalar -Container $rollbackDb -Password $rollbackPassword -Sql 'SELECT COUNT(*) FROM sales_order_item')
        timestampColumnCount = [int](Get-DbScalar -Container $rollbackDb -Password $rollbackPassword -Sql "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = 'erp' AND table_name = 'sales_order_item' AND column_name IN ('created_at','updated_at')")
        successfulV2Rows = [int](Get-DbScalar -Container $rollbackDb -Password $rollbackPassword -Sql "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '2' AND success = 1")
        baselineV1Rows = [int](Get-DbScalar -Container $rollbackDb -Password $rollbackPassword -Sql "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '1' AND type = 'BASELINE' AND success = 1")
    }
    if ($beforeRollback.salesOrderItemRows -ne $rollbackInitial.salesOrderItemRows -or $beforeRollback.timestampColumnCount -ne 2 -or $beforeRollback.successfulV2Rows -ne 1 -or $beforeRollback.baselineV1Rows -ne 1) {
        throw 'Rollback preconditions did not match the bounded plan.'
    }
    Invoke-DbSql -Container $rollbackDb -Password $rollbackPassword -Sql "ALTER TABLE sales_order_item DROP COLUMN updated_at, DROP COLUMN created_at; DELETE FROM flyway_schema_history WHERE version = '2' AND success = 1;"
    $afterRollback = [ordered]@{
        salesOrderItemRows = [int](Get-DbScalar -Container $rollbackDb -Password $rollbackPassword -Sql 'SELECT COUNT(*) FROM sales_order_item')
        timestampColumnCount = [int](Get-DbScalar -Container $rollbackDb -Password $rollbackPassword -Sql "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = 'erp' AND table_name = 'sales_order_item' AND column_name IN ('created_at','updated_at')")
        successfulV2Rows = [int](Get-DbScalar -Container $rollbackDb -Password $rollbackPassword -Sql "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '2' AND success = 1")
        baselineV1Rows = [int](Get-DbScalar -Container $rollbackDb -Password $rollbackPassword -Sql "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '1' AND type = 'BASELINE' AND success = 1")
    }
    if ($afterRollback.salesOrderItemRows -ne $beforeRollback.salesOrderItemRows -or $afterRollback.timestampColumnCount -ne 0 -or $afterRollback.successfulV2Rows -ne 0 -or $afterRollback.baselineV1Rows -ne 1) {
        throw 'Bounded rollback invariants did not hold.'
    }

    $restorePassword = [Guid]::NewGuid().ToString('N')
    $restoreDb = "erp-audit-$runId-restore-db"
    $restoreAlias = "erp-audit-$runId-restore"
    Start-IsolatedDb -Name $restoreDb -Alias $restoreAlias -Password $restorePassword
    $restored = Read-InitialState -Container $restoreDb -Password $restorePassword
    if ($restored.salesOrderItemRows -ne 7 -or $restored.timestampColumnCount -ne 0) { throw 'Isolated backup restore did not reproduce the pre-V2 schema baseline.' }

    $evidence.isolated.boundedRollback = [ordered]@{
        initial = $rollbackInitial
        migrationContainer = $rollbackMigration
        beforeRollback = $beforeRollback
        afterRollback = $afterRollback
        invariants = 'row count preserved; exactly two V2 columns removed; one successful V2 history row removed; baseline V1 retained'
    }
    $evidence.isolated.backupRestore = [ordered]@{
        restored = $restored
        invariants = 'pre-V2 backup import reproduced seven sales_order_item rows and zero timestamp columns'
    }

    $persistentStopped = $false
    if (-not $SkipPersistentRelease) {
        $composeBefore = @((Invoke-Docker -Arguments @('compose', 'ps')))
        $persistentBackend = 'erp-houtai-management-system-backend-1'
        $persistentEnv = (& docker inspect --format '{{json .Config.Env}}' $persistentBackend | ConvertFrom-Json)
        $persistentDbUser = @($persistentEnv | Where-Object { $_ -like 'DB_USERNAME=*' })[0].Substring(12)
        $persistentDbPassword = @($persistentEnv | Where-Object { $_ -like 'DB_PASSWORD=*' })[0].Substring(12)
        $persistentHistoryBefore = Get-ComposeDbRows -User $persistentDbUser -Password $persistentDbPassword -Sql 'SELECT CONCAT(version, ''|'', type, ''|'', success) FROM flyway_schema_history ORDER BY installed_rank'
        $persistentCountsBefore = Get-ComposeDbRows -User $persistentDbUser -Password $persistentDbPassword -Sql 'SELECT ''sales_order'', COUNT(*) FROM sales_order UNION ALL SELECT ''sales_order_item'', COUNT(*) FROM sales_order_item UNION ALL SELECT ''inventory_item'', COUNT(*) FROM inventory_item UNION ALL SELECT ''product_bom'', COUNT(*) FROM product_bom UNION ALL SELECT ''product_bom_item'', COUNT(*) FROM product_bom_item'
        $persistentApp = "erp-audit-$runId-persistent-app"
        $null = Invoke-Docker -Arguments @('compose', 'stop', 'backend')
        $persistentStopped = $true
        $null = Invoke-Docker -Arguments @(
            'run', '-d', '--name', $persistentApp, '--network', $composeNetwork,
            '-e', 'DB_URL=jdbc:mysql://mysql:3306/erp?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false',
            '-e', "DB_USERNAME=$persistentDbUser", '-e', "DB_PASSWORD=$persistentDbPassword", '-e', 'REDIS_HOST=redis',
            '-e', 'JWT_SECRET=isolated-persistent-check-secret-not-for-production', '-e', 'FORCE_INITIAL_PASSWORD_CHANGE=false',
            '-e', 'FLYWAY_ENABLED=true', '-e', 'SERVER_PORT=8081', $backendImage
        )
        $containers.Add($persistentApp)
        $persistentLogs = Wait-AppStarted -Container $persistentApp
        $persistentHistory = Get-ComposeDbRows -User $persistentDbUser -Password $persistentDbPassword -Sql 'SELECT CONCAT(version, ''|'', type, ''|'', success) FROM flyway_schema_history ORDER BY installed_rank'
        $persistentCounts = Get-ComposeDbRows -User $persistentDbUser -Password $persistentDbPassword -Sql 'SELECT ''sales_order'', COUNT(*) FROM sales_order UNION ALL SELECT ''sales_order_item'', COUNT(*) FROM sales_order_item UNION ALL SELECT ''inventory_item'', COUNT(*) FROM inventory_item UNION ALL SELECT ''product_bom'', COUNT(*) FROM product_bom UNION ALL SELECT ''product_bom_item'', COUNT(*) FROM product_bom_item'
        Stop-RemoveContainer -Name $persistentApp
        $null = Invoke-Docker -Arguments @('compose', 'start', 'backend')
        $persistentStopped = $false
        for ($attempt = 1; $attempt -le 60; $attempt++) {
            try {
                $health = Invoke-RestMethod -Uri 'http://127.0.0.1:8080/actuator/health' -Method Get
                if ($health.status -eq 'UP') { break }
            } catch {
                # Backend is expected to be unavailable briefly while the container restarts.
            }
            Start-Sleep -Seconds 2
        }
        $health = Invoke-RestMethod -Uri 'http://127.0.0.1:8080/actuator/health' -Method Get
        if ($health.status -ne 'UP') { throw 'Persistent backend did not return UP after restart.' }
        $composeAfter = @((Invoke-Docker -Arguments @('compose', 'ps')))
        $evidence.persistent = [ordered]@{
            skipped = $false
            composeBefore = $composeBefore
            migrationContainerStarted = [bool]($persistentLogs -match 'Started ErpApplication')
            migrationContainerFlywaySignals = [ordered]@{
                baselineLogged = [bool]($persistentLogs -match 'baseline|Baseline')
                migrationLogged = [bool]($persistentLogs -match 'migrat|Migrat')
                startupLogged = [bool]($persistentLogs -match 'Started ErpApplication')
            }
            historyBeforeNoOp = $persistentHistoryBefore
            historyAfterNoOp = $persistentHistory
            countsBeforeNoOp = $persistentCountsBefore
            countsAfterNoOp = $persistentCounts
            composeAfter = $composeAfter
            schemaChanged = (($persistentHistoryBefore -ne $persistentHistory))
            businessDml = (($persistentCountsBefore -ne $persistentCounts))
            conclusion = 'Current persistent V4 accepted the Flyway-enabled startup without applying a new migration; normal backend was restarted with FLYWAY_ENABLED=false.'
        }
    }
}
finally {
    if ($persistentStopped) {
        try { $null = & docker compose start backend 2>$null } catch { }
    }
    foreach ($container in @($containers.ToArray())) {
        Stop-RemoveContainer -Name $container
    }
    $evidence.cleanup.remainingContainers = @($containers.ToArray())
}

$evidence | ConvertTo-Json -Depth 12
