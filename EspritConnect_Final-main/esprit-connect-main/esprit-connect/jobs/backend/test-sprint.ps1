$ErrorActionPreference = 'SilentlyContinue'
$base = 'http://localhost:8087/api'
$pass = 0
$fail = 0
$results = @()

function Test-Step {
    param([string]$Name, [scriptblock]$Block, [int]$ExpectedStatus, [string]$ExpectInBody)
    $script:total = $script:pass + $script:fail + 1
    try {
        $resp = & $Block
        $statusOK = ($resp.StatusCode -eq $ExpectedStatus)
        $bodyOK = if ($ExpectInBody) { $resp.Content -like "*$ExpectInBody*" } else { $true }
        if ($statusOK -and $bodyOK) {
            $script:pass++
            Write-Host "[PASS]" -ForegroundColor Green -NoNewline
            Write-Host " $Name (HTTP $($resp.StatusCode))"
            $script:results += [PSCustomObject]@{Test=$Name; Status='PASS'; Code=$resp.StatusCode; Body=$resp.Content.Substring(0,[Math]::Min(150,$resp.Content.Length))}
        } else {
            $script:fail++
            Write-Host "[FAIL]" -ForegroundColor Red -NoNewline
            Write-Host " $Name (got HTTP $($resp.StatusCode), expected $ExpectedStatus)"
            $script:results += [PSCustomObject]@{Test=$Name; Status='FAIL'; Code=$resp.StatusCode; Body=$resp.Content.Substring(0,[Math]::Min(150,$resp.Content.Length))}
        }
        return $resp
    } catch {
        $code = $_.Exception.Response.StatusCode.value__
        $body = ''
        try { $stream = $_.Exception.Response.GetResponseStream(); $reader = New-Object System.IO.StreamReader($stream); $body = $reader.ReadToEnd() } catch {}
        $statusOK = ($code -eq $ExpectedStatus)
        $bodyOK = if ($ExpectInBody) { $body -like "*$ExpectInBody*" } else { $true }
        if ($statusOK -and $bodyOK) {
            $script:pass++
            Write-Host "[PASS]" -ForegroundColor Green -NoNewline
            Write-Host " $Name (HTTP $code expected error)"
            $script:results += [PSCustomObject]@{Test=$Name; Status='PASS'; Code=$code; Body=$body.Substring(0,[Math]::Min(150,$body.Length))}
        } else {
            $script:fail++
            Write-Host "[FAIL]" -ForegroundColor Red -NoNewline
            Write-Host " $Name (got HTTP $code, expected $ExpectedStatus) - body: $($body.Substring(0,[Math]::Min(80,$body.Length)))"
            $script:results += [PSCustomObject]@{Test=$Name; Status='FAIL'; Code=$code; Body=$body.Substring(0,[Math]::Min(150,$body.Length))}
        }
        return $null
    }
}

Write-Host "`n==== POINT 2 : CRUD complet + DTOs + workflows ====" -ForegroundColor Cyan

# 2.1 GET liste vide
Test-Step 'CRUD-01 GET /opportunities (liste vide)' { Invoke-WebRequest -Uri "$base/opportunities" -Method GET -UseBasicParsing -Headers @{'X-Dev-Role'='ADMIN';'X-Dev-User-Id'='1'} } 200 'totalElements'

# 2.2 POST Company (create)
$companyBody = '{"name":"Esprit Tech","sector":"IT","size":"50-200","website":"https://esprit-tech.tn","description":"Editeur de logiciels"}'
$r = Test-Step 'CRUD-02 POST /companies (create)' { Invoke-WebRequest -Uri "$base/companies" -Method POST -Body $companyBody -ContentType 'application/json' -UseBasicParsing -Headers @{'X-Dev-Role'='ADMIN';'X-Dev-User-Id'='1'} } 201 'Esprit Tech'
$companyId = if ($r) { ($r.Content | ConvertFrom-Json).id } else { 1 }
Write-Host "    -> companyId = $companyId"

# 2.3 PATCH verify
Test-Step 'CRUD-03 PATCH /admin/companies/{id}/verify (admin)' { Invoke-WebRequest -Uri "$base/admin/companies/$companyId/verify" -Method PATCH -UseBasicParsing -Headers @{'X-Dev-Role'='ADMIN';'X-Dev-User-Id'='1'} } 200 '"verified":true'

# 2.4 POST Category (via SQL direct car pas d'endpoint Category)
& 'C:\xampp\mysql\bin\mysql.exe' -u root -e "USE esprit_connect; INSERT INTO opportunity_categories (name, description) VALUES ('IT', 'Informatique');" 2>$null
$catId = (& 'C:\xampp\mysql\bin\mysql.exe' -u root -N -e "USE esprit_connect; SELECT id FROM opportunity_categories WHERE name='IT' LIMIT 1;").Trim()
Write-Host "    -> categoryId = $catId (insere via SQL)"

