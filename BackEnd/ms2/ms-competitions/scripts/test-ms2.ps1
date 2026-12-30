# Test fonctionnel local. Demarrer MS2 et MySQL avant execution.
# Attention : cree de vraies donnees de demonstration dans competitions_db.
param([string]$BaseUrl = "http://localhost:8082")
$ErrorActionPreference = "Stop"
$api = "$BaseUrl/api/v1"

function Post-Json($url, $body) {
    Invoke-RestMethod -Uri $url -Method Post -ContentType "application/json" -Body ($body | ConvertTo-Json -Depth 6)
}
function Post-Action($url) {
    Invoke-RestMethod -Uri $url -Method Post
}

$health = Invoke-RestMethod -Uri "$BaseUrl/actuator/health"
if ($health.status -ne "UP") { throw "MS2/MySQL indisponible." }

$now = Get-Date
$debut = $now.AddMinutes(-5).ToString("yyyy-MM-ddTHH:mm:ss")
$fin = $now.AddHours(2).ToString("yyyy-MM-ddTHH:mm:ss")
$tag = [Guid]::NewGuid().ToString("N").Substring(0, 8)

$c = Post-Json "$api/competitions" @{
    titre = "Competition demo $tag"
    description = "Test autonome SkillForge"
    format = "INDIVIDUEL"
    dateDebut = $debut
    dateFin = $fin
    capaciteMax = 50
    penaliteParHeure = 5
}
$d = Post-Json "$api/defis" @{
    titre = "Quiz Java $tag"
    description = "Defi de demonstration"
    difficulte = "MOYEN"
    pointsMax = 100
    dateDebut = $debut
    dateLimite = $fin
    competitionId = $c.id
}
$null = Post-Json "$api/competitions/$($c.id)/generer-phases" @{
    nombreManches = 1
    maxDefisParManche = 1
}
$null = Post-Action "$api/defis/$($d.id)/publier"
$null = Post-Action "$api/competitions/$($c.id)/ouvrir"
$p = Post-Json "$api/participations" @{
    userId = "etudiant-demo-$tag"
    defiId = $d.id
}
$null = Post-Action "$api/competitions/$($c.id)/demarrer"
$null = Post-Action "$api/defis/$($d.id)/demarrer"
$null = Post-Action "$api/participations/$($p.id)/demarrer"
$null = Post-Action "$api/participations/$($p.id)/soumettre"
$score = Post-Json "$api/participations/$($p.id)/valider-score" @{ score = 85 }
$ranking = @(Invoke-RestMethod -Uri "$api/competitions/$($c.id)/classement")
if ($score.statut -ne "VALIDEE" -or [decimal]$score.scoreFinal -ne 85 -or $ranking.Count -ne 1 -or $ranking[0].rang -ne 1) {
    throw "Resultat metier inattendu."
}
$ranking | Format-Table rang,userId,scoreFinalTotal
Write-Host "OK - MS2/MySQL, competition, defi, manches, inscription, validation et classement." -ForegroundColor Green
Write-Host "Donnees creees : competition=$($c.id), defi=$($d.id), participation=$($p.id)."
