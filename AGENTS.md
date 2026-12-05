# Tedee Binding — Kontext für die Weiterentwicklung

Gilt für `bundles/org.openhab.binding.tedee` (Binding-ID `tedee`, openHAB `5.3.0-SNAPSHOT`, Java 21, EPL-2.0).
Repo-weite Regeln (Spotless, Importreihenfolge, keine `*_xx.properties`, Review-Checkliste) stehen in der Root-`AGENTS.md` und werden hier nicht wiederholt.
Nutzerdoku: `bundles/org.openhab.binding.tedee/README.md`. Kanäle und Config-Parameter stehen in `src/main/resources/OH-INF/thing/thing-types.xml`.

Dieser Checkout hat unter `bundles/` nur dieses Binding. `bundles/pom.xml`, `features/` und `itests/` fehlen. Der Parent `org.openhab.addons.reactor.bundles:5.3.0-SNAPSHOT` muss auflösbar sein, bevor Maven im Binding-Ordner läuft.

## Zwei getrennte Anbindungen

Dieselben physischen Tedee-Geräte hängen an zwei unabhängigen openHAB-Stacks. Beide dürfen parallel laufen. Dieselbe Schloss kann deshalb zweimal als Thing existieren. IDs, Thing-UIDs und Handler-Registries sind pro Bridge getrennt.

| openHAB-Thing | Bedeutung | Kinder |
| --- | --- | --- |
| `bridge` | Cloud-Account, nicht das Gerät. Default `https://api.tedee.com/api/V37/my` | `lock`, `keypad`, `gateway` |
| `gateway` | physische Tedee Bridge, nur über die Cloud gesehen | — |
| `local-bridge` | LAN-REST genau einer Bridge, z. B. `http://192.168.1.10/v1.0` | `local-lock` |

Lokal gibt es keine Keypads und kein Gateway-Thing. `TedeeLocalApiClient.getLock(id)` existiert und wird vom Poll nicht benutzt.

## C4

### Kontext

```mermaid
C4Context
    title Tedee Binding — Systemkontext
    Person(user, "openHAB-Nutzer", "Items, Regeln, Inbox")
    System(oh, "openHAB Runtime", "Things, Channels, Discovery")
    System_Ext(cloud, "Tedee Cloud My API", "HTTPS, Personal Access Token")
    System_Ext(lan, "Tedee Bridge", "lokale REST-API im LAN")
    System_Ext(device, "Schloss und Keypad", "Bluetooth an der Bridge")

    Rel(user, oh, "steuert und beobachtet")
    Rel(oh, cloud, "pollt und schaltet", "Authorization: PersonalKey")
    Rel(oh, lan, "pollt und schaltet", "Header api_token")
    Rel(lan, cloud, "eigene Cloud-Verbindung der Bridge")
    Rel(lan, device, "Bluetooth")
    Rel(cloud, device, "über die jeweilige Bridge")
```

### Container

Kind-Handler sind keine eigenen Container. Sie registrieren sich mit der numerischen Geräte-ID an ihrer Bridge. Die Bridge schreibt Zustände in die Kinder. Die Kinder senden Befehle über `getClient()` der Bridge.

```mermaid
C4Container
    title Tedee Binding — Container
    Person(user, "openHAB-Nutzer")
    Container_Boundary(binding, "org.openhab.binding.tedee") {
        Container(factory, "TedeeHandlerFactory", "OSGi DS", "ein Handler je ThingTypeUID")
        Container(cloudH, "TedeeBridgeHandler", "Java", "Cloud-Poll und Kind-Registries")
        Container(cloudApi, "TedeeCloudApiClient", "HttpURLConnection, Gson", "Envelope success/result")
        Container(localH, "TedeeLocalBridgeHandler", "Java", "lokaler Poll und Lock-Registry")
        Container(localApi, "TedeeLocalApiClient", "HttpURLConnection, Gson", "nacktes JSON, optional SHA-256-Token")
        Container(disc, "Discovery", "OSGi PROTOTYPE", "Inbox je Bridge")
    }
    System_Ext(cloud, "Tedee Cloud API")
    System_Ext(lan, "Tedee Bridge REST")

    Rel(user, factory, "legt Things an")
    Rel(factory, cloudH, "bridge, lock, keypad, gateway")
    Rel(factory, localH, "local-bridge, local-lock")
    Rel(cloudH, cloudApi, "nutzt")
    Rel(localH, localApi, "nutzt")
    Rel(cloudH, disc, "TedeeDeviceDiscoveryService")
    Rel(localH, disc, "TedeeLocalDeviceDiscoveryService")
    Rel(cloudApi, cloud, "GET und POST")
    Rel(localApi, lan, "GET und POST")
```

