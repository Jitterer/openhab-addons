# Tedee Binding

The Tedee binding integrates Tedee devices through either the Tedee Cloud API or the REST API exposed by a Tedee
Bridge in the local network.  
[Tedee Binding - JAR file (v1.0.0 beta)](https://github.com/Jitterer/openhab-addons/releases/tag/v1.0.0-beta)

## Quick explaination
#### Cloud REST API
1. Add a Tedee Bridge - Cloud REST API and set your Personal Access Token (apiToken).
2. Wait until this cloud bridge is ONLINE.
3. Add auto-discovered locks, keypads, and bridge devices within the inbox (they bind only to this cloud bridge).

#### Local REST API
1. Enable the local Bridge API in the Tedee app and create a local API token.
2. Add a Tedee Bridge - Local REST API and set apiRoot (e.g. http://192.168.1.10/v1.0) plus apiToken.
3. Wait until this local bridge is ONLINE.
4. Add auto-discovered locks from the inbox (they bind only to this local bridge; keypads are not available locally).

#### FYI:
Cloud API and Local API brdige/things are separate but can run in parallel.
The same physical lock may therefore appear once below each configured connection.

## Supported Things

- `bridge` — **Tedee Bridge - Cloud REST API**: Tedee Cloud account connection.
- `lock` — **Tedee Smart Lock - Cloud REST API**: cloud-connected smart lock.
- `keypad` — **Tedee Keypad - Cloud REST API**: cloud-connected keypad.
- `gateway` — **Tedee Bridge Device - Cloud REST API**: physical Tedee Bridge represented through the cloud
  account.
- `local-bridge` — **Tedee Bridge - Local REST API**: direct connection to one physical Tedee Bridge.
- `local-lock` — **Tedee Smart Lock - Local REST API**: lock paired with a local Bridge.



## Tedee Bridge - Cloud REST API Configuration

Add a **Tedee Bridge - Cloud REST API** (`bridge`) Thing manually.
After it is online, discovery adds locks, keypads and physical Bridges to the Inbox.

| Name | Type | Default | Description |
| --- | --- | --- | --- |
| `apiToken` | text | N/A | Personal Access Token created in the Tedee portal. |
| `apiRoot` | text | `https://api.tedee.com/api/V37/my` | Root URL of the Tedee My API. |
| `refreshInterval` | integer | `60` | Device refresh interval in seconds. |

## Tedee Bridge - Local REST API Configuration

Enable the Bridge API according to the Tedee Bridge API documentation and create its API token. It can be done on your smartphone within the Tedee App.
Then add a **Tedee Bridge - Local REST API** (`local-bridge`) Thing manually.
A discovery scan adds every lock paired with that Bridge as a **Tedee Smart Lock (Local REST API)**
(`local-lock`).

| Name | Type | Default | Description |
| --- | --- | --- | --- |
| `apiRoot` | text | N/A | Full local URL including API version, for example `http://192.168.1.10/v1.0`. |
| `apiToken` | text | N/A | Local Bridge API token sent in the HTTP `api_token` header. |
| `encryptedToken` | boolean | `false` | Enable when Encrypted Token is enabled for the Bridge API in the Tedee app. |
| `refreshInterval` | integer | `10` | Local lock refresh interval in seconds. |

With `encryptedToken` enabled, every request sends `SHA-256(token + timestamp) + timestamp` instead of the plain
token. The timestamp uses epoch milliseconds, so the openHAB host clock must be synchronized with the Bridge.

The binding polls `GET /bridge` and `GET /lock`.
It does not configure the optional `/callback` webhooks.

## Lock Configuration

Lock IDs are populated by discovery.
The unlock `mode` defaults to `4` and is sent as a query parameter to the Cloud API or as the `mode` HTTP header to
the local API.
Available values are `0` (default), `2` (force), `3` (without auto pull), and `4` (unlock or pull).

## Cloud Channels

### Lock

| Channel | Type | Description |
| --- | --- | --- |
| `state` | Switch | Locks with `ON` and unlocks with `OFF`. |
| `lock-state` | String | Detailed Tedee lock state. |
| `door-state` | String | State of a paired door sensor. |
| `battery-level` | Number:Dimensionless | Battery level in percent. |
| `is-charging` | Switch | Whether the lock battery is charging. |
| `pull-spring` | Switch | Pulls the spring. |
| `is-connected` | Contact | `OPEN` when connected and `CLOSED` when disconnected. |

### Keypad

| Channel | Type | Description |
| --- | --- | --- |
| `battery-level` | Number:Dimensionless | Battery level in percent. |
| `is-connected` | Contact | Cloud connection state. |
| `connected-lock-name` | String | Name of the lock connected to the keypad. |

### Physical Bridge

| Channel | Type | Description |
| --- | --- | --- |
| `is-connected` | Contact | Cloud connection state. |

## Local Channels

The `local-bridge` provides `cloud-connected`, which shows whether the physical Bridge reports a cloud connection.
Its openHAB Thing status independently represents whether the local HTTP API is reachable.

The `local-lock` provides these channels:

| Channel | Type | Description |
| --- | --- | --- |
| `state` | Switch | Locks with `ON` and unlocks with `OFF`. |
| `lock-state` | String | Local lock state, including `Unpulling`. |
| `door-state` | String | State of a paired door sensor. |
| `battery-level` | Number:Dimensionless | Battery level; API value `255` is reported as undefined. |
| `is-charging` | Switch | Charging state. |
| `pull-spring` | Switch | Pulls the spring. |
| `is-connected` | Contact | Bluetooth connection to the Bridge. |
| `jammed` | Switch | Whether the lock mechanism is jammed. |
| `rssi` | Number | Bluetooth RSSI in dB. |
| `firmware-version` | String | Lock firmware version. |
| `auto-lock-enabled` | Switch | Auto-lock setting. |
| `auto-lock-delay` | Number | Auto-lock delay in seconds. |
| `auto-lock-implicit-enabled` | Switch | Implicit auto-lock setting. |
| `auto-lock-implicit-delay` | Number | Implicit auto-lock delay in seconds. |
| `pull-spring-enabled` | Switch | Pull-spring setting. |
| `pull-spring-duration` | Number | Pull-spring duration in seconds. |
| `auto-pull-spring-enabled` | Switch | Automatic pull-spring setting. |
| `postponed-lock-enabled` | Switch | Postponed-lock setting. |
| `postponed-lock-delay` | Number | Postponed-lock delay in seconds. |
| `button-lock-enabled` | Switch | Lock-by-button setting. |
| `button-unlock-enabled` | Switch | Unlock-by-button setting. |

Settings channels are read-only because the local API specification exposes them only through `GET /lock`.
