# Release 0.1.0: install and update from the own repository (2026-12-24)

PhpStorm 2026.3.1 on macOS with its own config folders, started as a temporary app starter: no welcome
or project window, only one borderless window off screen that showed the Plugins page. Repository
address: `https://github.com/MagicalWig34653/jetbrains-visual-inspector/releases/latest/download/updatePlugins.xml`.
The yellow caption and the frames were added afterwards.

| File | Check here |
| --- | --- |
| `1-offered-light.png`, `1-offered-dark.png` | The search lists Visual Inspector 0.1.0 under the repository address |
| `2-update-offered-light.png` | A 0.0.9 test build (the released ZIP with only the version lowered) is offered 0.0.9 → 0.1.0 |
| `3-updated-dark.png` | After update and restart version 0.1.0 is installed |

| Step | How it was run | Result |
| --- | --- | --- |
| Address | `curl -L` | HTTP 200, well-formed XML, version 0.1.0 |
| Install from the repository | `phpstorm installPlugins <id> <address>` | Downloaded from the release into the plugin folder |
| Install button on the Plugins page | Pressed in the window | Downloaded, button turned to "Installed"; the restart dialog was not driven |
| Update | `phpstorm update`, then a normal start | `Loaded custom plugins: Visual Inspector (…, 0.1.0)` |

A fresh profile holds a third-party plugin back until the user accepts it ("third-party privacy notice is
not accepted"); in the test profile the consent was set by removing `alien_plugins.txt`. WebStorm was not
run by hand; the Plugin Verifier in the release run covers it.
