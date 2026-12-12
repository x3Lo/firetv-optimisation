# Root du Fire TV Stick 2e gen (tank) : pas-à-pas

Source : fil XDA « [UNLOCK][ROOT][TWRP][UNBRICK] Fire TV Stick 2nd gen (tank) » de k4y0z
https://xdaforums.com/t/unlock-root-twrp-unbrick-fire-tv-stick-2nd-gen-tank.3907002/
Version de l'outil : **amonet-tank-v1.2.2.zip** (pièce jointe du 1er message, 8,7 Mo)

> ⚠️ Les sticks **fabriqués à partir de décembre 2019** ont le mode « bootrom » désactivé.
> Symptôme : en court-circuitant, le stick **n'apparaît pas du tout** en USB.
> Ces sticks ne peuvent pas être débloqués. Dans ce cas, on referme le stick : rien n'est cassé.
> Il n'y a pas de moyen de le savoir à l'avance, il faut essayer.

> Fire OS 5.2.9.5 est OK : depuis la v1.2, l'outil patche le boot.img existant (pas de downgrade).
> L'opération **ne désactive pas les mises à jour OTA** : on le fera juste après.

## Matériel
- Une clé USB de 8 Go ou plus pour Ubuntu « live » (rien n'est installé sur le PC)
- Un câble **micro-USB de données** (pas un câble de charge seule)
- Un objet conducteur fin : pince brucelles ou trombone déplié
- Un médiator ou une spatule en plastique pour ouvrir le stick

## Préparation (sur Windows)
1. Télécharger l'ISO **Ubuntu Desktop 24.04 LTS** (ubuntu.com) et la copier telle quelle sur la clé MediCat/Ventoy (ou créer une clé dédiée avec Rufus).
2. Télécharger `amonet-tank-v1.2.2.zip` depuis le 1er message du fil XDA (il faut peut-être un compte XDA). Le copier sur une 2e clé USB, ou le retélécharger depuis Ubuntu.
3. Redémarrer le PC sur la clé (touche F12, F8 ou Échap au démarrage selon le PC), puis choisir « Try Ubuntu ».

## Dans Ubuntu (terminal : Ctrl+Alt+T)
```
sudo add-apt-repository universe
sudo apt update
sudo apt install python3 python3-serial adb fastboot
# (anciens noms, si la ligne ci-dessus échoue : android-tools-adb android-tools-fastboot)
sudo systemctl stop ModemManager
sudo systemctl disable ModemManager
```
Puis, dans le dossier où se trouve le zip :
```
unzip amonet-tank-v1.2.2.zip -d amonet && cd amonet
```
(Si le zip contient un sous-dossier, aller dedans : `ls` puis `cd <dossier>`.)

## Ouvrir le stick
- Débrancher tout. Faire levier sur la jointure de la coque avec le médiator, sur le côté.
- Sortir la carte et **retirer le capot métallique** au-dessus des puces (il est clipsé).

## Le point à court-circuiter (photo du guide)
- Carte vue côté puces, prise HDMI à **gauche** :
  - grosse puce de gauche : **MEDIATEK MT8127** ;
  - grosse puce de droite : **SK hynix** (la mémoire) ;
  - le point **CLK** est une **toute petite résistance juste sous le coin inférieur droit de la puce MediaTek**, entre les deux puces, repérée « CLK » en rouge sur la photo.
- **GND** (la masse) : n'importe quelle partie du **cadre métallique** du blindage (ce qui reste soudé sur la carte).
- Le court-circuit consiste à toucher **en même temps** la résistance CLK et la masse avec la pince.
- Photo de référence : pièce jointe « Fire-TV-Stick-2-(tank).jpg » du 1er message XDA.

## Déblocage
1. Lancer : `sudo ./bootrom-step.sh`. Il affiche **« Waiting for bootrom »**.
2. Faire le court-circuit CLK ↔ GND, et **pendant qu'on le maintient**, brancher le câble micro-USB (stick ↔ PC, prise **USB 2.0** de préférence).
3. Le script doit détecter le stick. Vérification possible dans un 2e terminal : `lsusb`
   - `0e8d:0003 MediaTek ... MT6227 phone` : **bon** (mode bootrom) ;
   - `0e8d:2000 MediaTek ... Preloader` : mauvais mode, débrancher et recommencer ;
   - **rien du tout** : stick probablement fabriqué après décembre 2019, donc non débloquable.
4. Quand le script dit de **retirer le court-circuit** : retirer la pince, puis appuyer sur **Entrée**.
5. Attendre la fin. S'il bloque : Ctrl+C, débrancher, et recommencer à l'étape 1.
6. Le stick redémarre en fastboot débloqué. Lancer : `sudo ./fastboot-step.sh`
7. Le stick redémarre dans **TWRP**. C'est gagné.

## Règles importantes après déblocage
- Ne flasher boot ou recovery **que via TWRP** (TWRP les patche à la volée). Jamais via FlashFire ou d'autres outils, sinon le stick ne démarrera plus.
- Ensuite, à faire ensemble : bloquer les mises à jour OTA, installer Magisk ou une ROM pré-rootée, supprimer l'accueil Amazon et le bloatware, puis installer le launcher léger.
