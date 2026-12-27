(function (prefs) {
    // No bridge or URL inspection. Restrict interaction to visible playback controls.
    var box = document.querySelector(prefs.selector);
    // Some mobile layouts replace their original player container after hydration.
    if (prefs.selector==='.video-container' && (!box || !box.querySelector('iframe')))
        box=document.querySelector('.js-player-container');
    if (!box || !box.querySelector('iframe')) return null;
    var state = { found:true };
    var frames = Array.from(box.querySelectorAll('iframe'));
    var active = frames.find(function (f) { return f.offsetWidth > 100 && f.offsetHeight > 70; });
    if (prefs.center) (active || box).scrollIntoView({block:'center'});
    var doc = active && active.contentDocument;
    if (!doc) return state;
    state.readable = true;
    if (doc.body && !doc.querySelector('video') && doc.readyState==='complete'){
        var message=(doc.body.innerText||'').trim().slice(0,400);
        state.unavailable=/видео (?:удалено|недоступно|заблокировано)|файл не найден|video (?:unavailable|not found)|ошибка загрузки видео|player_load_fail/i.test(message);
    }
    var selects = Array.from(doc.querySelectorAll('select')).filter(function (s) {
        return s.offsetWidth && s.offsetHeight && !s.disabled;
    });
    function change(s,i) {
        if (s.selectedIndex === i) return;
        s.selectedIndex = i;
        s.dispatchEvent(new doc.defaultView.Event('input',{bubbles:true}));
        s.dispatchEvent(new doc.defaultView.Event('change',{bubbles:true}));
    }
    function matchVoice(label) {
        var tag = label.toLowerCase().trim();
        if (prefs.voice === 'Дубляж') return /^рус.*дубл|^дубл/.test(tag);
        if (prefs.voice === 'Оригинал') return /original|оригинал/.test(tag);
        if (prefs.voice === 'Red Head Sound') return /red\s*head\s*sound|^rhs$/.test(tag);
        return tag.indexOf(prefs.voice.toLowerCase()) === 0 && !/укр/.test(tag);
    }
    if(prefs.serial||prefs.credits222)try{
        /*episode22*/
    }catch(_){}
    var media = Array.from(doc.querySelectorAll('video')).find(function (v) {
        return isFinite(v.duration) && v.duration > (state.episode ? 120 : 900) && v.duration <= 43200;
    });
    state.loading = !!doc.querySelector('video') && !media;
    var running = media && !media.paused && media.currentTime > 0;
    for (var field of (state.grid22 ? [] : ['season','episode'])) {
        var regex = field === 'season' ? /^(\d+)\s*(?:season|сезон)/i : /^(\d+)\s*(?:episode|серия)/i;
        for (var select of selects) {
            var op = select.options[select.selectedIndex];
            var m = op && op.text.trim().match(regex);
            if (!m) continue;
            state[field] = Number(m[1]);
            if (prefs[field] && prefs[field] !== state[field] && !running) {
                var idx = Array.from(select.options).findIndex(function (o) {
                    var found = o.text.trim().match(regex);
                    return found && Number(found[1]) === prefs[field];
                });
                if (idx >= 0) {
                    change(select,idx);
                    state.changed = field;
                    return state;
                }
            }
        }
    }
    if (prefs.voice && !running && !state.wait22) {
        for (var s of selects) {
            var index = Array.from(s.options).findIndex(function (o) { return matchVoice(o.text); });
            if (index >= 0) {
                change(s,index);
                state.voice = true;
                return state;
            }
        }
    }
    if (media) {
        state.duration = Math.round(media.duration * 1000);
        state.position = Math.round(media.currentTime * 1000);
        state.playing = !!running && !media.ended && media.readyState >= 2 && !media.seeking;
        state.ended = !!media.ended;
        if (!state.wait22 && prefs.resume && state.playing && state.position < 12000 &&
            Math.abs(prefs.duration-state.duration) < 12000 && prefs.resume < state.duration &&
            (!prefs.serial || (state.season === prefs.savedSeason && state.episode === prefs.savedEpisode))) {
            try {
                media.currentTime = prefs.resume / 1000;
                state.restored = true;
            } catch (_) {}
        }
    }
    return state;
})
