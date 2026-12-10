Il gruppo ransomware **Emperador** usa uno strumento chiamato **SystemKiller** per spegnere antivirus e altri software di sicurezza prima di cifrare i file. Il team di ricerca di Symantec lo ha individuato in almeno tre attacchi. Lo strumento può disattivare i programmi di almeno 30 fornitori, compresi quelli che sorvegliano le attività sospette sulle postazioni aziendali.

In uno degli episodi ricostruiti da Symantec, gli aggressori sono entrati nella rete di una società di servizi finanziari e da lì hanno raggiunto un produttore high-tech appartenente allo stesso gruppo. Una volta ottenuto accesso a entrambe le organizzazioni, hanno distribuito in tutte e due il programma di cifratura, scritto in **Rust**.

SystemKiller sfrutta un driver legittimo firmato da Microsoft per operare in **modalità kernel**, il livello del sistema operativo in cui il codice dispone dei privilegi più elevati. Con quei privilegi può chiudere i processi associati ai prodotti di sicurezza e impedirne il riavvio, privando le macchine coinvolte dei controlli affidati a quei programmi prima della cifratura.

Emperador ostacola il ripristino dei dati fermando i servizi di backup e disattivando le copie shadow di Windows, mentre la cifratura raggiunge anche le condivisioni di rete.

L’elenco dei bersagli contiene **1.210 nomi di processi** memorizzati sotto forma di hash, impronte digitali ricavate dai nomi stessi. I ricercatori sono riusciti a identificare 138 voci. Tra queste figurano processi associati a prodotti di Microsoft, CrowdStrike, SentinelOne, Sophos e Bitdefender, oltre a quelli di altri fornitori di software per la sicurezza.

Il programma di cifratura è disponibile per **Windows e Linux** e usa l’algoritmo **ChaCha20**. Può cifrare i file per intero o intervenire soltanto su una parte del loro contenuto. Raggiunge anche le condivisioni di rete, estendendo l’attacco ai documenti conservati su risorse a cui accedono più postazioni.

Emperador colpisce anche le risorse che servono a recuperare i dati. Su Windows disattiva le **copie shadow**, le istantanee da cui è possibile recuperare versioni precedenti dei file. Il ransomware ferma inoltre i servizi di backup, dei database e di Exchange, con possibili interruzioni per le applicazioni aziendali che dipendono da quei servizi.

Gli operatori chiedono il pagamento del riscatto in [Bitcoin](https://coinlabs.it/coin/bitcoin?tracking=kwlinker) o Monero e minacciano di pubblicare i file sottratti. Emperador risulta attivo almeno da agosto e rivendica 63 vittime sul proprio sito. Symantec ha pubblicato gli **indicatori di compromissione** ricavati dagli attacchi osservati, che i team di sicurezza possono cercare nei propri sistemi.
