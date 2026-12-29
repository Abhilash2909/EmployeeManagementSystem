#Requires -Version 5.1
[CmdletBinding()]
param([PSCredential] $AdminCredential)

$ErrorActionPreference = 'Stop'
$backend = Split-Path -Parent $PSScriptRoot
$baseUrl = 'http://127.0.0.1:8081'
$demoPath = Join-Path $backend '.demo-seed.env'

function Read-Settings($Path) {
    $values = @{}
    foreach ($line in Get-Content -LiteralPath $Path -Encoding UTF8) {
        if ($line -match '^\s*(?:export\s+)?([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)$') {
            $name = $Matches[1]
            $value = $Matches[2].Trim()
            if ($value -match '^"([^"]*)"\s*(?:#.*)?$' -or $value -match "^'([^']*)'\s*(?:#.*)?$") {
                $value = $Matches[1]
            } else {
                $value = ($value -split '\s+#', 2)[0].Trim()
            }
            $values[$name] = $value
        }
    }
    return $values
}

function Read-MySql($Query) {
    if ($Query -notmatch '^SELECT\b') { throw 'The seed script only reads directly from MySQL.' }
    $oldPassword = $env:MYSQL_PWD
    try {
        $env:MYSQL_PWD = $settings.DB_PASSWORD
        $arguments = @('--no-defaults', '--protocol=TCP', '--host=127.0.0.1', "--port=$mysqlPort",
            "--user=$mysqlUser", '--database=worknexus_dev', '--connect-timeout=5', '--batch',
            '--raw', '--skip-column-names', "--execute=$Query")
        $rows = & $mysql @arguments
        if ($LASTEXITCODE -ne 0) { throw 'The MySQL verification query failed.' }
        foreach ($row in $rows) { ConvertFrom-Json -InputObject $row }
    } finally {
        $env:MYSQL_PWD = $oldPassword
    }
}

function Invoke-Worknexus($Method, $Path, $Token, $Body) {
    $options = @{ Method = $Method; Uri = "$baseUrl$Path"; TimeoutSec = 15 }
    if ($Token) { $options.Headers = @{ Authorization = "Bearer $Token" } }
    if ($null -ne $Body) {
        $options.ContentType = 'application/json'
        $options.Body = ConvertTo-Json -InputObject $Body -Compress
    }
    try {
        Invoke-RestMethod @options
    } catch {
        $status = if ($_.Exception.Response) { [int] $_.Exception.Response.StatusCode } else { 'unavailable' }
        throw "$Method $Path failed (HTTP $status)."
    }
}

$settings = Read-Settings (Join-Path $backend '.env')
if ($settings.DB_URL -notmatch '^jdbc:mysql://(?:localhost|127\.0\.0\.1)(?::([0-9]+))?/worknexus_dev(?:\?.*)?$') {
    throw 'The backend .env must point to local worknexus_dev.'
}
$mysqlPort = if ($Matches[1]) { [int] $Matches[1] } else { 3306 }
$mysqlUser = if ($settings.DB_USERNAME) { $settings.DB_USERNAME } else { 'root' }
$mysql = (Get-Command mysql.exe).Source

# Verify that the API process, rather than only the .env file, points at the demo database.
$sockets = @(netstat.exe -ano -p tcp)
$listeners = @($sockets | ForEach-Object {
    if ($_ -match ':8081\s+\S+\s+LISTENING\s+(\d+)\s*$') { $Matches[1] }
} | Sort-Object -Unique)
if ($listeners.Count -ne 1) { throw 'Start one Worknexus backend on port 8081 first.' }
$apiProcess = $listeners[0]
$clientPorts = @($sockets | ForEach-Object {
    if ($_ -match "^\s*TCP\s+(?:127\.0\.0\.1|\[::1\]):(\d+)\s+(?:127\.0\.0\.1|\[::1\]):$mysqlPort\s+ESTABLISHED\s+$apiProcess\s*$") { $Matches[1] }
})
$sessions = @(Read-MySql "SELECT JSON_OBJECT('host', HOST, 'db', DB) FROM information_schema.PROCESSLIST WHERE ID <> CONNECTION_ID();" |
    Where-Object { $clientPorts -contains ($_.host -split ':')[-1] })
