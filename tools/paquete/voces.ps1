# Dice cada texto de la lista con las voces de Windows: voces.ps1 lista.tsv carpeta
# En el texto, cada barra suelta (/, //, ///…) es un silencio de 140 ms.
param([string]$Lista, [string]$Carpeta)
$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory -Force $Carpeta | Out-Null
Add-Type -AssemblyName System.Runtime.WindowsRuntime
[Windows.Media.SpeechSynthesis.SpeechSynthesizer, Windows.Media.SpeechSynthesis, ContentType=WindowsRuntime] | Out-Null
[Windows.Storage.Streams.DataReader, Windows.Storage.Streams, ContentType=WindowsRuntime] | Out-Null
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and
  $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Wait-Op($op, $type) { $t = $asTask.MakeGenericMethod($type).Invoke($null, @($op)); $t.Wait(); $t.Result }
$voces = @{}
foreach ($v in [Windows.Media.SpeechSynthesis.SpeechSynthesizer]::AllVoices) { $voces[($v.DisplayName -replace 'Microsoft ', '')] = $v }
$n = 0
foreach ($linea in [IO.File]::ReadAllLines($Lista, [Text.Encoding]::UTF8)) {
  $id, $voz, $vel, $texto = $linea -split "`t"
  $s = New-Object Windows.Media.SpeechSynthesis.SpeechSynthesizer
  $s.Voice = $voces[$voz]
  $limpio = [regex]::Replace([Security.SecurityElement]::Escape($texto), ' (/+) ', { " <break time='$(140 * $args[0].Groups[1].Length)ms'/> " })
  $ssml = "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='es-ES'><prosody rate='$vel%'>$limpio</prosody></speak>"
  $st = Wait-Op ($s.SynthesizeSsmlToStreamAsync($ssml)) ([Windows.Media.SpeechSynthesis.SpeechSynthesisStream])
  $r = New-Object Windows.Storage.Streams.DataReader($st.GetInputStreamAt(0))
  $size = Wait-Op ($r.LoadAsync([uint32]$st.Size)) ([uint32])
  $b = New-Object byte[] $size
  $r.ReadBytes($b)
  [IO.File]::WriteAllBytes((Join-Path $Carpeta "$id.wav"), $b)
  $s.Dispose()
  $n++
}
"$n voces"
