# NTH UI

NTH Client UI overhaul for Minecraft Java 1.21.1 / Fabric.

## Included

- Native Minecraft `NthHomeScreen` with a centered 800×600 logical layout.
- Right Shift menu toggle and Escape close behavior.
- Overview, Modules, Neural Arena, Neural Inspector, Replay Studio, and Settings pages.
- Animated crimson/black surface, pill navigation, module toggles, scaling, and truthful inactive telemetry states.
- Standalone Java2D preview renderer in `launcher/src/NthUiJavaPreview.java`.
- Fabric Loom build under `fabric-client`.

## Build the Fabric client

```powershell
cd fabric-client
.\gradlew.bat build --no-daemon
```

The remapped JAR is written to `fabric-client/build/libs/`.

## Render the standalone preview

```powershell
javac -d launcher/build/classes launcher/src/NthUiJavaPreview.java
java -cp launcher/build/classes NthUiJavaPreview artifacts/nth-ui-java-preview.png
```

The UI preview renderer is for rapid visual iteration; the functional interface is implemented in the Fabric client using Minecraft's native rendering pipeline.

## UI preview mode

```powershell
cd fabric-client
.\gradlew.bat runClient -PuiPreview=true --no-daemon
```

The preview mode opens the native screen without requiring a replay trace or local server.

Neural combat automation remains restricted to private practice or explicitly consenting sessions.
