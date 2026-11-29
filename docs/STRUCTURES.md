# Strutture di superficie di Time Warp 3.0.0

Il set `timewarp:surface_civilization` genera villaggi abbandonati di superficie nelle **Lande del Vuoto** (`timewarp:void_marches`). Il bioma ha suolo di cenere, affioramenti di ardesia Void, sedimenti sulle rive, ceppi pietrificati e cristalli radi. Ciascun villaggio ha un avamposto centrale, entrambe le abitazioni e una piazza al primo incrocio. La scelta degli altri edifici varia a seconda del terreno. Un lotto adatto può ospitare il Tempio del Vuoto o la Temporal Chamber. Il Temporal Gate rimane sigillato.

| ID sotto `timewarp:` | Luogo e funzione | Peso | Dimensioni X × Y × Z | Materiali caratteristici e architettura |
| --- | --- | ---: | --- | --- |
| `temporal_chamber` | **Temporal Chamber**, sede del Gate e delle quattro rune | 1 | 43 × 19 × 57 | Ardesia Void, mattoni Void, pilastri e pavimento runico. Sala ottagonale, volta, corridoi, santuari e passaggio di manutenzione |
| `timewarp_temple` | **Tempio del Vuoto**, custodisce il modello da forgiatura Void | 2 | 37 × 19 × 45 | Mattoni e scale Void, piastrelle fessurate e druse. Basilica con portico aperto, tetto a gradoni, terrazze e cappelle laterali |
| `void_village` | **Avamposto del Vuoto**, insediamento con fonderia e archivio | Fisso | 39 × 13 × 33 oppure 15 × 10 × 13 | Mattoni Void, pilastri, console e druse. Con fonderia e corte del memoriale, oppure con portico e deposito nella variante compatta |
| `void_village/blacksmith` | **Forgia dell'avamposto**, manutenzione e produzione | 2 | 15 × 8 × 13 | Forgia, cella, lastre e ardesia temporale. Officina aperta con canale nel pavimento |
| `void_village/house1` | **Casa dei rilevatori**, custodia delle prime memorie | Fisso | 13 × 16 × 15 | Proiettore, muratura Void e vetro fumé. Portico, finestre, camera con letto, piano superiore e tetto a due falde |
| `void_village/house2` | **Rifugio dell'avamposto**, deposito da viaggio | Fisso | 13 × 10 × 15 | Archi e tegole Void, letto, focolare spento e camino. Il deposito è nella casa e la rimessa laterale è in parte crollata |
| `void_village/house3` | **Torre di guardia**, vedetta e punto di segnalazione | 3 | 15 × 20 × 15 | Pilastri, console, drusa e scale Void. Due rampe conducono a una balconata sotto la copertura a gradoni |
| `memory_archive` | **Archivio delle memorie**, consultazione dei Memory Crystals | 2 | 21 × 15 × 19 | Proiettore, lastre Void e depositi antichi. Scaffali, navata, finestre alte e tetto a gradoni |
| `survey_observatory` | **Osservatorio dei rilevatori**, studio degli allineamenti | 2 | 19 × 11 × 19 | Incisioni, pilastri, console e drusa. Spianata ottagonale con asse di osservazione rialzato |
| `crystal_conservatory` | **Serra cristallina**, coltivazione e risonanza | 2 | 17 × 9 × 21 | Risonatore, druse e pietra levigata. Campate aperte con aiuole minerali |
| `temporal_laboratory` | **Laboratorio temporale**, ricerca su pietra e rune | 2 | 21 × 10 × 17 | Dispositivo di ricerca, tavolo runico, modulo e druse. Due ali disposte a L |
| `rune_sanctuary_stability` | **Santuario della Stabilità**, consolidamento runico | 2 | 15 × 8 × 13 | Altare runico, pietra scolpita e pilastri. Terrazza assiale con schienale monumentale |
| `rune_sanctuary_flow` | **Santuario del Flusso**, studio dei flussi energetici | 2 | 11 × 9 × 21 | Ardesia temporale, archi Void e rune. Galleria con campate di altezza crescente |
| `rune_sanctuary_echo` | **Santuario dell'Eco**, ascolto delle vibrazioni | 2 | 17 × 12 × 15 | Piastrelle fessurate e druse. Camera con nicchie contrapposte, portico e copertura a gradoni |
| `rune_sanctuary_convergence` | **Santuario della Convergenza**, incontro dei quattro fasci | 2 | 17 × 10 × 17 | Cerchio temporale, pilastri, archi e druse. Corte a croce con centro rialzato visivamente |
| `temporal_relay` | **Rilevatore temporale**, trasmissione di segnali tra insediamenti | 3 | 13 × 11 × 17 | Modulo, druse e pilastro runico trasversale. Traliccio scolpito e torri asimmetriche |
| `calibration_court` | **Corte di calibrazione**, confronto delle frequenze | 3 | 19 × 6 × 17 | Console, linee runiche e druse. Tre banchi di misura paralleli |
| `seal_bastion` | **Bastione del Sigillo**, guardia e conservazione dei registri | 2 | 21 × 12 × 19 | Mattoni Void, druse e pietra scolpita. Torri gemelle unite da un camminamento |
| `processional_bridge` | **Ponte processionale**, ingresso cerimoniale e tappa di viaggio | 3 | 13 × 8 × 23 | Scale, archi, piastrelle e bordi Void. Passaggio sopraelevato fra spalle a gradoni |
| `void_quarry` | **Cava del Vuoto**, estrazione e analisi di Temporalite | 3 | 21 × 9 × 17 | Ciottoli Void, minerale in ardesia, druse e dispositivo di ricerca. Tagli paralleli di cava |

