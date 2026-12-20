# Manually generate OBY English line clips from the English voice sample with Kyutai Pocket TTS.
# Output defaults to "voice-material/OBY voice/English line/<variant>/en_<level>.mp3" (0%..100%, uniform lines;
# 100% is "Battery at one hundred percent.", no charging variant).
#
# Usage:
#   .\tools\voicegen\generate_oby_en.ps1                        # all levels 0..100
#   .\tools\voicegen\generate_oby_en.ps1 30 100                 # only 30% and 100%
#   .\tools\voicegen\generate_oby_en.ps1 --variant v2 --seed 777 --ref-seconds 20
param([Parameter(ValueFromRemainingArguments = $true)][string[]]$Rest)

$rest = @('..\voicegen\pocket_generate_en.py') + @($Rest)
& (Join-Path $PSScriptRoot 'pocket.ps1') @rest
exit $LASTEXITCODE
