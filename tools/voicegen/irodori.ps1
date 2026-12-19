# Run Irodori-TTS commands with the Python env, uv cache, temp and other state kept in
# tools/Irodori-TTS/.local, and the ~4.9 GB HF model cache in the default C-drive HF cache.
# First run bootstraps uv / Python 3.12 / the CPU venv as needed.
#
# Usage:  .\tools\voicegen\irodori.ps1 infer.py --help
#         .\tools\voicegen\generate_oby_ja.ps1 30
param([Parameter(ValueFromRemainingArguments = $true)][string[]]$Rest)

$repo = Join-Path (Split-Path $PSScriptRoot -Parent) 'Irodori-TTS'
if (-not (Test-Path (Join-Path $repo 'pyproject.toml'))) {
  Write-Error "Irodori-TTS is not cloned at $repo. Run: git clone https://github.com/Aratako/Irodori-TTS `"$repo`""
  exit 1
}
$repo = (Resolve-Path $repo).Path
$local = Join-Path $repo '.local'
foreach ($d in 'uv-cache', 'python', 'python-bin', 'tools', 'torch', 'tmp', 'xdg') {
  New-Item -ItemType Directory -Force -Path (Join-Path $local $d) | Out-Null
}

$env:UV_CACHE_DIR = Join-Path $local 'uv-cache'
$env:UV_PYTHON_INSTALL_DIR = Join-Path $local 'python'
$env:UV_PYTHON_BIN_DIR = Join-Path $local 'python-bin'
$env:UV_TOOL_DIR = Join-Path $local 'tools'
$env:UV_TOOL_BIN_DIR = Join-Path $local 'tools\bin'
$env:UV_PROJECT_ENVIRONMENT = Join-Path $repo '.venv'
$env:HF_HOME = Join-Path $env:USERPROFILE '.cache\huggingface'
$env:XDG_CACHE_HOME = Join-Path $local 'xdg'
$env:TORCH_HOME = Join-Path $local 'torch'
$env:TMP = Join-Path $local 'tmp'
$env:TEMP = Join-Path $local 'tmp'
$env:PYTHONPATH = $repo
$env:HTTP_PROXY = 'http://127.0.0.1:2080'
$env:HTTPS_PROXY = 'http://127.0.0.1:2080'
# Plain HTTP download is much faster than Xet ranged transfers through the local proxy.
$env:HF_HUB_DISABLE_XET = '1'
# Optional HF token kept outside the repo, read at runtime only (never stored/committed).
$tokenFile = 'D:\_Utils\_Token\api_key\hugging-face token r.txt'
if (Test-Path -LiteralPath $tokenFile) {
  $env:HF_TOKEN = (Get-Content -LiteralPath $tokenFile -Raw).Trim()
}

# Keep a current uv binary inside .local (system uv 0.5.9 is too old to read uv.lock).
$uvBinDir = Join-Path $local 'tools\bin'
$localUv = Join-Path $uvBinDir 'uv.exe'
if (-not (Test-Path $localUv)) {
  $zip = Join-Path $local 'tmp\uv-latest.zip'
  curl.exe -L -s -m 180 -x $env:HTTP_PROXY -o $zip 'https://github.com/astral-sh/uv/releases/latest/download/uv-x86_64-pc-windows-msvc.zip'
  if (-not (Test-Path $zip)) { Write-Error 'Failed to download uv'; exit 1 }
  Expand-Archive -LiteralPath $zip -DestinationPath $uvBinDir -Force
}
$env:PATH = "$uvBinDir;$env:PATH"

Push-Location $repo
try {
  if (-not (Test-Path (Join-Path $repo '.venv\Scripts\python.exe'))) {
    Write-Host 'Setting up Irodori-TTS CPU environment (first run)...'
    & $localUv sync --extra cpu
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
  }
  & $localUv run --no-sync python @Rest
  exit $LASTEXITCODE
} finally {
  Pop-Location
}
