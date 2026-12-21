# Minecraft Java to Hytale Server

A packet translator mod that can connect any Minecraft: Java Edition clients to the Hytale server. This project's target is to allow Minecraft: Java Edition users to join Hytale as seamlessly as possible.

This project is still in early development.

## How to use

1. Download this mod file in Hytale client or CurseForge.
2. Put it in `mods/` folder.
3. Start the game or server.
4. Edit the `server.properties` file in `externaldata` when the server is not running. (Optional)

## Supported client versions

|Game client|Supported Versions|Recommended versions|
|:---|:---:|:---:|
|Hytale|0.8|0.8|
|Minecraft: Java Edition|1.9 - 1.21.11 |1.21.11|

## server.properties

This is the default generated `server.properties` file:

```properties
enforce-secure-profile=true
network-compression-threshold=256
online-mode=true
server.port=25565
```

### Keys

|Key|Type|Default value|Description|
|:---|:---:|:---:|:---|
|enforce-secure-profile|boolean|true|Whether to only allow players with a Mojang-signed public key to join the server.<br/>If this is not enabled, players without a signed key can join the server. Chat messages from those players will be left unsigned and unable to be reported. A warning about this is displayed by the client when connecting to the server.|
|network-compression-threshold|integer|256|How big should a packet be to be compressed.<br/>Packets the size of this many bytes or more will be compressed. A lower threshold will compress more packets, but compressing small amounts of data might end up with a larger result than the source.<br/>`-1` - disable compression entirely<br/>`0` - compress everything<br/>Note: The Ethernet spec requires that packets less than 64 bytes become padded to 64 bytes. Thus, setting a value lower than 64 may not be beneficial. It is also not recommended to exceed the MTU, typically 1500 bytes.|
|online-mode|boolean|true|Whether to only allow players verified with the Minecraft account database to join.<br/>This variable should only be set to false when the server is not connected to the Internet; hackers with fake accounts can connect if this is set to false. If minecraft.net is down or inaccessible, no players can connect if this is set to true. Setting this variable to off purposely is called "cracking" a server, and servers that are present with online mode off are called "cracked" servers, allowing players with unlicensed copies of Minecraft to join.<br/>`true` - Enabled. The server assumes it has an Internet connection and checks every connecting player.<br/>`false` - Disabled. The server does not attempt to check connecting players.|
|server.port|integer (1-(2^16 - 2))|25565|The TCP port number the server listens on.<br/>This port must be forwarded if the server is hosted in a network using NAT (if the player has a home router/firewall).|


## Libraries used
- [GeyserMC's Minecraft Java Protocol Library](https://github.com/GeyserMC/MCProtocolLib)
- [ViaVersion](https://github.com/ViaVersion/ViaVersion) and [ViaBackwards](https://github.com/ViaVersion/ViaBackwards)