# 2.5 POST Opportunity (workflow : lie a user connecte + company + category)
$expDate = (Get-Date).AddDays(30).ToString('yyyy-MM-ddTHH:mm:ss')
$oppBody = @"
{"title":"Developpeur Java Junior","description":"Recherche un developpeur Java avec connaissance de Spring Boot et MySQL pour rejoindre notre equipe IT a Tunis.","type":"JOB","contractType":"CDI","location":"Tunis","salary":2500,"companyId":$companyId,"categoryId":$catId,"expiresAt":"$expDate"}
"@
$r = Test-Step 'CRUD-04 POST /opportunities (lie a user+company+category)' { Invoke-WebRequest -Uri "$base/opportunities" -Method POST -Body $oppBody -ContentType 'application/json' -UseBasicParsing -Headers @{'X-Dev-Role'='RECRUITER';'X-Dev-User-Id'='1'} } 201 'Developpeur Java'
$oppId = if ($r) { ($r.Content | ConvertFrom-Json).id } else { 0 }
Write-Host "    -> opportunityId = $oppId"

# 2.6 GET by id
Test-Step 'CRUD-05 GET /opportunities/{id}' { Invoke-WebRequest -Uri "$base/opportunities/$oppId" -Method GET -UseBasicParsing -Headers @{'X-Dev-Role'='STUDENT';'X-Dev-User-Id'='1'} } 200 'Developpeur Java'

# 2.7 GET liste avec 1 element
Test-Step 'CRUD-06 GET /opportunities (avec 1 elem)' { Invoke-WebRequest -Uri "$base/opportunities" -Method GET -UseBasicParsing -Headers @{'X-Dev-Role'='ADMIN';'X-Dev-User-Id'='1'} } 200 '"totalElements":1'

# 2.8 PUT update
$updBody = '{"title":"Developpeur Java Senior","salary":3500}'
Test-Step 'CRUD-07 PUT /opportunities/{id}' { Invoke-WebRequest -Uri "$base/opportunities/$oppId" -Method PUT -Body $updBody -ContentType 'application/json' -UseBasicParsing -Headers @{'X-Dev-Role'='RECRUITER';'X-Dev-User-Id'='1'} } 200 'Senior'

# 2.9 POST search
$searchBody = '{"keyword":"Senior","type":"JOB"}'
Test-Step 'CRUD-08 POST /opportunities/search' { Invoke-WebRequest -Uri "$base/opportunities/search" -Method POST -Body $searchBody -ContentType 'application/json' -UseBasicParsing -Headers @{'X-Dev-Role'='STUDENT';'X-Dev-User-Id'='1'} } 200 '"totalElements":1'

# 2.10 Bookmark add
Test-Step 'CRUD-09 POST /me/bookmarks/{id} (favoris)' { Invoke-WebRequest -Uri "$base/me/bookmarks/$oppId" -Method POST -UseBasicParsing -Headers @{'X-Dev-Role'='STUDENT';'X-Dev-User-Id'='1'} } 201 'opportunityId'

# 2.11 GET my bookmarks
Test-Step 'CRUD-10 GET /me/bookmarks' { Invoke-WebRequest -Uri "$base/me/bookmarks" -Method GET -UseBasicParsing -Headers @{'X-Dev-Role'='STUDENT';'X-Dev-User-Id'='1'} } 200 '"totalElements":1'

Write-Host "`n==== POINT 3 : Validation des entrees ====" -ForegroundColor Cyan

# 3.1 Validation : title manquant -> 400
$badBody = "{`"description`":`"x`",`"type`":`"JOB`",`"companyId`":$companyId,`"expiresAt`":`"$expDate`"}"
Test-Step 'VAL-01 Title manquant -> 400 + field error' { Invoke-WebRequest -Uri "$base/opportunities" -Method POST -Body $badBody -ContentType 'application/json' -UseBasicParsing -Headers @{'X-Dev-Role'='RECRUITER';'X-Dev-User-Id'='1'} } 400 'title'

# 3.2 Validation : description trop courte -> 400
$badBody2 = "{`"title`":`"X`",`"description`":`"trop court`",`"type`":`"JOB`",`"companyId`":$companyId,`"expiresAt`":`"$expDate`"}"
Test-Step 'VAL-02 Description < 50 chars -> 400' { Invoke-WebRequest -Uri "$base/opportunities" -Method POST -Body $badBody2 -ContentType 'application/json' -UseBasicParsing -Headers @{'X-Dev-Role'='RECRUITER';'X-Dev-User-Id'='1'} } 400 'description'

# 3.3 Validation custom : date < 7 jours
$nearDate = (Get-Date).AddDays(3).ToString('yyyy-MM-ddTHH:mm:ss')
$badBody3 = "{`"title`":`"Test`",`"description`":`"Description suffisamment longue pour passer la validation min size de 50 caracteres`",`"type`":`"JOB`",`"companyId`":$companyId,`"expiresAt`":`"$nearDate`"}"
Test-Step 'VAL-03 ValidExpirationDate (< 7j) -> 400' { Invoke-WebRequest -Uri "$base/opportunities" -Method POST -Body $badBody3 -ContentType 'application/json' -UseBasicParsing -Headers @{'X-Dev-Role'='RECRUITER';'X-Dev-User-Id'='1'} } 400 'expiresAt'

# 3.4 Validation : URL website invalide
$badCompany = '{"name":"Bad","website":"not-a-url"}'
Test-Step 'VAL-04 Website Pattern URL invalide -> 400' { Invoke-WebRequest -Uri "$base/companies" -Method POST -Body $badCompany -ContentType 'application/json' -UseBasicParsing -Headers @{'X-Dev-Role'='ADMIN';'X-Dev-User-Id'='1'} } 400 'website'

Write-Host "`n==== POINT 5 : Spring Security (autorisation) ====" -ForegroundColor Cyan

