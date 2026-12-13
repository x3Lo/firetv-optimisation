# Journal des modifications Fire TV

Appareil : Fire TV Stick 2e gen (AFTT / tank), Fire OS 5.2.9.5 (Android 5.1.1), IP 192.168.1.28
RAM : 875 Mo au total, ~113 Mo disponibles au départ

Préfixe de toutes les commandes : `adb -s 192.168.1.28:5555 shell ...`

## 2026-12-12 : Sauvegarde de la config d'origine

Dossier `firetv-backup-2026-12-12/` (lecture seule, rien modifié) :
- `packages-*.txt` : état de tous les paquets (206 activés, 0 désactivé)
- `settings-global|secure|system.txt` : tous les réglages (via `content query`, car `settings list` n'existe pas sur Android 5.1)
- `getprop.txt`, `preferred-activities.txt`, `meminfo-before.txt`
- `restore.sh` : **retour complet à l'état d'origine** (réactive les 206 paquets et remet les animations par défaut). À lancer avec `sh firetv-backup-2026-12-12/restore.sh` depuis Git Bash.

Valeurs notables : écran de veille = `com.amazon.ftv.screensaver`, clavier = `com.amazon.tv.ime`, launcher = `com.amazon.tv.launcher`.

## 2026-12-12 : Animations désactivées

État initial : `null` pour les 3 réglages (valeur par défaut = 1)

| Commande lancée | Annulation |
|---|---|
| `settings put global window_animation_scale 0` | `settings put global window_animation_scale 1` (ou `settings delete global window_animation_scale`) |
| `settings put global transition_animation_scale 0` | `settings put global transition_animation_scale 1` (ou `settings delete global transition_animation_scale`) |
| `settings put global animator_duration_scale 0` | `settings put global animator_duration_scale 1` (ou `settings delete global animator_duration_scale`) |

## Paquets : désactivation impossible (2026-12-12)

Tentative de `pm disable-user --user 0 <paquet>` sur le lot A (télémétrie) :
`client.metrics`, `device.metrics`, `tv.fw.metrics`, `perfcollection`, `device.crashmanager`, `device.logmanager`, `dp.logger`.
Tentatives de test sur d'autres lots : `kso.blackbird`, `imdb.tv.android.app`, `vizzini`.

Résultat pour **tous** : `SecurityException: Permission Denial: attempt to change component state`.
Fire OS 5.2.9.5 interdit au shell ADB (uid 2000) de désactiver les paquets système.
→ **Aucun paquet n'a été modifié**, rien à annuler (`pm list packages -d` est vide).
Vérification : HOME → `com.amazon.tv.launcher/.ui.HomeActivity_vNext`, OK.

## 2026-12-12 : Installation de FLauncher (launcher alternatif)

- Source : https://gitlab.com/flauncher/flauncher/-/releases/0.18.0/downloads/flauncher-0.18.0.apk (release officielle GitLab)
- SHA-256 : `376fc528c880cdf7c7c04b2d3708c69f911144498218babb6300808b772af32e`
- APK conservé localement dans `apks/` (non versionné)

| Commande lancée | Annulation |
|---|---|
| `adb install apks/flauncher-0.18.0.apk` → paquet `me.efesser.flauncher` | `adb uninstall me.efesser.flauncher` |

Mémoire : FLauncher ≈ 70 Mo (PSS) contre ≈ 126 Mo pour `com.amazon.tv.launcher`.
L'accueil Amazon n'a pas été touché (sa désactivation est de toute façon bloquée).
Note : HOME simulé via `input keyevent KEYCODE_HOME` est ignoré par Fire OS 5, donc le test doit se faire avec la télécommande physique.
Test avec la télécommande physique : HOME → **accueil Amazon** (Fire OS 5 force le launcher Amazon).
Contournement retenu : FLauncher épinglé en 1re position sur l'accueil Amazon (HOME puis OK). Aucune commande ADB, donc rien à annuler.

## 2026-12-12 : Réglages FLauncher (via ⚙️, navigation simulée par `input keyevent`)

| Réglage | Avant → Après | Annulation |
|---|---|---|
| App card highlight animation | ON → **OFF** (corrige le clignotement du cadre, dû aux animations système à 0) | ⚙️ FLauncher → remettre ON |
| Crash Reporting (Firebase) | ON → **OFF** | ⚙️ FLauncher → remettre ON |
| Analytics Reporting (Firebase) | ON → **OFF** | ⚙️ FLauncher → remettre ON |
| Use 24-hour time format | ON (basculé par erreur puis remis à ON, inchangé au final) | — |

## 2026-12-12 : Service « Home vers FLauncher » (fait maison, dossier `home-redirect/`)

**v1 (accessibilité) : abandonnée.** Fire OS 5.2.9.5 force `accessibility_enabled=0` et n'affiche pas les services tiers dans Paramètres > Accessibilité.

**v2 (statistiques d'utilisation) : fonctionne.** `WatchService` lit toutes les 300 ms les derniers changements d'appli au premier plan (`UsageStatsManager.queryEvents`, fenêtre glissante de 10 s). Quand `com.amazon.tv.launcher/...HomeActivity*` passe au premier plan, il ouvre FLauncher. Le menu rapide et les paramètres Amazon ne sont pas touchés. Service au premier plan (~16 Mo), relancé au démarrage par `BootReceiver`.
Compilation : `sh home-redirect/build.sh` (SDK Android local, sans Gradle).

| Commande lancée | Annulation |
|---|---|
| `adb install -r home-redirect/build/home-redirect.apk` → `com.homeredirect` | `adb uninstall com.homeredirect` (supprime tout) |
| `appops set com.homeredirect GET_USAGE_STATS allow` | `appops set com.homeredirect GET_USAGE_STATS default` |
| `am startservice -n com.homeredirect/.WatchService` | `am force-stop com.homeredirect` (pause jusqu'au prochain redémarrage) |
| (v1) `content insert ... enabled_accessibility_services=com.homeredirect/...` | déjà annulé : `settings delete secure enabled_accessibility_services` |

Test : YouTube → accueil Amazon → FLauncher en moins d'une seconde. OK.

## 2026-12-12 : Backup TWRP complet (avant root)

Contexte : PC démarré sur Ubuntu live, stick dans TWRP 3.2.3-0, vu en ADB USB (`adb devices` → `recovery`).
Commandes lancées depuis Ubuntu (ADB USB, sans le préfixe `-s 192.168.1.28:5555`).

| Commande lancée | Annulation |
|---|---|
| `adb shell twrp backup BSD firetv-stock` → boot + system + data (hors stockage interne), 2940 Mo, 211 s | Aucune nécessaire (lecture seule). Pour supprimer la copie sur le stick : `adb shell rm -r /sdcard/TWRP/BACKUPS/<numéro-de-série>/firetv-stock` |
| `adb pull /sdcard/TWRP/BACKUPS ~/backup-firetv/` | — |

Vérification : `md5sum -c *.md5` → boot, system, data.ext4.win000, data.ext4.win001 : **OK**.
Copie durable : disque Crucial X8, `backup/firetv-tank-twrp-2026-12-12/` (vérifiée MD5 OK).
Copie aussi présente sur le stick : `/sdcard/TWRP/BACKUPS/<numéro-de-série>/firetv-stock` (⚠️ effacée par un wipe Data).

**Restauration complète** : copier le dossier sur le stick (`adb push <dossier> /sdcard/TWRP/BACKUPS/<numéro-de-série>/firetv-stock`), puis dans TWRP : `adb shell twrp restore firetv-stock BSD`.

## 2026-12-12 : Root avec Magisk v25.2 (flash via TWRP)

- Version : **Magisk v25.2**, dernière version compatible Android 5.x (support abandonné à partir de la v26).
- Source : https://github.com/topjohnwu/Magisk/releases/download/v25.2/Magisk-v25.2.apk (release officielle GitHub), 11 278 270 octets (taille identique à celle annoncée par l'API GitHub)
- SHA-256 : `0bdc32918b6ea502dca769b1c7089200da51ea1def170824c2812925b426d509` (identique après copie sur le stick)
- APK conservé localement dans `apks/` (non versionné)

| Commande lancée | Annulation |
|---|---|
| `adb push apks/Magisk-v25.2.apk /sdcard/Magisk-v25.2.zip` | `adb shell rm /sdcard/Magisk-v25.2.zip` |
| `adb shell twrp install /sdcard/Magisk-v25.2.zip` → boot `/dev/block/mmcblk0p5` patché (« Stock boot image detected »), patchs amonet boot réappliqué et recovery déjà présent | Dans TWRP : `adb shell twrp restore firetv-stock B` (boot d'origine du backup, TWRP repatche via amonet) ; ou désinstallation depuis l'appli Magisk |

Journal TWRP : `[amonet] Remove boot patch... OK` → Magisk → `[amonet] Install boot patch... OK` → `[amonet] Install recovery patch... ALREADY_INSTALLED`.

## 2026-12-12 : Appli Magisk + vérification du root

Après le reboot, Magisk est actif (`/sbin/su -> ./magisk`, `magiskd` ≈ 0,7 Mo), mais `su -c id` donne `Permission denied` : sans l'appli Magisk, aucune demande root ne peut être accordée.

| Commande lancée | Annulation |
|---|---|
| `adb install apks/Magisk-v25.2.apk` → `com.topjohnwu.magisk` | `adb uninstall com.topjohnwu.magisk` (⚠️ plus de gestion des accès root ; pour retirer Magisk complètement, restaurer le boot : voir l'entrée précédente) |
| Demande root acceptée sur la TV pour **Shell** (télécommande) | Appli Magisk → Superuser → Shell → révoquer |

Vérification : `adb shell su -c id` → `uid=0(root) gid=0(root) context=u:r:magisk:s0`. `magisk -c` → `25.2:MAGISK:R (25200)`. **Root OK.**
Mémoire après reboot : Free RAM ≈ 206 Mo. FLauncher ≈ 101 Mo, appli Magisk ≈ 30 Mo (seulement quand elle est ouverte), home-redirect ≈ 3,4 Mo.

## 2026-12-12 : Nettoyage des contournements (home-redirect + FLauncher désinstallés)

Avec le root, on désactivera proprement le launcher Amazon (étape suivante). Les contournements sans root sont donc retirés.

| Commande lancée | Annulation |
|---|---|
| `am force-stop com.homeredirect` | — |
| `adb uninstall com.homeredirect` (supprime aussi l'autorisation `GET_USAGE_STATS` et le `BootReceiver`) | `adb install -r home-redirect/build/home-redirect.apk` puis `appops set com.homeredirect GET_USAGE_STATS allow` puis `am startservice -n com.homeredirect/.WatchService` (le build est sur la copie Windows du dépôt, non versionné) |
| `adb uninstall me.efesser.flauncher` | `adb install apks/flauncher-0.18.0.apk` (SHA-256 dans l'entrée FLauncher ; réglages FLauncher à refaire) |

Vérification : `pm list packages` ne liste plus aucun des deux. HOME → `com.amazon.tv.launcher/.ui.HomeActivity_vNext` affiché, aucun crash dans logcat.
Mémoire : Free RAM ≈ 206 Mo → **≈ 333 Mo**.

## 2026-12-12 : Désactivation des paquets Amazon (root) : lots A, B et D

Avec le root, `pm disable-user` passe (l'erreur `SecurityException` notée plus haut ne se produit plus). On **désactive** les paquets, on ne les désinstalle pas.
Commande type : `adb shell "su -c 'pm disable-user --user 0 com.amazon.<paquet>'"` → `new state: disabled-user`.
Annulation type : `adb shell "su -c 'pm enable com.amazon.<paquet>'"`. Le `restore.sh` d'origine (`firetv-backup-2026-12-12/`) réactive aussi tout.

| Lot | Paquets désactivés (`com.amazon.…`) |
|---|---|
| **A : télémétrie** | `client.metrics`, `device.metrics`, `tv.fw.metrics`, `perfcollection`, `device.crashmanager`, `device.logmanager`, `dp.logger`, `hybridadidservice` |
| **B : pubs, démos, vitrines** | `kso.blackbird`, `ftvads.deeplinking`, `imdb.tv.android.app`, `minitv.android.app`, `shoptv.client`, `shoptv.firetv.client`, `alexashopping`, `gamehub`, `kor.demo`, `storm.lightning.tutorial`, `tmm.tutorial`, `tv.releasenotes`, `bueller.photos`, `bueller.music` |
| **D : mises à jour OTA** | `device.software.ota`, `device.software.ota.override`, `tv.forcedotaupdater.v2`, `tv.easyupgrade` |

Annulation d'un lot complet (exemple pour le lot D) :
```
for p in device.software.ota device.software.ota.override tv.forcedotaupdater.v2 tv.easyupgrade; do adb shell "su -c 'pm enable com.amazon.$p'"; done
```

**Laissés actifs volontairement** : Prime Video (`avod`), Silk (`cloud9`), lot C Alexa (`vizzini`, `alexa.*`, `tv.alexaalerts`, `tv.alexanotifications`), lot E launcher (`tv.launcher`, `firehomestarter`, prévu avec le launcher Flutter).
**Jamais touchés** : réglages (`tv.settings.*`, `device.settings`), clavier `tv.ime`, télécommande et Bluetooth (`autopairservice`, `bluetooth*`, `fireinputdevices`, `tv.keypolicymanager`), `webview`, compte Amazon (`identity.auth…`, `dcp`, `tcomm`), Appstore `venezia`, `tv.oobe`.

Vérifications :
- Après chaque lot : HOME → `com.amazon.tv.launcher/.ui.HomeActivity_vNext`, aucun `FATAL EXCEPTION` ni `ANR` dans logcat.
- OTA : aucune mise à jour en attente (`/cache/recovery` ne contient ni `command` ni fichier `update`, pas de `/data/ota_package`). Version : Fire OS 5.2.9.5 (688805020).
- Redémarrage de contrôle : `pm list packages -d` → **26 paquets désactivés** (persistant), root OK, HOME OK, aucun crash.
- Mémoire : Free RAM ≈ 333 Mo avant → ≈ 358 Mo après les lots, ≈ 307 Mo juste après reboot (caches en cours de remplissage).

## 2026-12-12 : Dépôt public, identifiants masqués

Le dépôt GitHub est passé en public. Les valeurs qui identifient l'appareil, son propriétaire ou le domicile ont été remplacées **dans tout l'historique** (`git filter-repo --replace-text`) par des repères : `<numéro-de-série>`, `<android_id>`, `<mac-bluetooth-stick>`, `<bssid-box-wifi>` (le BSSID d'une box permet de géolocaliser un domicile), `<mac-appareil-bt-1…4>` (appareils Bluetooth appairés), `<prénom>` (nom de l'appareil).
Les vraies valeurs restent sur le stick (`getprop`, `settings get …`), et le numéro de série s'obtient avec `adb devices`. `restore.sh` n'utilise aucune de ces valeurs, il marche toujours.
Copie complète d'avant le masquage, **à ne pas publier** : `firetv-optimisation-avant-masquage.tgz`, sur le disque externe.
Adresse e-mail des commits : remplacée dans tout l'historique par l'adresse noreply GitHub (`git filter-repo --mailmap`), puis `git push --force-with-lease` sur `main`. Les anciens commits restent consultables sur GitHub par leur identifiant exact tant que GitHub ne les a pas purgés (demande possible au support : « Remove sensitive data »). Aucun fork.
⚠️ Toute copie locale d'avant (Windows `Downloads\platform-tools`) est à réaligner : `git fetch origin && git reset --hard origin/main`.

## État au 2026-12-12 (fin de session) et suite

**État** : bootloader débloqué (amonet), TWRP 3.2.3-0, root Magisk 25.2 (shell autorisé), 26 paquets Amazon désactivés (télémétrie, pubs, OTA), persistant après redémarrage. Accueil = launcher Amazon (encore actif). FLauncher et home-redirect désinstallés. Le stick est refermé : le court-circuit n'est plus nécessaire, sauf pour débriquer.
Accès : ADB Wi-Fi `adb connect 192.168.1.28:5555` (ou USB) ; TWRP : `adb reboot recovery`.

**Fichiers hors dépôt** (disque externe Crucial X8, dossier `backup\`) : backup TWRP `firetv-tank-twrp-2026-12-12/`, APK Magisk dans `firetv-optimisation/apks/` (non versionné), `firetv-optimisation-avant-masquage.tgz` (contient les identifiants : ne pas publier).

**Reste à faire** (mis à jour : voir les entrées suivantes) :
1. ~~Launcher comme HOME~~ : fait avec **Nova**, un launcher natif (pas Flutter, trop lourd sur 1 Go de RAM).
2. ~~Lot C Alexa~~ : désactivé.
3. Prime Video (`avod`, `firebat`) et Silk (`cloud9`) : laissés actifs.

## 2026-12-12 : Incident : `MainSettingsActivity` bloque le système

`am start -n com.amazon.tv.launcher/.ui.MainSettingsActivity` → écran « fire tv » figé, puis redémarrage partiel du système : `system_server` relancé, `AmazonProfileService` non initialisé (`NullPointerException ... shouldAbortActivityStart`), **plus aucune activité ne démarre** et l'animation de démarrage tourne sans fin.
Résolu par `adb reboot`. **Ne jamais lancer cette activité directement.**
Les écrans de `com.amazon.tv.settings.v2` s'ouvrent sans problème (voir l'entrée Nova).

## 2026-12-12 : Nova, nouvel écran d'accueil (launcher natif)

Code source et instructions : **https://github.com/x3Lo/nova-firetv**
Launcher natif (Java + framework Android, sans AndroidX, Flutter ni Gradle), APK ≈ 25 Ko, ≈ 27 Mo en RAM (accueil Amazon ≈ 110 Mo ; FLauncher montait à ≈ 180 Mo). Favoris, grille d'applis, rangée Réglages, menu ☰ (favoris, masquer…).

Les Paramètres Fire TV sont dans le **même paquet** que l'accueil Amazon (`com.amazon.tv.launcher/.ui.SettingsActivity`). On désactive donc **seulement les deux écrans d'accueil** (composants), pas les paquets.

| Commande lancée | Annulation |
|---|---|
| `adb install nova.apk` → `app.nova.firetv` | `adb uninstall app.nova.firetv` (⚠️ réactiver d'abord l'accueil Amazon, ci-dessous) |
| `su -c 'pm disable com.amazon.firehomestarter/.HomeStarterActivity'` | `su -c 'pm enable com.amazon.firehomestarter/.HomeStarterActivity'` |
| `su -c 'pm disable com.amazon.tv.launcher/.ui.HomeActivity_vNext'` | `su -c 'pm enable com.amazon.tv.launcher/.ui.HomeActivity_vNext'` |

Réglages ouverts par Nova (`com.amazon.tv.settings.v2/...`) : `NetworkActivity`, `ApplicationsActivity`, `ControllersAndBluetoothActivity`, `DeviceActivity` (sans permission) ; `DisplayAndSoundsActivity` et `PreferencesActivity` (permission Amazon `LAUNCHER_SETTINGS`, donc ouverts via `su -c am start -n`).

Vérifications : HOME (télécommande) → Nova ; **redémarrage** → Nova directement au démarrage, aucun `FATAL`/`ANR`, `AmazonProfileService` OK. **MemAvailable ≈ 358 Mo juste après le démarrage** (≈ 113 Mo au tout début).

## 2026-12-12 : Lot C : Alexa désactivée

Commande type : `adb shell "su -c 'pm disable-user --user 0 <paquet>'"`. Annulation : `adb shell "su -c 'pm enable <paquet>'"`.
Paquets (dans cet ordre, avec vérification après chacun : aucun plantage, HOME → Nova) :
`com.amazon.tv.alexanotifications`, `com.amazon.tv.alexaalerts`, `com.amazon.alexa.externalmediaplayer.fireos`, `com.amazon.alexamediaplayer.runtime.ftv`, `com.amazon.alexa.datastore.app`, `com.amazon.vizzini`.
Conséquence : le bouton micro de la télécommande ne fait plus rien. **32 paquets désactivés** au total (`pm list packages -d`).

## 2026-12-12 : Magisk : autorisations root permanentes

Les autorisations précédentes n'étaient que temporaires (table `policies` vide), d'où une fenêtre Magisk à chaque commande.

| Commande lancée | Annulation |
|---|---|
| `su -c "magisk --sqlite 'REPLACE INTO policies (uid,policy,until,logging,notification) VALUES(2000,2,0,1,0)'"` (shell ADB, toujours) | Appli Magisk → Superuser → Shell → révoquer (ou `DELETE FROM policies WHERE uid=2000`) |
| idem avec l'uid de Nova (`dumpsys package app.nova.firetv` → `userId`) | Appli Magisk → Superuser → Nova → révoquer |

⚠️ Toute session ADB autorisée a désormais le root sans confirmation (seuls les PC dont la clé a été acceptée sur la TV ont accès à ADB).

## État au 2026-12-12 (soir)

Accueil = **Nova** (Amazon désactivé au niveau des composants), root Magisk (shell et Nova autorisés en permanence), **32 paquets** Amazon désactivés (télémétrie, pubs, OTA, Alexa). MemAvailable ≈ 250 à 360 Mo.
⚠️ La copie locale `Downloads\platform-tools` contient l'**ancien historique non masqué** : ne jamais la pousser (push désactivé dans sa config). Ce dépôt-ci (`Downloads\firetv-optimisation`) est la copie à jour.

## 2026-12-12 : Stockage : caches Amazon vidés

`/data` : 5,9 Go, dont **seulement 817 Mo libres**. Ce qui prend le plus de place :
- la sauvegarde TWRP **sur le stick** (`/sdcard/TWRP/BACKUPS/…/firetv-stock`, ≈ 3,1 Go) ;
- `/data/dalvik-cache` (≈ 2 Go, à laisser) ;
- les caches des applis.

| Commande lancée | Annulation |
|---|---|
| `su -c 'rm -rf /data/data/com.amazon.tv.launcher/cache/* /data/data/com.amazon.ftv.screensaver/cache/*'` (accueil Amazon inutilisé, images de l'écran de veille) | Rien à annuler : ce sont des caches, recréés si besoin |

Résultat : **1,1 Go libre**. Les caches des applis vidéo (TF1+, Prime Video, Netflix…) sont conservés, car ils accélèrent leur démarrage.
À décider : supprimer la sauvegarde TWRP du stick une fois **vérifiée** sa copie sur le disque externe (≈ +3 Go).

## 2026-12-12 : Sauvegarde TWRP retirée du stick

La copie sur le disque externe (`Crucial X8\backup\firetv-tank-twrp-2026-12-12\`) a été **vérifiée** : MD5 identiques aux `.md5` de TWRP pour `boot.emmc.win`, `data.ext4.win000`, `data.ext4.win001` et `system.ext4.win`.

| Commande lancée | Annulation |
|---|---|
| `su -c 'rm -rf /data/media/0/TWRP'` | Recopier le dossier du disque externe vers `/sdcard/TWRP/BACKUPS/<numéro-de-série>/` (`adb push`), puis restaurer depuis TWRP |

Résultat : **4,0 Go libres** sur `/data` (0,8 Go avant le nettoyage).

## 2026-12-13 : Économiseur d'écran : horloge Nova à la place des photos Amazon

Le Fire TV lançait l'économiseur Amazon (photos) après 5 min d'inactivité (`screen_off_timeout` = 300000), puis se mettait en veille après 20 min (`sleep_timeout` = 1200000, inchangé). Nova 2.2 fournit son propre économiseur (`app.nova.firetv/.NovaDream`) : écran noir, heure et date discrètes qui changent de place chaque minute.

| Commande lancée (via Nova › Réglages › Économiseur d'écran, en root) | Annulation |
|---|---|
| `settings put secure screensaver_enabled 1 && settings put secure screensaver_components app.nova.firetv/.NovaDream` | `su -c 'settings put secure screensaver_components com.amazon.ftv.screensaver/.app.services.ScreensaverService'` (ou choisir « Photos Amazon » dans Nova) |

Vérifié : lancement manuel (`su -c 'service call dreams 1'`) → horloge affichée, une touche ramène à Nova. Le paquet `com.amazon.ftv.screensaver` n'est pas désactivé (il reste au choix dans Nova).

## 2026-12-13 : Nova 2.3, garde-fou en cas de plantages

Les deux accueils Amazon étant désactivés, un Nova qui planterait en boucle laisserait le Fire TV sans accueil. Depuis Nova 2.3, après 2 plantages en 10 minutes, Nova affiche un écran de secours : « Réessayer Nova » ou « Réactiver l'accueil Amazon ». Rien n'est fait sans confirmation.

Le bouton (ou la commande de secours par ADB, si l'écran ne s'affiche pas) lance :

| Commande | Annulation |
|---|---|
| `adb shell su -c "pm enable com.amazon.firehomestarter/.HomeStarterActivity && pm enable com.amazon.tv.launcher/.ui.HomeActivity_vNext"` | `adb shell su -c "pm disable com.amazon.firehomestarter/.HomeStarterActivity && pm disable com.amazon.tv.launcher/.ui.HomeActivity_vNext"` |

Testé en simulant 2 plantages : l'écran de secours s'affiche, « Réessayer Nova » ramène l'accueil Nova, et l'accueil Amazon reste désactivé.

## 2026-12-13 : Chaînes en direct Amazon désactivées (avod gardé)

| Commande | Annulation |
|---|---|
| `adb shell su -c "pm disable-user com.amazon.tv.livetv"` | `adb shell su -c "pm enable com.amazon.tv.livetv"` |

`com.amazon.tv.livetv` (guide des chaînes en direct Amazon, ~18 Mo en mémoire) n'est pas utilisé. **32 paquets désactivés** au total d'après `pm list packages -d` (compté après la modification).

Essayé puis annulé : `com.amazon.avod` (ancien lecteur Prime Video, ~24 Mo). Une fois désactivé, l'appli Prime Video (`com.amazon.firebat`) s'ouvre toujours, mais ne trouve plus son service de lecture (`AivPlaybackSdk`). Il a donc été réactivé (`pm enable com.amazon.avod`) : **à ne pas désactiver**.

## 2026-12-13 : Alexa (`com.amazon.vizzini`) réactivée par Fire OS à chaque démarrage

Constat : `com.amazon.vizzini` (assistant vocal, ~41 Mo) était de nouveau actif alors qu'il avait été désactivé le 12/12. Il a été redésactivé (`su -c "pm disable-user --user 0 com.amazon.vizzini"`), puis le Fire TV a été redémarré. **Après le redémarrage, Fire OS le remet de lui-même à l'état « activé »** (`enabled="1"` dans `package-restrictions.xml`, sans `enabledCaller`). Les 5 autres paquets Alexa restent bien désactivés.

État : `vizzini` actif (comme Fire OS l'impose). Le bouton micro reste sans effet, car les autres paquets Alexa sont toujours désactivés.

Essayé puis retiré (avec l'accord de l'utilisateur) : un script Magisk `/data/adb/service.d/nova-alexa-off.sh` qui le désactivait 30 s après chaque démarrage. Résultat :
- `vizzini` est une appli **persistante** (`flags=PERSISTENT`) : son processus reste en mémoire même désactivé, donc **aucun gain de mémoire** ;
- 22 s après la désactivation, `com.amazon.cardinal` (lecture de musique, liaison Alexa) plantait au démarrage (`FATAL EXCEPTION … CardinalApplication`).

Le script a été supprimé et `vizzini` réactivé (`pm enable com.amazon.vizzini`). **Conclusion : ne pas toucher à `vizzini`.**
