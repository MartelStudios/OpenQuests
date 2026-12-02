# Reporting a problem

The maintainers read the issue without the conversation: put in it everything needed to
reproduce the problem. Show the user the full issue before they open it.

## Kind

Pick one, it starts the title:

- `[author skill]`: this skill misled you. A doc, schema, example or rule says one thing and the
  server does another, or the skill lacks a case it should cover.
- `[mod bug]`: the mods misbehave on assets that match the docs (crash, wrong progress, a
  validator refusing a valid asset).
- `[mod feature]`: what the user wants needs a feature the mods lack.

Title: `<kind> <what fails, in a few words>`, for example
`[mod bug] Deliver quest does not count items carried in the hotbar`.

## Body

```markdown
Reported with the openquests-author skill.

## Request
<what the user asked for, in their words, translated to English if needed>

## Expected / actual
<what should happen, what happens instead>

## Versions
- openquests-author: <version in .claude-plugin/plugin.json, two folders above this skill>
- Hytale server: <"Version:" in the server log's "Booting up HytaleServer" line, or ask>
- Mods: <name and version of each OpenQuests, OpenDialogues, OpenQuestsDialogues and bridge
  JAR in the server's mods folder, or the user's answer>

## Assets
<each asset involved, as JSON, with its path under Server/>

## Validation output
<the preflight or server lines that show the problem, exact, with the first error first>

## Tried
<what you changed and what each attempt gave>
```

Leave out what does not apply. Never include secrets, IP addresses, player names other than the
reporter's, or local paths holding a user name: write `<pack>/Server/...` instead.

## Link

URL-encode the title and the body:

```
https://github.com/MartelStudios/OpenQuests/issues/new?title=<title>&body=<body>
```

A link longer than about 8000 characters fails to open. Then keep only the title and the
`Request` section in the link, and give the user the full body to paste in the issue.