# 5.1 STUDENT ne peut PAS poster une offre (RECRUITER/ALUMNI/ADMIN seuls)
$oppBody2 = "{`"title`":`"Bloque`",`"description`":`"Description suffisamment longue pour passer la validation min size de 50 caracteres`",`"type`":`"JOB`",`"companyId`":$companyId,`"expiresAt`":`"$expDate`"}"
Test-Step 'SEC-01 STUDENT POST opportunity -> 403' { Invoke-WebRequest -Uri "$base/opportunities" -Method POST -Body $oppBody2 -ContentType 'application/json' -UseBasicParsing -Headers @{'X-Dev-Role'='STUDENT';'X-Dev-User-Id'='1'} } 403 ''

# 5.2 RECRUITER PEUT poster une offre
Test-Step 'SEC-02 RECRUITER POST opportunity -> 201' { Invoke-WebRequest -Uri "$base/opportunities" -Method POST -Body $oppBody2 -ContentType 'application/json' -UseBasicParsing -Headers @{'X-Dev-Role'='RECRUITER';'X-Dev-User-Id'='1'} } 201 'Bloque'

# 5.3 STUDENT ne peut PAS verifier une entreprise (ADMIN seul)
Test-Step 'SEC-03 RECRUITER PATCH verify -> 403' { Invoke-WebRequest -Uri "$base/admin/companies/$companyId/verify" -Method PATCH -UseBasicParsing -Headers @{'X-Dev-Role'='RECRUITER';'X-Dev-User-Id'='1'} } 403 ''

# 5.4 ADMIN PEUT verifier
Test-Step 'SEC-04 ADMIN PATCH verify -> 200' { Invoke-WebRequest -Uri "$base/admin/companies/$companyId/verify" -Method PATCH -UseBasicParsing -Headers @{'X-Dev-Role'='ADMIN';'X-Dev-User-Id'='1'} } 200 ''

Write-Host "`n==== Workflow critique : Cascade DELETE ====" -ForegroundColor Cyan

# Avant delete : compter applications et bookmarks lies
$beforeApps = (& 'C:\xampp\mysql\bin\mysql.exe' -u root -N -e "USE esprit_connect; SELECT COUNT(*) FROM bookmarks WHERE opportunity_id=$oppId;").Trim()
Write-Host "    Avant DELETE : $beforeApps bookmarks lies a opp $oppId"

Test-Step 'CRUD-11 DELETE /opportunities/{id} (cascade)' { Invoke-WebRequest -Uri "$base/opportunities/$oppId" -Method DELETE -UseBasicParsing -Headers @{'X-Dev-Role'='RECRUITER';'X-Dev-User-Id'='1'} } 204 ''

# Verif cascade : bookmarks supprimes ?
$afterApps = (& 'C:\xampp\mysql\bin\mysql.exe' -u root -N -e "USE esprit_connect; SELECT COUNT(*) FROM bookmarks WHERE opportunity_id=$oppId;").Trim()
Write-Host "    Apres DELETE : $afterApps bookmarks (attendu: 0)"
if ($afterApps -eq '0' -and $beforeApps -ne '0') {
    Write-Host '[PASS]' -ForegroundColor Green -NoNewline
    Write-Host ' Cascade delete : bookmarks supprimes en cascade'
    $script:pass++
} else {
    Write-Host '[FAIL]' -ForegroundColor Red -NoNewline
    Write-Host " Cascade delete : avant=$beforeApps apres=$afterApps"
    $script:fail++
}

# Test 404 apres delete
Test-Step 'CRUD-12 GET deleted /opportunities/{id} -> 404' { Invoke-WebRequest -Uri "$base/opportunities/$oppId" -Method GET -UseBasicParsing -Headers @{'X-Dev-Role'='ADMIN';'X-Dev-User-Id'='1'} } 404 'OPPORTUNITY_NOT_FOUND'

Write-Host "`n==== RESUME ====" -ForegroundColor Yellow
Write-Host "Tests reussis : $script:pass" -ForegroundColor Green
Write-Host "Tests echoues : $script:fail" -ForegroundColor $(if($script:fail -eq 0){'Green'}else{'Red'})
$script:results | Format-Table -AutoSize | Out-String | Set-Content "C:\Users\OUERFELLI\Desktop\esprit connect\test-results.txt"
