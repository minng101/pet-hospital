# Smoke test: hits every page and the core business flows.
# ASCII only (Windows PowerShell 5.1 decodes .ps1 as ANSI).
param([string]$Base = "http://127.0.0.1:8081")

$ErrorActionPreference = "Continue"
$script:fail = 0

function Hit([string]$path, $sess, [string]$name, [string]$mustContain = "") {
    try {
        $r = Invoke-WebRequest -Uri ($Base + $path) -WebSession $sess -UseBasicParsing -TimeoutSec 25 -MaximumRedirection 5
        $ok = $r.StatusCode -eq 200
        if ($mustContain -ne "" -and $r.Content -notmatch [regex]::Escape($mustContain)) { $ok = $false }
        if (-not $ok) { $script:fail++ }
        "{0,-34} {1} len={2} {3}" -f $name, $r.StatusCode, $r.Content.Length, $(if ($ok) { "" } else { "FAIL(marker=$mustContain)" })
    } catch {
        $script:fail++
        $code = 0
        if ($_.Exception.Response) { $code = [int]$_.Exception.Response.StatusCode }
        "{0,-34} ERR {1} {2}" -f $name, $code, $_.Exception.Message
    }
}

function Post([string]$path, $body, $sess, [string]$name) {
    try {
        $r = Invoke-WebRequest -Uri ($Base + $path) -Method Post -Body $body -WebSession $sess -UseBasicParsing -TimeoutSec 25 -MaximumRedirection 5
        "{0,-34} {1} len={2}" -f $name, $r.StatusCode, $r.Content.Length
    } catch {
        $script:fail++
        "{0,-34} ERR {1}" -f $name, $_.Exception.Message
    }
}

function Sql([string]$q) {
    $v = & mysql -uroot -p13941711782 --skip-column-names --silent -e $q 2>$null
    return ($v | Select-Object -First 1)
}

# --- anonymous ---
$anon = New-Object Microsoft.PowerShell.Commands.WebRequestSession
Hit "/" $anon "home"
Hit "/doctors" $anon "doctors list"
Hit "/doctors/1" $anon "doctor detail"
Hit "/auth/login" $anon "login page"
Hit "/auth/register" $anon "register page"

# --- user ---
$u = New-Object Microsoft.PowerShell.Commands.WebRequestSession
Post "/auth/login" @{username = "user1"; password = "123456"} $u "login user1"
Hit "/user/pets" $u "my pets"
Hit "/user/pets/form" $u "pet form"
Hit "/user/appointments" $u "my appointments"
Hit "/user/records" $u "my records"
Hit "/user/vaccinations" $u "vaccinations"
Hit "/user/profile" $u "profile"
Hit "/user/booking?doctorId=1" $u "booking form"

# create a pet
$before = [int](Sql "select count(*) from pet_db.pet")
Post "/user/pets/save" @{name = "TestDog"; species = "DOG"; breed = "Corgi"; gender = "M"; weight = "9.5"; sterilized = "0"; birthdayText = "2023-05-01"} $u "create pet"
$after = [int](Sql "select count(*) from pet_db.pet")
"pet count {0} -> {1}  {2}" -f $before, $after, $(if ($after -eq $before + 1) { "OK" } else { $script:fail++; "FAIL" })

# book an appointment
$sid = Sql "select id from pet_db.doctor_schedule where work_date = curdate() and period = 'PM' and booked < capacity limit 1"
$uid = Sql "select id from pet_db.sys_user where username = 'user1'"
$petId = Sql "select id from pet_db.pet where name = 'TestDog' limit 1"
$apBefore = [int](Sql "select count(*) from pet_db.appointment")
Post "/user/booking" @{petId = $petId; scheduleId = $sid; symptom = "smoke test booking"} $u "book appointment"
$apAfter = [int](Sql "select count(*) from pet_db.appointment")
"appointment count {0} -> {1}  {2}" -f $apBefore, $apAfter, $(if ($apAfter -eq $apBefore + 1) { "OK" } else { $script:fail++; "FAIL" })

# --- doctor ---
$d = New-Object Microsoft.PowerShell.Commands.WebRequestSession
Post "/auth/login" @{username = "doctor1"; password = "123456"} $d "login doctor1"
Hit "/doctor/workbench" $d "doctor workbench"
Hit "/doctor/schedule" $d "doctor schedule"
Hit "/doctor/records" $d "doctor records"
$apId = Sql "select a.id from pet_db.appointment a join pet_db.doctor d on a.doctor_id = d.id join pet_db.sys_user u on d.user_id = u.id where u.username = 'doctor1' and a.status = 'BOOKED' limit 1"
Hit "/doctor/treat/$apId" $d "treat form"
$recBefore = [int](Sql "select count(*) from pet_db.medical_record")
Post "/doctor/treat" @{appointmentId = $apId; chiefComplaint = "vomit"; diagnosis = "gastritis"; treatment = "fluid"; advice = "rest"; otherFee = "0"} $d "submit treatment"
$recAfter = [int](Sql "select count(*) from pet_db.medical_record")
"record count {0} -> {1}  {2}" -f $recBefore, $recAfter, $(if ($recAfter -eq $recBefore + 1) { "OK" } else { $script:fail++; "FAIL" })

# --- admin ---
$a = New-Object Microsoft.PowerShell.Commands.WebRequestSession
Post "/auth/login" @{username = "admin"; password = "123456"} $a "login admin"
Hit "/admin/dashboard" $a "admin dashboard"
Hit "/admin/users" $a "admin users"
Hit "/admin/pets" $a "admin pets"
Hit "/admin/appointments" $a "admin appointments"
Hit "/admin/doctors" $a "admin doctors"
Hit "/admin/medicines" $a "admin medicines"
Hit "/admin/hospitalizations" $a "admin hospitalizations"
Hit "/admin/notices" $a "admin notices"
Post "/admin/hospitalizations/admit" @{petId = $petId; doctorId = "1"; ward = "B-01"; reason = "test"; dailyFee = "99"} $a "admit pet"

# --- permission ---
try {
    Invoke-WebRequest -Uri ($Base + "/admin/dashboard") -WebSession $u -UseBasicParsing -MaximumRedirection 5 | Out-Null
    $script:fail++
    "user hitting /admin -> NOT BLOCKED FAIL"
} catch {
    $code = 0
    if ($_.Exception.Response) { $code = [int]$_.Exception.Response.StatusCode }
    "user hitting /admin -> HTTP {0} {1}" -f $code, $(if ($code -eq 403) { "blocked OK" } else { $script:fail++; "FAIL" })
}

""
"FAILURES: $script:fail"
