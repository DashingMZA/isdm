# Translating ISDM

Thank you for helping translate ISDM! ISDM's texts are translated on **Weblate**. You sign in, translate in the
browser, and Weblate sends the result to this repository as a pull request. You don't need git, and you
don't need to send files to anyone.

**Translation hosting is being set up. Until then, open an issue at https://github.com/yourbossdonpely/ISDM/issues if you want to help translate.**

## Where the translations stand

`bash source/packaging/tools/translation-audit.sh` prints the coverage of every
language against `en.txt` (734 keys). The short version, 2026-12-01:

| Coverage | Languages |
|---|---|
| 95% | `ko` |
| 58–64% | most languages (`de`, `fr`, `es`, `ru`, `pt-br`, `zh-cn`, `zh-tw`, `tr`, `hr`, …) |
| 12% | `ja` |
| 3% or less | `am`, `kn`, `ta`, `si` |

A key a file lacks shows in English, so these are usable — they simply have
English gaps. The `--fail-under PCT` flag turns the audit into a gate (not wired
into CI yet; the numbers above are the reason).

### Getting Weblate live

1. Create the Weblate project (free for libre projects) and add this repository
   as a hosted component pointing at `source/isdm-app/src/main/resources/lang/`.
2. Set English as the source language and `en.txt` as the base file.
3. Enable Weblate's own checks (placeholders, duplicate keys, UTF-8) — they
   mirror the build-time `LanguageFilesTest`.
4. Turn on automatic translation of untranslated keys from English (optional).
5. Replace the "being set up" line above with the project link, then update
   `guide/app-build.md`.

## Translating on Weblate

1. Open the project and sign in. You can use a GitHub, Google or email account.
2. Pick your language. If it isn't listed, choose **Start new translation**.
3. Translate. Weblate shows the English text, any notes, and (for many texts) a screenshot of where the text
   appears in ISDM.
4. Your work is saved as you go. Weblate collects everyone's changes and opens a pull request here. Once its
   checks pass, the maintainer merges it, and it ships with the next ISDM release.

## Rules for a good translation

- **Keep the placeholders exactly.** Placeholders are filled in by ISDM when the text is shown:
  - `%s`, `%d` and `%1$s`: you may move them inside the sentence, but every one must stay.
    `%2$s ... %1$s` lets you swap their order.
  - `%free%`, `%needed%`, `%folder%`, `%total%`: these are names, so don't translate them.
  - `%%` is a literal percent sign.

  If a placeholder is missing or changed, the automatic check fails, and ISDM shows that text in English.
- **`LANGUAGE_NAME`** is the name of your language as it appears in ISDM's language list, for example
  `Deutsch (German)`.
- **Keep it short where English is short.** Menu items, buttons and column headers have limited room.
- An untranslated text shows in English. It is fine to translate a language a bit at a time.

## See your translation in ISDM before it ships

You can load your work into your installed copy of ISDM and see exactly how it looks.

1. On Weblate, open your language and choose **Files → Download translation**. You'll get a file like
   `de.txt`.
2. In ISDM, open **Settings → General → Translation files → Open folder**. The folder is:
   - Windows: `%LOCALAPPDATA%\isdm-app\lang\`
   - macOS: `~/Library/Application Support/isdm-app/lang/`
   - Linux: `~/.local/share/isdm-app/lang/`
3. Put the file in that folder. Keep its name: it must be the language code, like `de.txt` or `pt-br.txt`.
4. If it's a new language, pick it in **Settings → General → Language**. Then restart ISDM.

A file in this folder takes priority over the translation built into ISDM. Any text it doesn't contain still
comes from the built-in translation, or from English. A half-finished file is fine.

To go back to the built-in translation, delete the file from the folder and restart ISDM.

## The files

- `isdm-app/src/main/resources/lang/en.txt` is the English text. It holds every key.
- `isdm-app/src/main/resources/lang/<code>.txt` holds one file per language, in `java.util.Properties`
  format and saved as UTF-8. Weblate writes these files; please don't send translation pull requests
  or edited files directly, as they conflict with Weblate's changes. Use Weblate for every change.

Every Weblate pull request that touches these files is checked automatically. The check confirms that
each file:

- is valid UTF-8;
- uses only keys that exist in `en.txt`;
- has no duplicate keys;
- has the same placeholders as English;
- sets `LANGUAGE_NAME`.