if ($sessions.Count -eq 0 -or @($sessions | Where-Object { $_.db -ne 'worknexus_dev' }).Count -gt 0) {
    throw 'Could not verify that the running Worknexus backend is connected to worknexus_dev.'
}

$adminPassword = if ($settings.ContainsKey('WORKNEXUS_ADMIN_PASSWORD')) { $settings.WORKNEXUS_ADMIN_PASSWORD } else { $settings.EMS_ADMIN_PASSWORD }
if (-not $AdminCredential -and -not $adminPassword) {
    $AdminCredential = Get-Credential -UserName admin -Message 'Enter the Worknexus admin credentials'
    if (-not $AdminCredential) { throw 'Admin credentials are required.' }
}
$adminName = 'admin'
if ($AdminCredential) {
    $adminName = $AdminCredential.UserName
    $adminPassword = $AdminCredential.GetNetworkCredential().Password
}
$admin = Invoke-Worknexus Post '/api/auth/login' $null @{ username = $adminName; password = $adminPassword }
if ($admin.role -ne 'ROLE_ADMIN') { throw 'The seed script requires an admin account.' }

if (-not (Test-Path -LiteralPath $demoPath)) {
    $random = [Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        $bytes = New-Object byte[] 24
        $random.GetBytes($bytes)
        $demoPassword = [Convert]::ToBase64String($bytes)
    } finally { $random.Dispose() }
    $start = (Get-Date).Date.AddDays(14)
    while ($start.DayOfWeek -ne 'Monday') { $start = $start.AddDays(1) }
    $stream = [IO.File]::Open($demoPath, [IO.FileMode]::CreateNew)
    try {
        $lines = @("DEMO_PASSWORD=$demoPassword", "DEMO_LEAVE_START=$($start.ToString('yyyy-MM-dd'))", '')
        $bytes = [Text.Encoding]::UTF8.GetBytes($lines -join [Environment]::NewLine)
        $stream.Write($bytes, 0, $bytes.Length)
    } finally { $stream.Dispose() }
}
$demo = Read-Settings $demoPath
if ($demo.DEMO_PASSWORD -notmatch '^[A-Za-z0-9+/]{32}$') { throw 'The demo password file has an unexpected format.' }
$start = [datetime]::ParseExact($demo.DEMO_LEAVE_START, 'yyyy-MM-dd', [Globalization.CultureInfo]::InvariantCulture)
$date = $start.ToString('yyyy-MM-dd')

$departments = @{}
$accounts = @{}
$created = @{ Departments = 0; Employees = 0; Accounts = 0; Assignments = 0; Requests = 0; Approvals = 0 }
$people = @(
    @{ first = 'Maya'; last = 'Rao'; key = 'maya'; team = 'Engineering'; title = 'Engineering Manager' },
    @{ first = 'Noah'; last = 'Khan'; key = 'noah'; team = 'Operations'; title = 'Operations Manager' },
    @{ first = 'Asha'; last = 'Mehta'; key = 'asha'; team = 'Engineering'; title = 'Backend Engineer'; reviewer = 'maya'; leave = 'APPROVED' },
    @{ first = 'Liam'; last = 'Shah'; key = 'liam'; team = 'Engineering'; title = 'QA Engineer'; reviewer = 'maya'; leave = 'PENDING' },
    @{ first = 'Zoe'; last = 'Das'; key = 'zoe'; team = 'People'; title = 'People Partner'; reviewer = 'noah'; leave = 'PENDING' },
    @{ first = 'Isha'; last = 'Patel'; key = 'isha'; team = 'Operations'; title = 'Operations Analyst'; reviewer = 'noah' },
    @{ first = 'Omar'; last = 'Singh'; key = 'omar'; team = 'Engineering'; title = 'Frontend Engineer'; reviewer = 'maya' },
    @{ first = 'Sana'; last = 'Ali'; key = 'sana'; team = 'People'; title = 'HR Coordinator'; reviewer = 'noah' }
)

