# Manually generate OBY Japanese line clips from the voice samples with Irodori-TTS.
# Output defaults to "voice-material/OBY voice/Japanese line/plain_rf40/ja_<level>.wav".
#
# Usage:
#   .\tools\voicegen\generate_oby_ja.ps1                         # all levels, plain RF clone
#   .\tools\voicegen\generate_oby_ja.ps1 30 80                   # only 30% and 80%
#   .\tools\voicegen\generate_oby_ja.ps1 --variant v2_playful --tag "[playful, teasing]"
#   .\tools\voicegen\generate_oby_ja.ps1 --ref en --variant v5_enref
#   .\tools\voicegen\generate_oby_ja.ps1 --model mf --steps 4 --variant mf_plain
#
# Needs enough free RAM for the ~4.8 GB fp32 model (works on 16 GB; 8 GB crashed).
# Existing clips are skipped unless --force is passed.
param([Parameter(ValueFromRemainingArguments = $true)][string[]]$Rest)

$rest = @('..\voicegen\irodori_generate_ja.py') + @($Rest)
& (Join-Path $PSScriptRoot 'irodori.ps1') @rest
exit $LASTEXITCODE
