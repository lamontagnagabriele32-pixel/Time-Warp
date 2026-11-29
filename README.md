# Time Warp 3.0.0

Mod per Minecraft Java 1.20.1, Forge 47.4.10 e Java 17.

Le Lande del Vuoto occupano lembi di superficie dell'Overworld. Ospitano villaggi abbandonati con due abitazioni, piazze, strade in ciottoli Void e una scelta variabile fra venti edifici. Cenere, ardesia scura, sedimenti, ceppi pietrificati e cristalli azzurro-verdi caratterizzano il terreno. Nella Temporal Chamber quattro santuari alimentano il nucleo centrale. Il nucleo risponde alle rune e il Gate rimane sigillato.

## Avvio e build

```powershell
.\gradlew.bat runClient
.\gradlew.bat clean build
.\gradlew.bat runGameTestServer -PtimewarpRunDir=run-gametest
```

Il JAR di distribuzione è in `build/libs/timewarp-3.0.0-1.20.1.jar` e include TerraBlender per la generazione dei biomi. Per separare salvataggi e mod installate localmente, passare `-PtimewarpRunDir=run-verifica` alla configurazione di avvio. Player Animator e JEI sono integrazioni opzionali. Per provarlo in sviluppo, usare `-PtimewarpWithAnimator`, che prepara la dipendenza con le mappature ForgeGradle. Nella distribuzione si installa Player Animator 1.0.2-rc1 per Forge 1.20.1 sul client. Il protocollo 2 richiede di aggiornare insieme server e client Time Warp.

- [Strutture, risorse e progressione](docs/STRUCTURES.md)
- [Ricette e costi](docs/RECIPES.md)
- [Architettura, migrazione e verifiche](docs/ARCHITECTURE.md)
