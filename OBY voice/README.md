# OBY Voice — work in progress

Hand-curated AI-generated voice lines for the OBY voice pack. **Ongoing: some parts are done, more work remains.**

- `voice samples/` — reference samples. `声音样本_oby_口胡日本bo.mp3` is the Japanese reference for cloning (gibberish speech, but the timbre is wanted); `oby_口胡日本bo` is its plain-text transcript/notes.
- `English line/` — English line takes (experiments in intonation/clarity).
- `Japanese line/` — Japanese clips cloned from the sample above with Irodori-TTS, using the current Japanese line format (`バッテリー残量<kana number>パーセント`, see `docs/VOICE_SCRIPTS.md`). Nine full 11-clip variants plus auditions are generated — see `Japanese line/README.md` for settings, WavLM similarity scores and pitch; best is `v7_seg_style3_s12345`.
- `packs/oby_ja.zip` — Importable VoltChime voice pack built from `v7_seg_style3_s12345` (id `oby_ja`, Japanese).

Not yet packaged into a voice pack, not bundled in the app.

## Generating the Japanese clips manually

Irodori-TTS is cloned locally at `tools/Irodori-TTS` (untracked; recreate with
`git clone https://github.com/Aratako/Irodori-TTS tools/Irodori-TTS`). The wrapper sets the
proxy (`127.0.0.1:2080`), keeps the venv/Python/uv/temp in `.local`, and uses the C-drive
HF cache for weights; the first run syncs a CPU-only Python 3.12 env.

```powershell
.\tools\voicegen\generate_oby_ja.ps1          # all levels (0..100)
.\tools\voicegen\generate_oby_ja.ps1 30       # just one level
```

The 4.8 GB fp32 model does **not** fit this 8 GB machine (loading crashed); run this on a
machine with more RAM.