Le dimensioni della tabella indicano il template. Il terreno può richiedere fondamenta aggiuntive e un accesso esterno lungo al massimo 9 blocchi per la maggior parte degli edifici e 11 per la Chamber. Le occorrenze di Sculk, vene, sensori e catalizzatori rappresentano la crescita naturale attorno alla muratura. Le lanterne delle anime illuminano le sale e il tempio conserva gli spawner delle camere laterali. Le gettate incandescenti della fonderia usano magma. Le murature, le volte, i tetti e i pavimenti sono costruiti con blocchi Time Warp.

## Terreno e frequenza

Tutti e 20 gli edifici sono riservati a `timewarp:void_marches` nell’Overworld. Il controllo del bioma copre l’intero volume del lotto, dalla superficie alla sommità, oltre a strade, piazze, scale e fondazioni. Ogni edificio può comparire anche in un villaggio diverso della stessa regione. Le strade e le dimensioni dei lotti determinano quali edifici entrano nei singoli insediamenti.

Il generatore confronta `WORLD_SURFACE_WG` e `OCEAN_FLOOR_WG` sull’intero ingombro, scarta le colonne allagate e limita il dislivello da 5 a 8 blocchi secondo l’edificio. Le fondazioni seguono il profilo del pavimento e usano piloni distanziati quando il terreno nasconde cavità profonde. Le scalinate incontrano le strade sulla superficie. Le strade evitano l’acqua e il loro asse può salire o scendere di un blocco alla volta.

- Il set usa `random_spread` con spaziatura di 18 chunk, separazione di 14, salt `193847` e una zona di esclusione di 7 chunk per i villaggi vanilla. I lotti per le due case vengono riservati prima della scelta degli edifici facoltativi. Il generatore apre ciascun villaggio solo dopo aver trovato entrambe le case e averle collegate alla strada. I pesi si applicano al sorteggio degli altri edifici compatibili. Il lotto monumentale viene tentato nei due terzi dei villaggi estesi e in un quarto dei villaggi compatti. Il sorteggio assegna peso 1 alla Chamber e peso 2 al Tempio. I villaggi compatti provano anche lotti più vicini all'avamposto e lotti laterali collegati da una diramazione.

Usare `/locate biome timewarp:void_marches` per trovare il bioma e `/locate structure timewarp:void_village` per trovare un insediamento. L'aggiornamento si applica ai nuovi chunk dell'Overworld, con la generazione delle strutture attiva.

## Piazzamento manuale

Con i permessi da operatore, `/place structure timewarp:void_village` piazza un villaggio, mentre `/place structure timewarp:temporal_chamber` piazza la Chamber. `/timewarp place` accetta gli stessi ID. Si possono aggiungere tre coordinate per scegliere il centro della ricerca. La quota di costruzione viene calcolata dal terreno.

Il comando prova rotazioni alternative e lotti entro circa 384 blocchi nella dimensione Overworld e richiede un lotto contenuto nelle Lande del Vuoto. Controlla la superficie effettiva e le strutture esistenti, carica i chunk necessari e restituisce le coordinate del lotto utilizzato. I piazzamenti a comando non diventano risultati di `/locate`.

## Rigenerazione e prove

```powershell
python -B tools/build_surface_catalog.py
.\gradlew.bat clean build
.\gradlew.bat runGameTestServer -PtimewarpRunDir=run-gametest
```

I GameTest controllano il catalogo, il placement, la varietà dei villaggi, i template, il bottino, le macchine e il Gate. Per la verifica di un mondo normale, `tools/verify_surface_world.py` richiede Python con `nbtlib` e una copia isolata di Forge 47.4.10 con il JAR installato. Cerca più villaggi con `/locate`, genera i chunk e legge strade, edifici e depositi dai file regione fino a coprire tutti i 20 edifici del catalogo.

```text
python -B tools/verify_surface_world.py <server-forge-di-prova> <nome-nuovo-mondo> <report.json> --expect-biome timewarp:void_marches
```

L'opzione `--villages <numero>` controlla un campione fisso di villaggi, verificando le due case, i letti e le falde in ciascuno.

L'opzione `--spawn-radius <blocchi>` misura la distanza dal punto di spawn del mondo e controlla i chunk del primo insediamento individuato. `--expect-biome timewarp:void_marches` controlla il bioma salvato su ogni blocco dei template verificati e su ogni tessera delle strade.

