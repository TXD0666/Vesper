#!/bin/sh
set -eu
dest="${1:-./build/test-snapshots}"
mkdir -p "$dest"
fetch(){
    curl -fsSL --proto '=https' --proto-redir '=https' --max-time 25 --max-filesize 4000000 -o "$dest/$1" "$2"
}
fetch ms 'https://www.mosfilm.ru/search/?search=%D0%A1%D0%BE%D0%BB%D1%8F%D1%80%D0%B8%D1%81'
fetch free 'https://redheadsound.studio/besplatnye-filmy'
fetch free2 'https://redheadsound.studio/besplatnye-serialy'
fetch ia3 'https://archive.org/metadata/TheGeneral1926'
while read -r key name; do
    fetch "$key" "https://www.mosfilm.ru/cinema/films/$name/"
done <<'FILMS'
mos1 ivan-vasilevich-menyaet-professiyu
mb brilliantovaya-ruka
mc kavkazskaya-plennitsa-ili-novye-priklyucheniya-shurika
ma solyaris
mg operatsiya-y-i-drugie-priklyucheniya-shurika
me stalker
mf1 lyubov-i-golubi
md moskva-slezam-ne-verit
mi kin-dza-dza
mh sluzhebnyy-roman
mj ironiya-sudby-ili-s-legkim-parom
FILMS

# Optional page fixtures for the public website parsers. No video files.
if [ "${VESPER_FETCH_WEB:-0}" = "1" ]; then
    while read -r key address; do
        fetch "$key" "$address"
    done <<'PUBLIC_PAGES'
r0 https://go.hdrezka.pro/index.php?do=search&subaction=search&story=Interstellar
d0 https://go.hdrezka.pro/85728-interstellar-interstellar-2014.html
l0 https://lordfilm.org/index.php?do=search&subaction=search&story=%D0%98%D0%BD%D1%82%D0%B5%D1%80%D1%81%D1%82%D0%B5%D0%BB%D0%BB%D0%B0%D1%80
p0 https://lordfilm.org/670-film-interstellar-2014v44.html
r1 https://go.hdrezka.pro/index.php?do=search&subaction=search&story=Dune
d1 https://go.hdrezka.pro/127410-diuna-dune-2021.html
l1 https://lordfilm.org/index.php?do=search&subaction=search&story=%D0%94%D1%8E%D0%BD%D0%B0
p1 https://lordfilm.org/2491-film-djuna-2021.html
r2 https://go.hdrezka.pro/index.php?do=search&subaction=search&story=Inception
d2 https://go.hdrezka.pro/85738-nachalo-inception-2010.html
l2 https://lordfilm.org/index.php?do=search&subaction=search&story=%D0%9D%D0%B0%D1%87%D0%B0%D0%BB%D0%BE
r3 https://go.hdrezka.pro/index.php?do=search&subaction=search&story=The%20Fast%20and%20the%20Furious
d3 https://go.hdrezka.pro/85601-forsazh-fast-and-furious-2001.html
l3 https://lordfilm.org/index.php?do=search&subaction=search&story=%D0%A4%D0%BE%D1%80%D1%81%D0%B0%D0%B6
p3 https://lordfilm.org/67-film-forsazh-2001.html
r4 https://go.hdrezka.pro/index.php?do=search&subaction=search&story=The%20Hangover
d4 https://go.hdrezka.pro/85329-malchishnik-v-vegase-hangover-2009.html
l4 https://lordfilm.org/index.php?do=search&subaction=search&story=%D0%9C%D0%B0%D0%BB%D1%8C%D1%87%D0%B8%D1%88%D0%BD%D0%B8%D0%BA%20%D0%B2%20%D0%92%D0%B5%D0%B3%D0%B0%D1%81%D0%B5
p4 https://lordfilm.org/2091-film-malchishnik-v-vegase-2009.html
r5 https://go.hdrezka.pro/index.php?do=search&subaction=search&story=Breaking%20Bad
d5 https://go.hdrezka.pro/57926-vo-vse-tyazhkie-breaking-bad-2008.html
l5 https://lordfilm.org/index.php?do=search&subaction=search&story=%D0%92%D0%BE%20%D0%B2%D1%81%D0%B5%20%D1%82%D1%8F%D0%B6%D0%BA%D0%B8%D0%B5
p5 https://lordfilm.org/2170-serial-vo-vse-tjazhkie-2008.html
ll4 https://lordfilm.org/index.php?do=search&subaction=search&story=%D0%9D%D0%B0%D1%87%D0%B0%D0%BB%D0%BE%202010
pp4 https://lordfilm.org/664-film-nachalo-2010v50.html
v0 https://go.hdrezka.pro/index.php?do=search&subaction=search&story=Tron%3A%20Ares
vv0 https://go.hdrezka.pro/121085-tron-ares-tron-ares-2025.html
v1 https://go.hdrezka.pro/index.php?do=search&subaction=search&story=Zootopia%202
vv1 https://go.hdrezka.pro/122169-zveropolis-2-zootopia-2-2025.html
v4 https://go.hdrezka.pro/index.php?do=search&subaction=search&story=Oppenheimer
vv4 https://go.hdrezka.pro/101639-oppengeimer-oppenheimer-2023.html
PUBLIC_PAGES
fi