## Verhalten

Polling only. Die optionale lokale Route `/callback` wird nicht verwendet.

| | Cloud | Lokal |
| --- | --- | --- |
| Auth | `Authorization: PersonalKey <token>` | Header `api_token`. Mit `encryptedToken`: `hex(SHA-256(token + epochMillis)) + epochMillis`. Host-Uhr muss zur Bridge passen. |
| Body | `{success, result, errorMessages}` | JSON direkt. Fehlerfelder `error-description` und optional `error-code`. |
| Unlock-`mode` | Query `?mode=` | HTTP-Header `mode` |
| Poll | `GET lock`, `GET keypad`, `GET bridge` | `GET bridge` und `GET lock` (Liste) |
| Intervall | konfigurierter Wert nur wenn `> 10`, sonst 60 s. Erster Poll nach 5 s. XML-Minimum ist 10, der Code behandelt 10 damit wie 60. | `max(5, refreshInterval)`, Default 10 s, erster Poll nach demselben Intervall |
| Timeouts | connect 10 s, read 15 s | connect 5 s, read 10 s |
| Verbunden | `isConnected` Boolean | Integer `isConnected == 1` |
| Bridge-Status | Erreichbarkeit der Cloud | Erreichbarkeit der lokalen HTTP-API. Kanal `cloud-connected` ist separat: OPEN nur wenn `GET /bridge` `isConnected == 1` liefert. |

Befehle am Schloss, beide Stacks: `state` ON sperrt, OFF entsperrt mit `mode` (Default 4). `pull-spring` ON zieht die Falle und setzt den Kanal nach 2 s selbst auf OFF. Danach wird `lock-state` optimistisch auf `Locking`, `Unlocking` oder `Pulling` gesetzt. Fehler werden nur geloggt, der Thing bleibt online. Der nächste Poll überschreibt `lock-state`.

Der Switch `state` wird nur bei `Locked` auf ON und bei `Unlocked` auf OFF gesetzt. `Pulled`, `SemiLocked` und Übergangszustände lassen ihn stehen.

`RefreshType`: Cloud-Schloss ignoriert ihn. Keypad, Gateway und `local-lock` stoßen einen Poll an. `handleCommand` der Cloud-Bridge ist leer. Jeder Command an der `local-bridge` pollt.

Lock-Codes in `TedeeLockHandler.mapLockState`: 0 Uncalibrated, 1 Calibrating, 2 Unlocked, 3 SemiLocked, 4 Unlocking, 5 Locking, 6 Locked, 7 Pulled, 8 Pulling, 18 Updating, sonst Unknown. Lokal mappt `TedeeLocalLockHandler` zusätzlich 255 auf Unpulling. Door: 0 NotPaired, 1 Disconnected, 2 Opened, 3 Closed, 4 Uncalibrated, sonst Unknown.

Unlock-Modi: 0 Default, 2 Force, 3 Without auto pull, 4 Unlock or pull.

Lokal sind Flags Integer 0/1, in der Cloud Booleans. Batterie 255 gibt es nur lokal und wird `UnDefType.UNDEF`. Die Settings-Kanäle von `local-lock` sind read-only.

`is-connected` ist ein Contact: OPEN verbunden, CLOSED getrennt. Der Thing-Status der Kinder folgt demselben Flag (ONLINE bzw. OFFLINE `COMMUNICATION_ERROR`).

Discovery läuft im Hintergrund alle 300 s, Start nach 3 s, Scan-Timeout 15 s. Thing-UID ist Thing-Typ plus Bridge-UID plus numerische ID. Representation-Property ist `lockId`, `keypadId` oder `gatewayId`. Ein Keypad erhält zusätzlich die Property `connectedLockId`. Der angezeigte Schlossname kommt aus der Lock-Liste, nicht aus dem Keypad-DTO.