foreach ($team in 'Engineering', 'Operations', 'People') {
    $name = "Demo $team"
    $department = Read-MySql "SELECT JSON_OBJECT('id', id) FROM departments WHERE name='$name';"
    if (-not $department) {
        $department = Invoke-Worknexus Post '/api/departments' $admin.token @{ name = $name; description = 'Synthetic demo department' }
        $created.Departments++
    }
    $departments[$team] = [long] $department.id
}
foreach ($person in $people) {
    $username = "wn-demo-$($person.key)"
    $email = "$username@example.test"
    $role = if ($person.reviewer) { 'ROLE_EMPLOYEE' } else { 'ROLE_MANAGER' }
    $departmentId = $departments[$person.team]
    $employee = Read-MySql "SELECT JSON_OBJECT('id', id, 'first', first_name, 'last', last_name, 'departmentId', department_id) FROM employees WHERE email_id='$email';"
    if (-not $employee) {
        $employee = Invoke-Worknexus Post '/api/employees' $admin.token @{
            firstName = $person.first; lastName = $person.last; email = $email; departmentId = $departmentId
            designation = $person.title; status = 'ACTIVE'; joiningDate = '2024-01-15'
        }
        $created.Employees++
    } elseif ($employee.first -cne $person.first -or $employee.last -cne $person.last -or $employee.departmentId -ne $departmentId) {
        throw "The employee with email $email differs from the demo record."
    }
    $employeeId = [long] $employee.id
    $query = "SELECT JSON_OBJECT('id', id, 'email', email, 'employeeId', employee_id, 'role', role, 'pending', pending_approval + 0, 'enabled', enabled + 0) FROM users WHERE username='$username';"
    $account = Read-MySql $query
    if (-not $account) {
        $null = Invoke-Worknexus Post '/api/auth/register' $null @{
            username = $username; email = $email; password = $demo.DEMO_PASSWORD
        }
        $created.Accounts++
        $account = Read-MySql $query
    }
    if (-not $account -or $account.email -ne $email) { throw "Could not verify demo account $username." }
    if ($account.pending -eq 1 -and $null -eq $account.employeeId) {
        $null = Invoke-Worknexus Put "/api/accounts/$($account.id)/approve" $admin.token @{ employeeId = $employeeId; role = $role }
    } elseif ($account.employeeId -ne $employeeId -or $account.role -ne $role -or $account.enabled -ne 1) {
        throw "Demo account $username has a different role, status, or employee link."
    }
    $login = Invoke-Worknexus Post '/api/auth/login' $null @{ username = $username; password = $demo.DEMO_PASSWORD }
    if ($login.role -ne $role) { throw "Demo account $username returned the wrong role." }
    $accounts[$person.key] = @{ Id = [long] $account.id; EmployeeId = $employeeId; Token = $login.token }
}
foreach ($person in $people | Where-Object { $_.reviewer }) {
    $employee = $accounts[$person.key]
    $reviewer = $accounts[$person.reviewer]
    $employeeId = $employee.EmployeeId
    $assignment = Read-MySql "SELECT JSON_OBJECT('reviewerId', reviewer_id) FROM leave_assignments WHERE employee_id=$employeeId;"
    if (-not $assignment) {
        $null = Invoke-Worknexus Put "/api/leave/assignments/$employeeId" $admin.token @{ reviewerId = $reviewer.Id }
        $created.Assignments++
    } elseif ($assignment.reviewerId -ne $reviewer.Id) {
        throw "Demo employee $($person.key) already has a different leave reviewer."
    }
    if ($person.leave) {
        $leave = Read-MySql "SELECT JSON_OBJECT('id', id, 'status', status) FROM leave_requests WHERE employee_id=$employeeId AND start_date='$date' AND end_date='$date' ORDER BY id LIMIT 1;"
        if (-not $leave) {
            if ($start -lt (Get-Date).Date) {
                Write-Warning "Skipping a missing demo request for $($person.key) because its saved date is in the past."
                continue
            }
            $leave = Invoke-Worknexus Post '/api/leave/requests' $employee.Token @{ startDate = $date; endDate = $date }
            $created.Requests++
        }
        if ($person.leave -eq 'APPROVED' -and $leave.status -eq 'PENDING') {
            $null = Invoke-Worknexus Put "/api/leave/reviews/$($leave.id)" $reviewer.Token @{ decision = 'APPROVED' }
            $created.Approvals++
        }
    }
}

Write-Output "New demo records: $($created.Departments) departments, $($created.Employees) employees, $($created.Accounts) accounts, $($created.Assignments) reviewer assignments, $($created.Requests) leave requests, $($created.Approvals) leave approvals."
Write-Output 'Demo usernames use wn-demo-<first-name>. The generated password is in Worknexus_backend/.demo-seed.env.'
