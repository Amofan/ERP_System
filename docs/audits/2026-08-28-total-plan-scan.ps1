[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'

$repositoryRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$manifestPath = Join-Path $PSScriptRoot '2026-08-28-total-plan-current-file-manifest.txt'
$allowlistPath = Join-Path $PSScriptRoot '2026-08-28-total-plan-scan-allowlist.md'
$resultsPath = Join-Path $PSScriptRoot '2026-08-28-total-plan-scan-results.md'
$selfExcludedPaths = @(
    'docs/audits/2026-08-28-total-plan-scan.ps1',
    'docs/audits/2026-08-28-total-plan-scan-allowlist.md',
    'docs/audits/2026-08-28-total-plan-scan-results.md'
)
$textExtensions = @(
    '.md', '.txt', '.json', '.xml', '.yml', '.yaml', '.properties',
    '.java', '.kt', '.ts', '.tsx', '.js', '.jsx', '.vue', '.css', '.scss',
    '.html', '.sql', '.ps1', '.sh'
)
$classificationValues = @(
    'confirmed-issue',
    'intentional-test-fixture',
    'documented-local-example',
    'requires-human-review'
)

function ConvertFrom-CodePoints {
    param([Parameter(Mandatory)][int[]]$CodePoints)

    return -join ($CodePoints | ForEach-Object { [char]$_ })
}

function ConvertTo-RelativePath {
    param([Parameter(Mandatory)][string]$Path)

    return ($Path -replace '\\', '/')
}

function Read-Allowlist {
    param([Parameter(Mandatory)][string]$Path)

    $entries = @{}
    $rows = Get-Content -LiteralPath $Path -Encoding UTF8
    foreach ($row in $rows) {
        if (-not $row.StartsWith('|') -or $row -match '^\|\s*(Rule|[-:]+)') {
            continue
        }

        $cells = @($row.Split('|') | Select-Object -Skip 1 | Select-Object -SkipLast 1 | ForEach-Object { $_.Trim().Trim('`') })
        if ($cells.Count -ne 6) {
            continue
        }

        $rule = $cells[0]
        $relativePath = ConvertTo-RelativePath $cells[1]
        $lineNumber = $cells[2]
        $classification = $cells[3]
        $rationale = $cells[4]
        $reviewDate = $cells[5]
        if ([string]::IsNullOrWhiteSpace($rule) -or
            [string]::IsNullOrWhiteSpace($relativePath) -or
            $lineNumber -notmatch '^\d+$' -or
            $classificationValues -notcontains $classification -or
            [string]::IsNullOrWhiteSpace($rationale) -or
            $reviewDate -ne '2026-08-28') {
            continue
        }

        $entries['{0}|{1}|{2}' -f $rule, $relativePath, $lineNumber] = $classification
    }
    return $entries
}

if (-not (Test-Path -LiteralPath $manifestPath -PathType Leaf)) {
    throw 'The Task 1 manifest is required before running the bounded scanner.'
}
if (-not (Test-Path -LiteralPath $allowlistPath -PathType Leaf)) {
    throw 'The scan allowlist is required before running the bounded scanner.'
}

# Assemble patterns from ASCII fragments so these audit tools do not become candidates themselves.
$waitingForCompletion = ConvertFrom-CodePoints 24453,34917
$handleLater = ConvertFrom-CodePoints 20197,21518,22788,29702
$omittedHere = ConvertFrom-CodePoints 27492,22788,30465,30053
$implementIndependently = ConvertFrom-CodePoints 33258,34892,23454,29616
$similarHandling = ConvertFrom-CodePoints 31867,20284,22788,29702
$beijing = ConvertFrom-CodePoints 21271,20140
$technologyCompany = ConvertFrom-CodePoints 31185,25216,26377,38480,20844,21496
$shanghai = ConvertFrom-CodePoints 19978,28023
$tradingCompany = ConvertFrom-CodePoints 36152,26131,26377,38480,20844,21496
$rules = @(
    [pscustomobject]@{ Id = 'UNFINISHED_MARKER'; Pattern = ('TO' + 'DO|FI' + 'XME|TB' + 'D|' + $waitingForCompletion + '|' + $handleLater + '|' + $omittedHere + '|' + $implementIndependently + '|Lorem ' + 'Ipsum|implement ' + 'later|' + $similarHandling) },
    [pscustomobject]@{ Id = 'HISTORICAL_LOOKUP_DASHBOARD_VALUE'; Pattern = ($beijing + $technologyCompany + '.*' + $shanghai + $tradingCompany + '|sales' + 'MoM.*12\\.5|1,234' + ',567') },
    [pscustomobject]@{ Id = 'SECRET_PRIVATE_KEY'; Pattern = ('BEGIN PRIVATE ' + 'KEY') },
    [pscustomobject]@{ Id = 'SECRET_BEARER_TOKEN'; Pattern = ('Bearer' + '\\s+[A-Za-z0-9_-]{20,}') },
    [pscustomobject]@{ Id = 'SECRET_INLINE_VALUE'; Pattern = ('(?i)(?:password|token|secret)\\s*[:=]\\s*(?:"[^"]+"|''[^'']+''|[A-Za-z0-9_-]{8,})') }
)
$allowlist = Read-Allowlist $allowlistPath
$findings = New-Object System.Collections.Generic.List[object]

$manifestPaths = Get-Content -LiteralPath $manifestPath -Encoding UTF8 |
    ForEach-Object { ($_ -split "`t", 2)[0] } |
    Where-Object {
        $extension = [System.IO.Path]::GetExtension($_).ToLowerInvariant()
        $textExtensions -contains $extension -and $selfExcludedPaths -notcontains $_
    } |
    Sort-Object -Unique

foreach ($relativePath in $manifestPaths) {
    $fullPath = Join-Path $repositoryRoot ($relativePath -replace '/', '\\')
    if (-not (Test-Path -LiteralPath $fullPath -PathType Leaf)) {
        throw "Manifest entry no longer exists: $relativePath"
    }

    $lineNumber = 0
    foreach ($line in Get-Content -LiteralPath $fullPath -Encoding UTF8) {
        $lineNumber++
        foreach ($rule in $rules) {
            $matchesRule = if ($rule.Id -eq 'UNFINISHED_MARKER') { $line -cmatch $rule.Pattern } else { $line -match $rule.Pattern }
            if ($matchesRule) {
                $key = '{0}|{1}|{2}' -f $rule.Id, $relativePath, $lineNumber
                $classification = if ($allowlist.ContainsKey($key)) { $allowlist[$key] } else { 'requires-human-review' }
                $findings.Add([pscustomobject]@{
                    Rule = $rule.Id
                    Path = $relativePath
                    Line = $lineNumber
                    Classification = $classification
                })
            }
        }
    }
}

$orderedFindings = @($findings | Sort-Object Rule, Path, Line)
$counts = foreach ($classification in $classificationValues) {
    [pscustomobject]@{ Classification = $classification; Count = @($orderedFindings | Where-Object Classification -eq $classification).Count }
}

$output = New-Object System.Collections.Generic.List[string]
$output.Add('# ERP Total Plan Bounded Scan Results')
$output.Add('')
$output.Add('**Generated:** 2026-08-28')
$output.Add('**Input:** `docs/audits/2026-08-28-total-plan-current-file-manifest.txt`')
$output.Add('**Scope:** Text files listed in the Task 1 manifest; scanner, allowlist, and result files are self-excluded.')
$output.Add('**Disclosure boundary:** Findings contain rule id, relative path, line number, and classification only. Matched text and secret values are never emitted.')
$output.Add('')
$output.Add('## Classification Counts')
$output.Add('')
$output.Add('| Classification | Count |')
$output.Add('|---|---:|')
foreach ($count in $counts) {
    $output.Add(('| {0} | {1} |' -f $count.Classification, $count.Count))
}
$output.Add('')
$output.Add('## Findings')
$output.Add('')
$output.Add('| Rule | Path | Line | Classification |')
$output.Add('|---|---|---:|---|')
if ($orderedFindings.Count -eq 0) {
    $output.Add('| none | none | 0 | none |')
} else {
    foreach ($finding in $orderedFindings) {
        $output.Add(('| {0} | {1} | {2} | {3} |' -f $finding.Rule, $finding.Path, $finding.Line, $finding.Classification))
    }
}
$output.Add('')
$output.Add('## Result')
$output.Add('')
$output.Add(('Scanner completed with {0} candidate(s); unresolved candidates are explicitly classified as `requires-human-review`.' -f $orderedFindings.Count))

$utf8WithoutBom = [System.Text.UTF8Encoding]::new($false)
[System.IO.File]::WriteAllLines($resultsPath, $output, $utf8WithoutBom)
Write-Output ('Candidates: {0}' -f $orderedFindings.Count)
