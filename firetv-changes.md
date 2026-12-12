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

## Paquets désactivés

| Paquet | Commande lancée | Annulation | Launcher OK ? |
|---|---|---|---|
