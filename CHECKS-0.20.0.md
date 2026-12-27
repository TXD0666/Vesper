# Проверка VESPER 0.20.0

## Прямые потоки

В каталоге 28 фильмов, 52 варианта и 13 независимо размещённых серверов PeerTube. В таблице приведены ссылки на страницы публикаций. Пометки о лицензиях и языке получены от самих серверов. У отдельных фильмов различаются монтаж и титры.

Для каждого варианта я проверил HLS-плейлист, ссылку на вариант потока и начало видео через код приложения в JVM. В отдельной проверке FFmpeg декодировал как минимум три кадра каждого потока. Наличие нескольких ссылок не гарантирует доступ во всех регионах.

| Фильм | Год | Страница источника | Минуты | Лицензия на сервере |
|---|---|---|---:|---|
| Носферату, симфония ужаса | 1922 | [video.infosec.exchange](https://video.infosec.exchange/videos/watch/5047267f-6d2a-4c55-9ad6-c4c6afb06cb7) | 84 | Public Domain Dedication |
| Носферату, симфония ужаса | 1922 | [video.quibcoding.fr](https://video.quibcoding.fr/videos/watch/866ef1ca-d95c-4931-a450-20eb1408e660) | 60 | Attribution - Share Alike |
| Носферату, симфония ужаса | 1922 | [videos.domainepublic.net](https://videos.domainepublic.net/videos/watch/6ac815ef-9b78-4f66-a515-c07c2700bc4a) | 60 | Public Domain Dedication |
| Ночь живых мертвецов | 1968 | [fedi.video](https://fedi.video/videos/watch/1b0c8725-cc08-4b79-9e06-9950cfd3e8bd) | 95 | Public Domain Dedication |
| Ночь живых мертвецов | 1968 | [peertube.watch](https://peertube.watch/videos/watch/e9edf5b7-def6-47c6-ba27-466d63c232b3) | 95 | Public Domain Dedication |
| Ночь живых мертвецов | 1968 | [vod.newellijay.tv](https://vod.newellijay.tv/videos/watch/b1c02111-fd2b-4b60-8889-b08263c2567a) | 95 | Public Domain Dedication |
| Шарада | 1963 | [tube.move-it-online.net](https://tube.move-it-online.net/videos/watch/d056ec4c-35b2-401f-808a-fac80ff72886) | 113 | Public Domain Dedication |
| Шарада | 1963 | [video.quibcoding.fr](https://video.quibcoding.fr/videos/watch/39027b36-02c9-4388-b4db-0d6fe1330f10) | 113 | Attribution - Share Alike |
| Шарада | 1963 | [vod.newellijay.tv](https://vod.newellijay.tv/videos/watch/ac0117a8-7e9f-4e53-838b-d4731745e4ec) | 113 | Public Domain Dedication |
| Генерал | 1926 | [tube-numerique-educatif.apps.education.fr](https://tube-numerique-educatif.apps.education.fr/videos/watch/0e6fff44-4b87-4415-a217-c42c5fe0e93b) | 78 | Attribution |
| Его девушка Пятница | 1940 | [blurt.media](https://blurt.media/videos/watch/f4e8820f-edf3-4450-a9f9-f946c9d91212) | 91 | Public Domain Dedication |
| Его девушка Пятница | 1940 | [fedi.video](https://fedi.video/videos/watch/1b4b392d-7b05-4e73-8659-671003c8fa10) | 91 | Public Domain Dedication |
| Его девушка Пятница | 1940 | [peertube.watch](https://peertube.watch/videos/watch/fa557735-67fd-413e-9773-b666714340fe) | 91 | Public Domain Dedication |
| Его девушка Пятница | 1940 | [vod.newellijay.tv](https://vod.newellijay.tv/videos/watch/f56c8dd2-2901-4bb4-8f9c-191611456c43) | 91 | Public Domain Dedication |
| Метрополис | 1927 | [blurt.media](https://blurt.media/videos/watch/3cdd1c45-123e-4d8a-9a48-a47b6b51deee) | 148 | Public Domain Dedication |
| Метрополис | 1927 | [peertube.uno](https://peertube.uno/videos/watch/dbd005c7-7ca5-40f9-89c3-779feca2a9e2) | 137 | Public Domain Dedication |
| Метрополис | 1927 | [tube-numerique-educatif.apps.education.fr](https://tube-numerique-educatif.apps.education.fr/videos/watch/8b71b772-bda1-4e62-8cd6-ee0ad7af41a5) | 148 | Public Domain Dedication |
| Метрополис | 1927 | [video.infosec.exchange](https://video.infosec.exchange/videos/watch/3c933b56-98fb-4a86-880e-c4e182ac8791) | 118 | Public Domain Dedication |
| Объезд | 1945 | [peertube.watch](https://peertube.watch/videos/watch/6bac4d62-26c2-431b-910d-bb87ebb399dd) | 67 | Public Domain Dedication |
| Объезд | 1945 | [vod.newellijay.tv](https://vod.newellijay.tv/videos/watch/7bc73fc6-b16a-4f79-b2cc-aa57f0775a98) | 68 | Public Domain Dedication |
| Чужестранец | 1946 | [vod.newellijay.tv](https://vod.newellijay.tv/videos/watch/e38ce234-e84a-4fb0-bc70-3eef44baf29f) | 94 | Public Domain Dedication |
| Последний человек на Земле | 1964 | [peertube.watch](https://peertube.watch/videos/watch/54ef7017-f1cf-4fa3-befc-4e812bdbe1e6) | 87 | Public Domain Dedication |
| Последний человек на Земле | 1964 | [video.txw.ca](https://video.txw.ca/videos/watch/da2d4f77-5cbc-40dd-a179-84f8b2867f5d) | 86 | Public Domain Dedication |
| Последний человек на Земле | 1964 | [vod.newellijay.tv](https://vod.newellijay.tv/videos/watch/76d80d06-351f-4182-b7ce-850e37c57cfb) | 86 | Public Domain Dedication |
| План 9 из открытого космоса | 1959 | [peertube.watch](https://peertube.watch/videos/watch/84847133-97f0-4875-8d95-e7a18ecfb545) | 78 | Public Domain Dedication |
| Дом ночных призраков | 1959 | [blurt.media](https://blurt.media/videos/watch/d467d7de-e434-42bb-86dd-c1fa25fd2d2b) | 74 | Public Domain Dedication |
| Дом ночных призраков | 1959 | [video.txw.ca](https://video.txw.ca/videos/watch/7887e020-1e5c-445b-b4a1-0b6b01765576) | 74 | Public Domain Dedication |
| Дом ночных призраков | 1959 | [vod.newellijay.tv](https://vod.newellijay.tv/videos/watch/19610b3f-8492-47e8-8672-118a42a8d775) | 74 | Public Domain Dedication |
| Карнавал душ | 1962 | [fedi.video](https://fedi.video/videos/watch/ee463951-e17f-4a18-9f4e-98d479a51825) | 77 | Public Domain Dedication |
| Карнавал душ | 1962 | [peertube.watch](https://peertube.watch/videos/watch/7396bc40-85cf-4454-a190-8bdf880fcd83) | 77 | Public Domain Dedication |
| Карнавал душ | 1962 | [videos.domainepublic.net](https://videos.domainepublic.net/videos/watch/b40c5e35-6315-47c4-a09a-afcbb102fca8) | 78 | Public Domain Dedication |
| Призрак оперы | 1925 | [fedi.video](https://fedi.video/videos/watch/ffdc56e0-1c00-487a-8153-19a4498915c0) | 94 | Attribution - Non Commercial - Share Alike |
| Наконец в безопасности | 1923 | [peertube.blindskeleton.one](https://peertube.blindskeleton.one/videos/watch/eca870e6-2ecc-4ab4-bdc2-2ab70c0bf8e0) | 73 | Public Domain Dedication |
| Санта-Клаус завоёвывает марсиан | 1964 | [peertube.watch](https://peertube.watch/videos/watch/416701c0-2352-4428-9edf-0fe1df025534) | 69 | Public Domain Dedication |
| Санта-Клаус завоёвывает марсиан | 1964 | [vod.newellijay.tv](https://vod.newellijay.tv/videos/watch/cc293dc1-6a76-4422-b13f-2afd6d63736d) | 80 | Public Domain Dedication |
| Магазинчик ужасов | 1960 | [fedi.video](https://fedi.video/videos/watch/21137e11-17a3-4d3b-a841-2beb7a525f8a) | 71 | Public Domain Dedication |
| Затерянный мир | 1925 | [tube-numerique-educatif.apps.education.fr](https://tube-numerique-educatif.apps.education.fr/videos/watch/e7ffb80e-704e-483e-94cb-b8ffe8d642ca) | 68 | Public Domain Dedication |
| Сита поёт блюз | 2008 | [videos.domainepublic.net](https://videos.domainepublic.net/videos/watch/a5f521dc-7396-41e1-bbeb-70a122700dfb) | 81 | Public Domain Dedication |
| Пароходный Билл | 1928 | [vod.newellijay.tv](https://vod.newellijay.tv/videos/watch/e1f890e1-cf7f-4f6c-aabc-927465f4c41b) | 70 | Public Domain Dedication |
| Летучая мышь | 1959 | [peertube.watch](https://peertube.watch/videos/watch/5828c0ef-dbf6-434d-a765-fadafc6c725f) | 80 | Public Domain Dedication |
| Летучая мышь | 1959 | [vod.newellijay.tv](https://vod.newellijay.tv/videos/watch/f7840c7f-8a0a-4095-814a-a950d09e30d5) | 80 | Public Domain Dedication |
| Собор Парижской Богоматери | 1923 | [peertube.blindskeleton.one](https://peertube.blindskeleton.one/videos/watch/b7b98fac-e240-4ad6-8a4e-f487e9e920a9) | 100 | Public Domain Dedication |
| Фауст | 1926 | [tube.webcontact.de](https://tube.webcontact.de/videos/watch/8bf25515-1e78-4b44-90ed-adadfb6d5ed0) | 100 | Attribution - Non Commercial |
| Фауст | 1926 | [video.quibcoding.fr](https://video.quibcoding.fr/videos/watch/1f4c3333-4138-4ee6-9064-816778ed98e7) | 115 | Attribution - Share Alike |
| Человек, который смеётся | 1928 | [vod.newellijay.tv](https://vod.newellijay.tv/videos/watch/31f68878-04dc-40bb-8451-cbb4d292fd8c) | 110 | Public Domain Dedication |
| Голем | 1920 | [video.infosec.exchange](https://video.infosec.exchange/videos/watch/9cfbe202-37b7-47ad-ab78-a55dfc61824e) | 101 | Public Domain Dedication |
| Самая опасная игра | 1932 | [fedi.video](https://fedi.video/videos/watch/b26d4bc3-0003-44f2-bed1-789223047e28) | 62 | Public Domain Dedication |
| Страх | 1963 | [fedi.video](https://fedi.video/videos/watch/2b547248-0786-48ca-aa9b-0bbb5ae7db8f) | 79 | Public Domain Dedication |
| Страх | 1963 | [tube.move-it-online.net](https://tube.move-it-online.net/videos/watch/b6e83abe-13e5-43c9-bb31-8bae6ff108b5) | 79 | Public Domain Dedication |
| Страх | 1963 | [vod.newellijay.tv](https://vod.newellijay.tv/videos/watch/2e2b7875-e300-4597-9666-b511b2d6fa05) | 79 | Public Domain Dedication |
| Попутчик | 1953 | [fedi.video](https://fedi.video/videos/watch/22fd7ce9-a720-4a95-98ae-a6743a35dea4) | 70 | Public Domain Dedication |
| Маленькая принцесса | 1939 | [peertube.watch](https://peertube.watch/videos/watch/9d0b33d2-d9ed-4214-bbc7-744b655be0e4) | 92 | Public Domain Dedication |

## Воспроизведение

Для каждого сервера я запустил один фильм в Chromium через HLS.js. Тест использовал сетевой адаптер на базе curl для передачи диапазонов байтов. Время включает запуск браузера и ожидание, пока видео пройдёт первую секунду. Из 13 запусков 10 заняли до восьми секунд. На устройстве с Android и в другой сети время может отличаться.

| Сервер | Кадр | До первой секунды, с |
|---|---:|---:|
| blurt.media | 480 × 360 | 6,0 |
| fedi.video | 1440 × 1080 | 5,9 |
| peertube.blindskeleton.one | 992 × 720 | 4,1 |
| peertube.uno | 1280 × 714 | 5,0 |
| peertube.watch | 494 × 360 | 19,8 |
| tube-numerique-educatif.apps.education.fr | 960 × 720 | 10,7 |
| tube.move-it-online.net | 1280 × 720 | 10,5 |
| tube.webcontact.de | 1920 × 1080 | 5,8 |
| video.infosec.exchange | 640 × 480 | 5,6 |
| video.quibcoding.fr | 484 × 360 | 5,3 |
| video.txw.ca | 640 × 360 | 4,2 |
| videos.domainepublic.net | 1280 × 929 | 7,3 |
| vod.newellijay.tv | 1920 × 1038 | 6,0 |

Для проверки управления я сменил качество 54 раза на тестовом видео в Chromium между 480p, 720p и 1080p. После каждой команды менялся размер декодированного кадра и сохранялась позиция. Отдельно проверил четыре переключения HLS и четыре DASH на демонстрационных потоках. В тесте коротких роликов снято ограничение плеера по минимальной длительности. Работа меню стороннего сайта зависит от возможностей его плеера.

На полном метре «Его девушка Пятница» проверено управление качеством через HLS.js в Chromium на двух серверах. На fedi.video кадр переключался с 480p на 240p, затем на 720p, 480p и 240p. На vod.newellijay.tv прошла последовательность 144p → 720p → 360p → 1080p → 720p → 360p. В этих девяти переключениях позиция продолжала расти. Ещё одна команда повторно выбрала уже активные 480p. Она в подсчёт переключений не входит.

## Границы проверки

На 100 фильмах и 30 сериалах я проверил словарь русских названий, на 20 аниме — жанровый фильтр. Эти проверки не измеряют доступность просмотра. Тест длительного сеанса ускоренно моделирует два часа работы таймера и час адаптации битрейта. Физические телефон и телевизор, непрерывная передача по Wi-Fi и доступность у конкретного провайдера с VPN и без него требуют отдельной проверки.
