# Manually generate the OBY Japanese line clips from the reference sample with Irodori-TTS.
# Output: "OBY voice/Japanese line/ja_<level>.wav" (0, 10, ..., 100).
#
# Usage:
#   .\tools\voicegen\generate_oby_ja.ps1            # all levels
#   .\tools\voicegen\generate_oby_ja.ps1 30 80      # only 30% and 80%
#
# Needs enough free RAM to hold the ~4.8 GB fp32 model (this 8 GB machine crashed; use a
# bigger-RAM machine). Existing level wavs are skipped, so reruns resume where they stopped.
param([int[]]$Levels = @())

$rest = @('..\voicegen\irodori_generate_ja.py') + @($Levels | ForEach-Object { "$_" })
& (Join-Path $PSScriptRoot 'irodori.ps1') @rest
exit $LASTEXITCODE