Properties aus dem Poll: lokale Bridge `serialNumber`, `firmwareVersion`, `wifiVersion`, `ssid`. Lokales Schloss `serialNumber`, `firmwareVersion`, `deviceType`.

Meldungen der Cloud-Bridge und des Cloud-Schlosses sind deutsch, der lokale Stack ist englisch.

## Codekarte

Paket `org.openhab.binding.tedee.internal`. Keine öffentliche API. `TedeeHandlerFactory` ist die Binding-DS-Komponente (`configurationPid=binding.tedee`). Die Discovery-Services kommen über `getServices()` der jeweiligen Bridge und haben Scope `PROTOTYPE`.

| Ort | Änderung, wenn … |
| --- | --- |
| `TedeeBindingConstants` | Thing-Typ, Channel-ID oder Config-Key dazukommt |
| `config.*` | ein XML-Parameter dazukommt. Feldname = Parametername |
| `api.TedeeCloudApiClient`, `api.TedeeLocalApiClient` | Pfad, Header, Envelope oder Token-Verfahren sich ändert |
| `handler.TedeeBridgeHandler` | Cloud-Poll oder Registries sich ändern. Maps: Lock, Keypad, Gateway |
| `handler.TedeeLockHandler`, `TedeeKeypadHandler`, `TedeeGatewayHandler` | Cloud-Kanäle oder Befehle sich ändern |
| `handler.TedeeLocalBridgeHandler`, `TedeeLocalLockHandler` | lokale Kanäle, Properties oder Befehle sich ändern |
| `discovery.*` | Inbox-Inhalt oder UID sich ändert |
| `dto.*` | ein JSON-Feld dazukommt. Öffentliche Felder, Name = JSON-Name, kein `@SerializedName` |
| `OH-INF/thing/thing-types.xml`, `README.md` | Kanal oder Parameter für den Nutzer sichtbar wird |
| `src/main/feature/feature.xml` | das Karaf-Feature `openhab-binding-tedee` sich ändert |

Gelesene DTO-Felder:

- Cloud-Schloss: `id`, `name`, `serialNumber`, `isConnected`, `deviceState.state`, `doorState`, `batteryLevel`, `isCharging`
- Keypad: dieselben plus `connectedToLockId`. `connectedToId` wird geparst und nicht verwendet
- Gateway: `id`, `name`, `serialNumber`, `isConnected`
- Lokale Bridge: `name`, `serialNumber`, `ssid`, `isConnected`, `version`, `wifiVersion`
- Lokales Schloss: `id`, `name`, `type`, `serialNumber`, `isConnected`, `rssi`, `version`, `state`, `jammed`, `doorState`, `batteryLevel`, `isCharging`, `deviceSettings.*`. `deviceRevision` wird geparst und nicht verwendet

## Beim Ändern

- Cloud und Lokal nicht stillschweigend vereinheitlichen. Auth, Envelope, Bool-Typ, Unlock-Transport und State 255 unterscheiden sich absichtlich.
- Kanal oder Parameter immer in Konstanten, `thing-types.xml`, Handler und README zusammen führen.
- Keine Tokens loggen. Befehle bleiben auf dem `scheduler`. Poll-Jobs in `dispose()` abbrechen und die Registries leeren.
- Neueren lokalen Code mit `@NonNullByDefault` schreiben. Die Cloud-Handler haben diese Annotation nicht.
- HTTP bleibt `HttpURLConnection`, bis beide Clients gemeinsam umgestellt werden.
- Tests liegen neben der Klasse und prüfen Mapping, URL, Header, Envelope und Discovery-Result. Es gibt keinen OSGi-Lauf.
- Nach Java-Änderungen im Binding-Ordner `mvn spotless:apply`, danach die Tests. Im vollständigen Add-ons-Repo: `mvn -pl bundles/org.openhab.binding.tedee -am test`.
- EPL-2.0-Header beibehalten. Keine sprachspezifischen i18n-Dateien anlegen. Gson bleibt `provided`. Das SAT-Plugin im Binding-POM ist auskommentiert. `CODEOWNERS` hat keinen Tedee-Eintrag.

Nicht vorhanden und nur bauen, wenn es ausdrücklich verlangt wird: Webhooks, Schreiben der lokalen Settings, Keypad oder Gateway über die lokale API, openHAB-`HttpClientFactory`.
