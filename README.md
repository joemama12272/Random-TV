# Random TV prototype

For CloudStream 4.9.1. Keep your compatible provider installed. Only use media you are authorised to access. No independent streaming sources are supplied.

Upload all files and directories in this package to the root of the public `joemama12272/Random-TV` GitHub repository. Preserve the `.github` folder. GitHub Actions builds and publishes the extension to `builds`; no PC Android SDK needed. Under Settings > Actions > General, enable Actions and read/write workflow permissions if needed. If no automatic run starts, use Actions > Build Random TV > Run workflow.

Install only after the build and publish steps succeed:
https://raw.githubusercontent.com/joemama12272/Random-TV/builds/repo.json

Edit `shows.txt` on your default branch using the GitHub editor. Changes are read on each episode selection. Network failures use built-in defaults. Season ranges are inclusive and comma-separated ranges are supported.

Current Shows // (Seasons)
Family G // 1-12

Malcolm in the M // 1-3

T Simpsons // 1-20

Everybody H Chris // 1-3



Select Random TV in CloudStream, open Random Episode and press Play. Each configured show is equally likely if all are available. The tile is presented as a movie, so keep movie content enabled. This prototype is not compiled or device-tested; exact provider compatibility, repeat selection and playback still require testing. The build uses the upstream TestPlugins master template and its pre-release API, not a verified 4.9.1 SDK. If the workflow fails, inspect its log. For later extension code updates increment `version` in RandomTV/build.gradle.kts.
