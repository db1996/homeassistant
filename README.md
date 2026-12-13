# View the full docs here:

[https://db1996.github.io/homeassistant_runelite_docs/](https://db1996.github.io/homeassistant_runelite_docs/)

See [CHANGELOG.md](CHANGELOG.md) for what changed in each version.


## Install RuneLite plugin

1. Install the plugin from the RuneLite Plugin Hub.
2. Create a Long-Lived Access Token in Home Assistant (Profile → Long-Lived Access Tokens).
3. Open the plugin's settings in RuneLite and set:
   - **Home Assistant Base URL** (e.g. `http://homeassistant.local:8123`)
   - **Home Assistant token** (long-lived access token)
4. Enable the events / entities you want the plugin to send (see the plugin Options page).
