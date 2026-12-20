# Manually generate Regal Monarch English line clips from the reference sample with Kyutai Pocket TTS.
# Output defaults to "voice-material/Regal Monarch voice/English line/<variant>/en_<level>.mp3" (0%..100%, uniform
# lines; 100% is "Battery at one hundred percent.", no charging variant).
#
# Usage:
#   .\tools\voicegen\generate_regal_monarch_en.ps1                        # all levels 0..100
#   .\tools\voicegen\generate_regal_monarch_en.ps1 30 100                 # only 30% and 100%
#   .\tools\voicegen\generate_regal_monarch_en.ps1 --variant v2 --seed 777 --ref-seconds 20
param([Parameter(ValueFromRemainingArguments = $true)][string[]]$Rest)

$repoRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$rest = @(
  '..\voicegen\pocket_generate_en.py',
  '--ref-file', (Join-Path $repoRoot 'voice-material\Regal Monarch voice\voice samples\the-regal-monarch_original_voiceSample.m4a'),
  '--ref-name', 'regal_monarch',
  '--out-root', (Join-Path $repoRoot 'voice-material\Regal Monarch voice\English line')
) + @($Rest)
& (Join-Path $PSScriptRoot 'pocket.ps1') @rest
exit $LASTEXITCODE
