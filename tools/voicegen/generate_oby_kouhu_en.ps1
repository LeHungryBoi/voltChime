# Manually generate the Cross Synthesis English version of the OBY Japanese v7 voice with Kyutai Pocket TTS.
# Builds a 16.44 s voice prompt by concatenating six OBY v7 Japanese clips (ja_0/20/40/60/80/100,
# regenerated from the clean watermark-free reference), then clones it to the English battery lines. Output defaults to
# "voice-material/OBY voice/English line/<variant>/en_<level>.mp3" (0%..100%, uniform lines; 100% is
# "Battery at one hundred percent.", no charging variant).
#
# Usage:
#   .\tools\voicegen\generate_oby_kouhu_en.ps1                        # all levels 0..100
#   .\tools\voicegen\generate_oby_kouhu_en.ps1 30 100                 # only 30% and 100%
#   .\tools\voicegen\generate_oby_kouhu_en.ps1 --variant v2 --seed 777
param([Parameter(ValueFromRemainingArguments = $true)][string[]]$Rest)

$repoRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
if (-not (Test-Path (Join-Path $repoRoot 'tools\pocket-tts\pyproject.toml'))) {
  Write-Error "pocket-tts submodule is not checked out at $repoRoot\tools\pocket-tts. Run: git submodule update --init --depth 1 tools/pocket-tts"
  exit 1
}

$clipDir = Join-Path $repoRoot 'voice-material\OBY voice\Japanese line\v7_seg_style3_s12345'
$clips = @('ja_0.mp3', 'ja_20.mp3', 'ja_40.mp3', 'ja_60.mp3', 'ja_80.mp3', 'ja_100.mp3')
$refDir = Join-Path $repoRoot 'tools\pocket-tts\.local\work\ref'
New-Item -ItemType Directory -Force -Path $refDir | Out-Null
$ref = Join-Path $refDir 'oby_kouhu_ref.wav'
$list = Join-Path $refDir 'oby_kouhu_ref.concat.txt'
$lines = foreach ($clip in $clips) { "file '" + ((Join-Path $clipDir $clip) -replace '\\', '/') + "'" }
Set-Content -LiteralPath $list -Value $lines -Encoding ASCII
& ffmpeg -y -loglevel error -f concat -safe 0 -i $list -ac 1 -ar 24000 -c:a pcm_s16le $ref
$ffmpegExit = $LASTEXITCODE
Remove-Item -LiteralPath $list -Force -ErrorAction SilentlyContinue
if ($ffmpegExit -ne 0) {
  Write-Error 'Failed to build the OBY v7 reference WAV with ffmpeg.'
  exit 1
}

$rest = @(
  '..\voicegen\pocket_generate_en.py',
  '--ref-file', $ref,
  '--ref-name', 'oby_kouhu',
  '--ref-seconds', '17',
  '--ref-source', 'voice-material/OBY voice/Japanese line/v7_seg_style3_s12345 (ja_0/20/40/60/80/100 concatenated)',
  '--out-root', (Join-Path $repoRoot 'voice-material\OBY voice\English line'),
  '--variant', 'kouhu_pocket_v1',
  '--prefix', 'en'
) + @($Rest)
& (Join-Path $PSScriptRoot 'pocket.ps1') @rest
exit $LASTEXITCODE
