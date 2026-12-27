(function (request) {
    // Only the visible player on a readable, same-origin frame can enter cinema mode.
    // Do not export URLs, cookies, HTML or script state.
    var styleId='vesper-cinema-layout';
    var sheet=document.getElementById(styleId);
    if(request.action==='close'){
        if(sheet)sheet.remove();
        document.querySelectorAll('iframe[data-vesper-theater]').forEach(function(f){
            var d=f.contentDocument;
            if(d){
                ['vesper-caption191','vesper-preview191'].forEach(function(id){var x=d.getElementById(id);if(x)x.remove()});
                var v=d.querySelector('video[data-vesper-fit]');
                if(v){v.style.objectFit=v.getAttribute('data-vesper-fit');v.removeAttribute('data-vesper-fit')}
            }
        });
        document.querySelectorAll('[data-vesper-theater]').forEach(function(e){e.removeAttribute('data-vesper-theater')});
        return null;
    }
    var box=document.querySelector('#page__player, #preroll, .pmovie__player, .fplayer, .boxfilm, .player-drop.visible, .kg-video-container, .video-container, .player-drop, .js-player-container');
    if(!box)return null;
    var frame=Array.from(box.querySelectorAll('iframe')).find(function(f){return f.offsetWidth>100 && f.offsetHeight>70;});
    var doc=frame && frame.contentDocument;
    if(!doc)return null;
    var video=Array.from(doc.querySelectorAll('video')).find(function(v){
        return v.offsetWidth>100 && isFinite(v.duration) && v.duration>(request.serial22?120:900) && v.duration<=43200;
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
    var qualityWord=/quality|resolution|качеств|разрешени/i;
    function parseLabel(text){
        var m=String(text||'').trim().match(/^(?:auto(?:matic)?|авто(?:матически)?|(?:uhd|full\s*hd|hd|sd|4k|8k)?\s*(?:(?:\d{3,4}\s*[x×]\s*)?(?:144|180|240|270|288|360|432|480|486|540|544|576|720|1080|1440|2160|4320)\s*[pр]?(?:30|50|60)?\s*(?:\(?\s*(?:uhd|full\s*hd|hd|sd|4k|8k)\s*\)?)?|[48]k))$/i);
        return m?m[0].trim().slice(0,40):'';
    }
    function selected(b){
        return b.getAttribute('aria-checked')==='true'||b.getAttribute('aria-pressed')==='true'||
            b.getAttribute('aria-selected')==='true'||/(?:^|\s)(?:is-)?(?:active|selected|current)(?:[_-]|\s|$)/i.test(b.className||'');
    }
    // A site may keep its settings list mounted while the gear menu is collapsed.
    // Accept only whole, unambiguous groups inside the active player's document.
    function qualityList(){
        var lists=Array.from(doc.querySelectorAll('ul,ol,[role="radiogroup"],[role="listbox"],[role="menu"],.vjs-menu-content,.shaka-resolutions')).slice(0,80);
        for(var group of lists){
            if(!group.children||group.children.length<2||group.children.length>24||group.closest('a,form,nav'))continue;
            var options=Array.from(group.children);
            if(!options.every(function(el){
                return /^(LI|DIV|BUTTON)$/i.test(el.tagName)&&!el.disabled&&!el.form&&
                  el.getAttribute('aria-disabled')!=='true'&&!el.querySelector('a,form,iframe,input,button')&&parseLabel(el.textContent);
            }))continue;
            var labels=options.map(function(el){return parseLabel(el.textContent)});
            if(new Set(labels).size!==labels.length||!labels.some(function(t){return /[pр]|[48]k/i.test(t)}))continue;
            var titled=qualityWord.test([group.className,group.id,group.getAttribute('aria-label')].join(' '));
            var parent=group.parentElement;
            for(var i=0;!titled&&parent&&i<3;i++,parent=parent.parentElement){
                var label=parent.querySelector('[class*="title"],[role="heading"],[data-quality],legend');
                if(label&&qualityWord.test(String(label.textContent).slice(0,50)))titled=true;
            }
            var marked=options.filter(selected);
            if(!titled && !(marked.length===1&&options.every(function(el){return /^item[_-]/.test(el.className)})))continue;
            return options;
        }
        return [];
    }
    var menu=Array.from(doc.querySelectorAll('select')).filter(function(s){
        if(s.disabled||!s.options||s.options.length===0)return false;
        var list=Array.from(s.options).slice(0,120);
        var isQuality=qualityWord.test([s.name,s.id,s.getAttribute('aria-label')].join(' '))||
          (list.length>1&&list.every(function(o){return parseLabel(o.text)})&&list.some(function(o){return /[pр]\b|[48]k/i.test(o.text)}));
        return isQuality?list.length>1:!!(s.offsetWidth&&s.offsetHeight);
    }).slice(0,6);
    var tracks=menu.map(function(s){
        var items=Array.from(s.options).slice(0,120).map(function(o){return o.text.slice(0,42)});
        var label=items.join(' ');
        var kind=[s.name,s.id,s.getAttribute('aria-label')].join(' ');
        var quality=qualityWord.test(kind)||(items.length>1&&items.every(parseLabel)&&items.some(function(t){return /[pр]\b|[48]k/i.test(t)}));
        return {key:quality?'Качество':/season|сезон/i.test(label)?'Сезон':/episode|сери[яи]/i.test(label)?'Серия':'Звук',index:s.selectedIndex,items:items};
    });
    var captions=Array.from(video.textTracks||[]).filter(function(t){return t.kind==='subtitles'||t.kind==='captions'});
    if (captions.length && menu.length<7)tracks.push({key:'Субтитры',index:1+captions.findIndex(function(t){return t.mode==='showing'}),items:['Выкл'].concat(captions.slice(0,40).map(function(t,i){return (t.label||t.language||String(i+1)).slice(0,42)}))});
    var qualityButtons=[];
    if(tracks.length<8 && !tracks.some(function(t){return t.key==='Качество'})){
        qualityButtons=Array.from(doc.querySelectorAll('button[data-quality],button[data-plyr="quality"],[role="menuitemradio"][data-quality],[role="menuitemradio"][data-plyr="quality"],button[data-resolution],.shaka-resolutions button')).filter(function(button){
            return !button.form&&!button.disabled&&(!button.closest||!button.closest('form,a,nav'))&&parseLabel(button.textContent);
        }).slice(0,24);
        if(qualityButtons.length<2){
            var group191=qualityList();
            if(group191.length)qualityButtons=group191;
        }

    }
    // Only use the active player's exposed controls. Never read or rewrite its media URLs.
    var qualityApi=null;
    if(tracks.length<8){
        var apiLabels=[],apiIndex=-1;
        try{
            var h=[video.hls,w.hls,w.player&&w.player.hls,video.plyr&&video.plyr.hls,w.hlsPlayer].find(function(item){return item&&item.media===video&&item.levels&&item.levels.length>1});
            if(h && h.media===video && h.levels && h.levels.length>1 && h.levels.length<=24 && 'currentLevel' in h){
                apiLabels=['Авто'].concat(h.levels.map(function(v){return v.height?v.height+'p':Math.round(v.bitrate/1000)+' кбит/с'}));
                apiIndex=h.autoLevelEnabled?0:h.currentLevel+1;
                qualityApi=function(n){
                    if(n&&h.autoLevelCapping>=0&&h.autoLevelCapping<n-1)h.autoLevelCapping=-1;
                    h.currentLevel=n-1;
                };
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
        if(!qualityApi)try{
            var plyr=video.plyr;
            if(plyr&&plyr.media===video&&Array.isArray(plyr.options.quality)){
                var sizesP=plyr.options.quality.filter(function(v){return Number.isInteger(v)&&v>=144&&v<=4320});
                if(sizesP.length>1&&sizesP.length<=24){
                    apiLabels=sizesP.map(function(v){return v+'p'});
                    apiIndex=sizesP.indexOf(plyr.quality);
                    qualityApi=function(n){plyr.quality=sizesP[n]};
                }
            }
        }catch(e){}
        if(!qualityApi)try{
            var sh=w.shakaPlayer||w.player;
            if(sh&&sh.getMediaElement&&sh.getMediaElement()===video&&sh.getVariantTracks&&sh.configure&&sh.selectVariantTrack){
                var variantsS=sh.getVariantTracks(),activeS=variantsS.find(function(v){return v.active});
                var sizesS=variantsS.filter(function(v){return v.height&&activeS&&v.language===activeS.language&&v.audioId===activeS.audioId});
                if(sizesS.length>1&&sizesS.length<=24){
                    apiLabels=['Авто'].concat(sizesS.map(function(v){return v.height+'p'}));
                    apiIndex=sh.getConfiguration().abr.enabled?0:sizesS.indexOf(activeS)+1;
                    qualityApi=function(n){sh.configure('abr.enabled',n===0);if(n)sh.selectVariantTrack(sizesS[n-1],true)};
                }
            }
        }catch(e){}
        if(!qualityApi)try{
            var dp=w.dashPlayer||w.player;
            if(dp&&dp.getVideoElement&&dp.getVideoElement()===video&&dp.getSettings&&dp.updateSettings){
                var modern=!!(dp.getRepresentationsByType&&dp.setRepresentationForTypeById&&dp.getCurrentRepresentationForType);
                var choices=modern?dp.getRepresentationsByType('video'):dp.getBitrateInfoListFor('video');
                if(choices&&choices.length>1&&choices.length<=24&&choices.every(function(t){return t.height>0&&(modern?t.id!=null:Number.isInteger(t.qualityIndex))})){
                    var adaptive=dp.getSettings().streaming.abr.autoSwitchBitrate.video;
                    var current=modern?dp.getCurrentRepresentationForType('video').id:dp.getQualityFor('video');
                    apiLabels=['Авто'].concat(choices.map(function(t){return t.height+'p'}));
                    apiIndex=adaptive?0:choices.findIndex(function(t){return (modern?t.id:t.qualityIndex)===current})+1;
                    qualityApi=function(n){
                        var options={streaming:{abr:{autoSwitchBitrate:{video:n===0}}}};
                        dp.updateSettings(w.JSON?w.JSON.parse(JSON.stringify(options)):options);
                        if(n){
                            if(modern)dp.setRepresentationForTypeById('video',choices[n-1].id,true);
                            else dp.setQualityFor('video',choices[n-1].qualityIndex,true);
                        }
                    };
                }
            }
        }catch(e){}
        // The site's hidden select can lag behind its active adaptive player.
        // Keep indices aligned with DOM controls when replacing it.
        if(qualityApi){
            for(var j20=menu.length-1;j20>=0;j20--){
                if(tracks[j20].key==='Качество'){tracks.splice(j20,1);menu.splice(j20,1)}
            }
            tracks.push({key:'Качество',items:apiLabels,index:apiIndex});
        }
        else if(qualityButtons.length>=2)
            tracks.push({key:'Качество',items:qualityButtons.map(function(b){return parseLabel(b.textContent)}),index:qualityButtons.findIndex(selected)});
        else if(qualityButtons.length===1&&!selected(qualityButtons[0])&&
            parseLabel(qualityButtons[0].textContent)!==video.videoHeight+'p')
            tracks.push({key:'Качество',items:[parseLabel(qualityButtons[0].textContent)],index:-1});
        else qualityButtons=[];
    }
    function play(){
        var task=video.play();
        if(task)task.catch(function(){});
    }
    function preview(ms){
        var old=doc.getElementById('vesper-preview191');
        if(old)old.remove();
        if(ms<0||!Number.isFinite(ms)||video.mediaKeys)return;
        // Only a published, same-origin WebVTT storyboard. No sampling protected frames.
        var track=Array.from(video.textTracks||[]).find(function(t){return t.kind==='metadata'&&t.cues&&t.cues.length>0&&t.cues.length<=6000});
        if(!track)return;
        var cue=Array.from(track.cues).find(function(c){return c.startTime<=ms/1000&&c.endTime>ms/1000});
        if(!cue||typeof cue.text!=='string')return;
        var match=cue.text.trim().match(/^([^\s#]{1,512}\.(?:jpe?g|png|webp))(?:#xywh=(\d{1,5}),(\d{1,5}),(\d{1,4}),(\d{1,4}))?$/i);
        if(!match)return;
        var ref=Array.from(video.querySelectorAll('track')).find(function(el){return el.track===track});
        var url=new URL(match[1],ref&&ref.src||doc.baseURI);
        if(url.protocol!=='https:'||url.origin!==doc.location.origin||url.username||url.password)return;
        var node=doc.createElement('div'),image=doc.createElement('img');
        node.id='vesper-preview191';
        node.style.cssText='position:fixed;left:50%;top:42%;transform:translate(-50%,-50%);z-index:2147483647;pointer-events:none;overflow:hidden;border-radius:8px;width:144px;height:81px';
        image.style.cssText='display:block;width:100%;height:100%;object-fit:contain;max-width:none;max-height:none';
        if(match[2]){
            if(+match[4]<16||+match[5]<16)return;
            var ratio=144/Number(match[4]);
            node.style.height=Math.min(110,Number(match[5])*ratio)+'px';
            image.style.width='auto';image.style.height='auto';
            image.style.transformOrigin='0 0';
            image.style.transform='scale('+ratio+') translate(-'+match[2]+'px,-'+match[3]+'px)';
        }
        image.referrerPolicy='no-referrer';image.src=url.href;
        node.appendChild(image);doc.body.appendChild(node);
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
        case 'fit':
            if(video.hasAttribute&&!video.hasAttribute('data-vesper-fit'))video.setAttribute('data-vesper-fit',video.style.objectFit||'');
            video.style.objectFit=video.style.objectFit==='cover'?'contain':'cover';break;
        case 'preview':try{preview(request.value)}catch(e){}break;
        case 'caption':
            var style=doc.getElementById('vesper-caption191')||doc.createElement('style');
            style.id='vesper-caption191';
            var scale=Math.min(180,Math.max(70,Number(request.value)||100));
            var color=['white','#ffdc78','#adf5ff'][request.group]||'white';
            style.textContent='video::cue{color:'+color+'!important;background:rgba(0,0,0,.76)!important;font-size:'+scale+'%!important}';
            if(!style.parentNode)doc.head.appendChild(style);break;
        case 'track':
            // Resolve a pre-start level from the current menu, never a stale index.
            if(request.beforePlay && request.label==='Качество' && !video.currentTime){
                request.group=tracks.findIndex(function(t){return t.key===request.label});
                if(request.group<0)break;
                request.value=tracks[request.group].items.indexOf(request.expected);
            }
            var requested=tracks[request.group];
            if(!requested||!Number.isInteger(request.value)||request.value<0||request.value>=requested.items.length||
                (request.label&&request.label!==requested.key)||(request.expected&&request.expected!==requested.items[request.value]))break;
            if((requested.key==='Качество'||requested.key==='Звук')&&request.value!==requested.index&&video.addEventListener&&video.currentTime>8&&!video.ended){
                // Some HTML5 controls reset the same element's clock to zero on a manual level change.
                if(video._vesperKeep20)video.removeEventListener('loadedmetadata',video._vesperKeep20);
                var before=video.currentTime, durationBefore=video.duration, until=Date.now()+10000;
                var speedBefore=video.playbackRate, pausedBefore=video.paused;
                var keep=function(){
                    if(Date.now()>until||video.currentTime>3||!Number.isFinite(video.duration)||Math.abs(video.duration-durationBefore)>3)return;
                    try{
                        video.currentTime=Math.min(before,video.duration-.25);
                        video.playbackRate=speedBefore;
                        if(!pausedBefore&&video.paused)play();
                        if(pausedBefore&&!video.paused)video.pause();
                    }catch(e){}
                };
                video._vesperKeep20=keep;
                video.addEventListener('loadedmetadata',keep,{once:true});
                w.setTimeout(function(){video.removeEventListener('loadedmetadata',keep);if(video._vesperKeep20===keep)delete video._vesperKeep20},10000);
            }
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
    var buffer=0,dropped=-1,frames=-1,bitrate=0,estimate=0;
    try{
        for(var j=0;j<video.buffered.length;j++){
            if(video.buffered.start(j)<=video.currentTime&&video.buffered.end(j)>=video.currentTime)buffer=video.buffered.end(j)-video.currentTime;
        }
    }catch(e){}
    try{
        var metric=video.getVideoPlaybackQuality();
        dropped=metric.droppedVideoFrames;frames=metric.totalVideoFrames;
    }catch(e){}
    try{
        var activeHls=w.hls||video.hls;
        if(activeHls&&activeHls.media===video){
            var level=activeHls.levels[activeHls.currentLevel];
            bitrate=level&&level.bitrate||0;
            estimate=Number.isFinite(activeHls.bandwidthEstimate)?activeHls.bandwidthEstimate:0;
        }
    }catch(e){}
    return {qualityApi:!!qualityApi,width:video.videoWidth,buffer:Math.round(buffer),dropped:dropped,frames:frames,bitrate:bitrate,estimate:estimate,
        error:video.error&&video.error.code||0,seeking:!!video.seeking,
        duration:Math.round(video.duration*1000),position:Math.round(video.currentTime*1000),
        fitted:Math.abs(rect.x)<4&&Math.abs(rect.y)<4&&rect.width>=innerWidth*.95&&rect.height>=innerHeight*.95,
        playing:!video.paused&&!video.ended,ready:video.readyState,ended:video.ended,
        tracks:tracks,rate:video.playbackRate,volume:video.muted?0:video.volume,height:video.videoHeight};
})
