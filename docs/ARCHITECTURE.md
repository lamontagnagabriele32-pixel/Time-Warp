# Architettura e build

Il wrapper è Gradle 8.8. ForgeGradle è vincolato a 6.0.54. Le proprietà di progetto definiscono le versioni Minecraft e Forge e `processResources` le inserisce nei metadati della mod.

## Confini tecnici

- I template NBT, i pool, le tabelle di bottino, gli advancement, le ricette e le risorse client sono sotto `src/main/resources`.
- I pacchetti `block` e `blockentity` gestiscono le macchine. Gli stati della Forgia e del Gate risiedono nelle rispettive enum. I menu leggono stato ed energia dal server.
- I registri Forge sono in `init`. `VoidCavesRegion` e `VoidMarchesRegion` integrano i biomi con TerraBlender, incluso nel JAR di distribuzione tramite Jar-in-Jar. Il runner di sviluppo può verificare i template anche senza TerraBlender. [TerraBlender](https://github.com/Glitchfiend/TerraBlender)
- I renderer, le schermate, i provider di particelle e il gestore client della timeline risiedono in `client`. I pacchetti di rete specificano la direzione. La richiesta di lavorazione della Forgia è associata al menu aperto sul server.
- I test Forge in `gametest/TemporalWorldTests.java` usano gli stessi template delle strutture. Verificano le 20 registrazioni, gli avvii, le palette, i santuari in due rotazioni, la risposta sigillata, le macchine e il bottino.

## Worldgen di superficie

`TimeWarpStructures` registra il tipo di struttura e il tipo di pezzo tramite il bus Forge. Le 20 istanze di struttura e il set comune appartengono ai registri dinamici caricati dai dati. Il codec usa l'identificatore del template, il rilievo ammesso e la quota del pavimento all'ingresso. [Registri Forge 1.20.1](https://docs.minecraftforge.net/en/1.20.1/concepts/registries/)

`SurfaceVillageLayout` aggiunge l'avamposto, seleziona gli edifici senza ripetizioni e collega i lotti compatibili con una strada. Se il complesso esteso non trova spazio, il layout compatto prova un nucleo e lotti più piccoli. Entrambi i layout mantengono lo stesso ID di struttura. `SurfaceRuinStructure` controlla l'ingombro e l'accesso di ogni edificio dopo la rotazione. Il campionatore riusa l'interpolatore vanilla in ogni chunk, con un test di confronto sulle due heightmap dell'Overworld. `SurfaceRuinPiece` persiste origine, rotazione e tracciato stradale e limita le scritture al bounding box del chunk corrente. Scala esterna e fondamenta fanno parte dell'ingombro registrato. Il ritrovamento della Chamber è rilevato dal Gate Core quando riconosce i quattro santuari.

`tools/build_surface_catalog.py` genera i 20 layout, le configurazioni di worldgen e i bottini aggiuntivi. `tools/verify_surface_world.py` usa un server Forge isolato per controllare la composizione dei villaggi, le strade e gli edifici in chunk normali su disco. Il report contiene quota, rotazione, supporto e identificatori del bottino per ogni edificio verificato.

Le Lande del Vuoto occupano lembi di pianura, pianura di girasoli e foresta temperata nelle regioni selezionate da TerraBlender con peso 2. Le Caverne del Vuoto occupano la fascia di umidità intermedia dei profili Deep Dark dell’Overworld. La dimensione Void continua a usare il proprio bioma fisso. Le regole di superficie producono cenere, ardesia e sedimenti, con ceppi pietrificati e cristalli radi. `VoidTerrainFeature` converte i materiali naturali e le vene minerarie dopo la generazione di caverne e minerali, usando solo le celle del bioma Void nel chunk corrente. Le varianti dei minerali conservano estrazione, Fortuna, Tocco di Velluto e cottura.

Il registro limita tutte le 20 strutture a `timewarp:void_marches`. `MarchesFootprint` controlla la sorgente climatica e il campionamento effettivo del bioma in ogni colonna dell’edificio. Il controllo si estende ai collegamenti stradali e agli accessi. Ogni insediamento riserva i lotti per la Casa dei Rilevatori e il Rifugio. Entrambi gli ingressi devono collegarsi alla strada. La piazza cresce dal primo incrocio lungo il terreno percorribile.

`tools/build_void_terrain.py` rigenera texture, modelli, traduzioni, ricette e bottini dei materiali geologici. `tools/verify_void_terrain.py` misura la copertura delle Lande in una finestra di chunk e confronta i materiali all'interno e all'esterno del bioma. La generazione del terreno si applica ai nuovi chunk.

Il Deposito Antico usa una BlockEntity con inventario persistente e una tabella di bottino. Il menu riusa le regole di trasferimento di una cassa e ha una schermata runica. Le schermate delle macchine leggono gli slot e lo stato sincronizzati. La barra della Forgia rappresenta il progresso totale della lavorazione e l'evidenza dell'output segue il risultato disponibile. `TimeWarpTabs` ordina i blocchi per famiglie di materiali e per funzione.

`tools/build_relic_models.py` produce i modelli dei manufatti e ricava `RelicShapes.java` dai loro elementi solidi. Console, moduli, Proiettore e Archi usano le stesse forme per selezione e collisione, ruotate con il blocco. I template di nuova generazione orientano i conci lungo i due lati delle volte. Il Proiettore mostra un simbolo temporaneo quando si avvia una registrazione. Il simbolo è un elemento visivo e il corpo del Proiettore mantiene la stessa collisione durante la riproduzione. La Forgia sincronizza l'illuminazione con la lavorazione.

## Risorse visive e Player Animator

`tools/build_void_art.py` riproduce la palette pixel art di murature, rune, cristalli e particelle, oltre ai pannelli delle macchine. Le armature e gli utensili usano gli asset originali. I cinque pannelli ricavano indicatori da dati dei menu Forge. Gli asset originali di Recall rimangono conservati in `assets/timewarp/player_animation/recall.json`.

Le geometrie dei manufatti comprendono Forgia, Cella energetica, Gate Core, quattro Rune Core, Risonatore, Altare, Tavolo runico, Dispositivo di ricerca, due Console, Modulo, Proiettore, Deposito, Drusa, Arco e Bordo Void. `python -B tools/verify_redesign_assets.py` controlla i riferimenti agli asset locali, i formati delle GUI e delle armature e la corrispondenza tra clip e azioni di rete.

`PlayerActionAnimation` replica le azioni accettate dal server a chi esegue l’azione e ai client che vedono il giocatore. Chi inizia a tracciare un giocatore durante il gesto riceve il fotogramma corrispondente al tempo trascorso. `PlayerAnimationSetup` carica il bridge tipizzato solo se Player Animator è installato sul client. Il server e i client senza la libreria eseguono normalmente le meccaniche. Il protocollo Time Warp è 2 e richiede la stessa build sui due lati.

Sviluppo con Player Animator 1.0.2-rc1 per Forge 1.20.1:

```powershell
.\gradlew.bat runClient -PtimewarpRunDir=run-redesign-animator -PtimewarpWithAnimator
.\gradlew.bat runClient -PtimewarpRunDir=run-redesign-no-animator
```

## Migrazione futura

1. Mantenere stabili gli identificatori di registri, template e chiavi NBT. Portare prima i dati e convertire i codec richiesti dalla versione Minecraft di destinazione.
2. Portare i punti d'integrazione del loader per registri, configurazioni, eventi, pacchetti, menu e provider di capacità. Su Fabric scegliere i punti d'integrazione per inventari ed energia del modpack. Su NeoForge ricontrollare registrazione dei payload e API delle capacità.
3. Migrare i renderer e le schermate contro le API client della versione di destinazione. Verificare atlanti, shader, UV e gestione dei buffer.
4. Ripetere GameTest, creazione del mondo, apertura dei menu e prove di salvataggio con artefatti specifici del loader. Il JAR corrente è per Forge.

## Note della 3.0.0

La Forgia imprime Time Warp I sulle armature prive dell'incantesimo e conserva il livello se l'armatura è già incantata. Le lavorazioni sono server-authoritative e gli ingredienti della Forgia restano riservati durante l'animazione. I santuari della nuova Chamber sono separati di 11 blocchi dal centro e ruotano insieme alla struttura. Il nucleo riconosce anche le camere compatte preesistenti. Eventuali blocchi Frattura salvati da versioni sperimentali vengono disattivati e rimossi quando il server carica i loro chunk.
