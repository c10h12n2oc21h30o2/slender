# Lo que entiende el reconocedor de Windows en cada voz: escucha.ps1 frases.tsv carpeta-de-wavs [trozo-del-nombre…]
# frases.tsv: nombre del wav, tabulador, lo que tiene que decir. Escribe nombre, acierto, confianza y lo entendido.
param([string]$Frases, [string]$Carpeta, [string]$Grupo = '.')
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Speech
$filas = [IO.File]::ReadAllLines($Frases, [Text.Encoding]::UTF8) | ForEach-Object { , ($_ -split "`t") }
$info = [System.Speech.Recognition.SpeechRecognitionEngine]::InstalledRecognizers() | Where-Object { $_.Culture.Name -eq 'es-ES' }
$motor = New-Object System.Speech.Recognition.SpeechRecognitionEngine($info)
$todas = New-Object System.Speech.Recognition.Choices
$filas | ForEach-Object { $_[1] } | Sort-Object -Unique | ForEach-Object { $todas.Add($_) }
$gb = New-Object System.Speech.Recognition.GrammarBuilder
$gb.Culture = $info.Culture
$gb.Append($todas)
$motor.LoadGrammar((New-Object System.Speech.Recognition.Grammar($gb)))
# que diga siempre la que más se parece, aunque no esté seguro
$motor.UpdateRecognizerSetting('CFGConfidenceRejectionThreshold', 0)
$motor.BabbleTimeout = [TimeSpan]::Zero
$salida = New-Object Text.StringBuilder
foreach ($f in $filas) {
  if ($f[0] -notmatch $Grupo) { continue }
  $ruta = Join-Path $Carpeta ($f[0] + '.wav')
  $motor.SetInputToWaveFile($ruta)
  $r = $motor.Recognize()
  $dice = if ($r) { $r.Text } else { '-' }
  $conf = if ($r) { $r.Confidence } else { 0 }
  [void]$salida.AppendLine(('{0}{4}{1}{4}{2:0.00}{4}{3}' -f $f[0], [int]($dice -eq $f[1]), $conf, $dice, "`t"))
}
[Console]::OutputEncoding = [Text.Encoding]::UTF8
$salida.ToString()
