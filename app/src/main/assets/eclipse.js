(function (request) {
    // Only the visible player on a readable, same-origin frame can enter cinema mode.
    // Do not export URLs, cookies, HTML or script state.
    var styleId='vesper-cinema-layout';
    var sheet=document.getElementById(styleId);
    if(request.action==='close'){
        if(sheet)sheet.remove();
        document.querySelectorAll('[data-vesper-theater]').forEach(function(e){e.removeAttribute('data-vesper-theater')});
        return null;
    }
    var box=document.querySelector('#page__player, #preroll');
    if(!box)return null;
    var frame=Array.from(box.querySelectorAll('iframe')).find(function(f){return f.offsetWidth>100 && f.offsetHeight>70;});
    var doc=frame && frame.contentDocument;
    if(!doc)return null;
    var video=Array.from(doc.querySelectorAll('video')).find(function(v){
        return v.offsetWidth>100 && isFinite(v.duration) && v.duration>900 && v.duration<=43200;
    });
    if(!video)return null;
    if(!sheet){
        sheet=document.createElement('style');
        sheet.id=styleId;
        sheet.textContent='html,body{overflow:hidden!important;width:100%!important;max-width:100vw!important} .wrapper__container--main{z-index:2147483646!important} iframe[data-vesper-theater]{position:fixed!important;inset:0!important;left:0!important;top:0!important;width:100vw!important;height:100vh!important;max-width:none!important;max-height:none!important;margin:0!important;padding:0!important;background:black!important;z-index:2147483647!important;border:none!important}';
        document.head.appendChild(sheet);
    }
    frame.setAttribute('data-vesper-theater','1');
    var rect=frame.getBoundingClientRect();
    var w=frame.contentWindow;
    var menu=Array.from(doc.querySelectorAll('select')).filter(function(s){return !s.disabled && (s.offsetWidth&&s.offsetHeight||/quality|resolution|качеств/i.test([s.name,s.id,s.getAttribute('aria-label')].join(' ')))}).slice(0,6);
    var tracks=menu.map(function(s){
        var items=Array.from(s.options).slice(0,120).map(function(o){return o.text.slice(0,42)});
        var label=items.join(' ');
        var kind=[s.name,s.id,s.getAttribute('aria-label')].join(' ');
        var quality=/quality|качеств|resolution/i.test(kind)||/(?:^|\s)(?:144|240|360|480|540|720|1080|1440|2160|4320)\s*[pр](?:\s|$)|\b[48]K\b/i.test(label);
        return {key:quality?'Качество':/season|сезон/i.test(label)?'Сезон':/episode|сери[яи]/i.test(label)?'Серия':'Звук',index:s.selectedIndex,items:items};
    });
    var captions=Array.from(video.textTracks||[]).filter(function(t){return t.kind==='subtitles'||t.kind==='captions'});
    if (captions.length && menu.length<7)tracks.push({key:'Субтитры',index:1+captions.findIndex(function(t){return t.mode==='showing'}),items:['Выкл'].concat(captions.slice(0,40).map(function(t,i){return (t.label||t.language||String(i+1)).slice(0,42)}))});
    var qualityButtons=[];
    if(tracks.length<8 && !tracks.some(function(t){return t.key==='Качество'})){
        qualityButtons=Array.from(doc.querySelectorAll('button[data-quality],button[data-plyr="quality"],[role="menuitemradio"][data-quality],[role="menuitemradio"][data-plyr="quality"]')).filter(function(button){
            return !button.form && !button.disabled && /^(?:авто|auto|[48]K|(?:144|240|360|480|540|720|1080|1440|2160|4320)\s*[pр]?)$/i.test(button.textContent.trim());
        }).slice(0,12);
        if(qualityButtons.length)tracks.push({key:'Качество',items:qualityButtons.map(function(b){return b.textContent.trim()}),index:qualityButtons.findIndex(function(b){return b.getAttribute('aria-checked')==='true'||b.getAttribute('aria-pressed')==='true'})});
    }
    // Only use the active player's exposed controls. Never read or rewrite its media URLs.
    var qualityApi=null;
    if(!tracks.some(function(t){return t.key==='Качество'})){
        var apiLabels=[],apiIndex=-1;
        try{
            var h=w.hls;
            if(h && h.media===video && h.levels && h.levels.length>1 && h.levels.length<=24 && 'currentLevel' in h){
                apiLabels=['Авто'].concat(h.levels.map(function(v){return v.height?v.height+'p':Math.round(v.bitrate/1000)+' кбит/с'}));
                apiIndex=h.autoLevelEnabled?0:h.currentLevel+1;
                qualityApi=function(n){h.currentLevel=n-1};
            }
        }catch(e){}
        if(!qualityApi)try{
            var holder=video.closest('.video-js');
            var player=holder && w.videojs.getPlayer(holder.id);
            var levels=player && player.qualityLevels();
            if(levels && levels.length>1 && levels.length<=24){
                var variants=Array.from(levels);
                apiLabels=['Авто'].concat(variants.map(function(v){return v.height?v.height+'p':Math.round(v.bitrate/1000)+' кбит/с'}));
                apiIndex=variants.every(function(v){return v.enabled})?0:variants.findIndex(function(v){return v.enabled})+1;
                qualityApi=function(n){if(n)variants[n-1].enabled=true;variants.forEach(function(v,i){v.enabled=!n||i===n-1})};
            }
        }catch(e){}
        if(!qualityApi)try{
            var boxJw=video.closest('.jwplayer');
            var jw=boxJw && w.jwplayer(boxJw.id);
            var sizes=jw && jw.getQualityLevels();
            if(sizes && sizes.length>1 && sizes.length<=24 && typeof jw.setCurrentQuality==='function'){
                apiLabels=sizes.map(function(v){return String(v.label||v.height+'p').slice(0,32)});
                apiIndex=jw.getCurrentQuality();
                qualityApi=function(n){jw.setCurrentQuality(n)};
            }
        }catch(e){}
        if(qualityApi)tracks.push({key:'Качество',items:apiLabels,index:apiIndex});
    }
    function play(){
        var task=video.play();
        if(task)task.catch(function(){});
    }
    switch(request.action){
        case 'start':
            if(video.paused && video.currentTime<0.5){
                // Delegate the user's Watch action to the original center play button.
                var elements=doc.elementsFromPoint(w.innerWidth/2,w.innerHeight/2);
                var b=elements[0] && elements[0].closest('button');
                if(b && !b.form && b.closest('#player .player-paused') && elements.includes(video))b.click();
                else if(elements[0]===video)play();
            }
            break;
        case 'toggle':
            if(video.paused)play();else video.pause();
            break;
        case 'pause':video.pause();break;
        case 'play':play();break;
        case 'rate':video.playbackRate=Math.min(2,Math.max(0.5,request.value));break;
        case 'seek':video.currentTime=Math.max(0,Math.min(video.duration,request.value/1000));break;
        case 'volume':video.volume=Math.min(1,Math.max(0,request.value));video.muted=video.volume===0;break;
        case 'fit':video.style.objectFit=video.style.objectFit==='cover'?'contain':'cover';break;
        case 'track':
            if(qualityApi && request.group===tracks.length-1){
                if(Number.isInteger(request.value)&&request.value>=0&&request.value<apiLabels.length)try{qualityApi(request.value)}catch(e){}
                break;
            }
            if(qualityButtons.length && request.group===tracks.length-1){
                var choice=qualityButtons[request.value];
                if(choice && !choice.form)choice.click();
                break;
            }
            if(captions.length && request.group===menu.length){
                captions.forEach(function(t,i){t.mode=i+1===request.value?'showing':'disabled'});
                break;
            }
            var s=menu[request.group];
            if(s && s.options[request.value] && !s.options[request.value].disabled && s.selectedIndex!==request.value){
                s.selectedIndex=request.value;
                s.dispatchEvent(new w.Event('input',{bubbles:true}));
                s.dispatchEvent(new w.Event('change',{bubbles:true}));
            }
            break;
    }
    return {duration:Math.round(video.duration*1000),position:Math.round(video.currentTime*1000),
        fitted:Math.abs(rect.x)<4&&Math.abs(rect.y)<4&&rect.width>=innerWidth*.95&&rect.height>=innerHeight*.95,
        playing:!video.paused&&!video.ended,ready:video.readyState,ended:video.ended,
        tracks:tracks,rate:video.playbackRate,volume:video.muted?0:video.volume,height:video.videoHeight};
})
