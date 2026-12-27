(function (doc, prefs, state) {
    // Read only the player's episode controls. Never enumerate links, frames or media URLs.
    const all=(root,sel)=>Array.from(root.querySelectorAll(sel)).slice(0,1200);
    const text=el=>(el.textContent||el.text||'').trim().slice(0,90);
    const active=el=>/(^|\s)(active|selected|current)([_\s-]|$)/i.test(el.className||'') ||
        el.getAttribute('aria-selected')==='true';
    const safe=el=>el && !el.disabled && !el.form && !el.closest('a,form,nav,[disabled],[aria-disabled=true]');
    const match=(str,season)=>{
        const m=str.match(season?/^(?:(\d{1,3})\s*(?:сезон|season)|(?:сезон|season)\s*(\d{1,3}))(?=$|[ .:–-])/i:
            /^(?:(\d{1,4})\s*(?:серия|episode)|(?:серия|episode)\s*(\d{1,4}))(?=$|[ .:–-])/i);
        return m?+(m[1]||m[2]):0;
    };
    const tiles=new Map(),grid={}, choices=new Map(), buckets=new Map();
    const add=(s,e,fn)=>{
        if(!(s>=1&&s<=500&&e>=1&&e<=9999))return;
        if(!grid[s])grid[s]=[];
        if(!grid[s].includes(e)&&grid[s].length<1000){grid[s].push(e);choices.set(s+'/'+e,fn)}
    };
    let season=0,episode=0,back=null;
    const set=(el,i)=>()=>{
        if(el.selectedIndex===i)return;
        el.selectedIndex=i;
        for(const ev of ['input','change'])el.dispatchEvent(new doc.defaultView.Event(ev,{bubbles:true}));
    };
    const selects=all(doc,'select').filter(s=>!s.disabled&&!s.form&&s.options.length>0);
    for(const bySeason of [true,false]){
        for(const s of selects){
            const name=[s.name,s.id,s.getAttribute('aria-label')].join(' ');
            const hint=(bySeason?/season|сезон/i:/episode|серия/i).test(name);
            const ids=Array.from(s.options).slice(0,1000).map(o=>o.disabled?0:
                match(text(o),bySeason)||(hint&&/^\d{1,4}$/.test(text(o))?+text(o):0));
            if(!ids.some(n=>n>0))continue;
            if(bySeason){
                season=ids[s.selectedIndex]||0;
                ids.forEach((v,i)=>{if(v&&v<=500){grid[v]=[];buckets.set(v,set(s,i))}});
            }else{
                if(!season&&!buckets.size)season=1;
                episode=ids[s.selectedIndex]||0;
                ids.forEach((v,i)=>add(season,v,set(s,i)));
            }
            break;
        }
    }
    if(!choices.size){
        // Expanded season groups with one numbered button per episode.
        for(const row of all(doc,'li[class*="season_"],li[class*="season-"]')){
            const head=row.querySelector('button');
            const s=head&&match(text(head),true);
            if(!s)continue;
            for(const li of all(row,'li[class*="episode_"],li[class*="episode-"]')){
                const btn=li.querySelector('button');
                if(!safe(btn)||!/^\d{1,4}$/.test(text(btn)))continue;
                const e=+text(btn);
                add(s,e,()=>btn.click());
                tiles.set(s+"/"+e,{head,btn});
                if(active(li)||active(btn)){season=s;episode=e}
            }
        }
    }
    if(!choices.size){
        // Nested carousel. Selecting a season changes the list before playback changes.
        for(const el of all(doc,'div[class*="item_"]')){
            if(!safe(el)||!/(^|\s)list_/.test(el.parentElement.className))continue;
            const label=text(el);
            const m=label.match(/^(\d{1,4})\s*(?:episode|серия)\s*(\d{1,3})\s*(?:season|сезон)$/i);
            if(m){
                add(+m[2],+m[1],()=>el.click());
                if(active(el)){season=+m[2];episode=+m[1]}
            }else if(/(^|\s)back_/.test(el.className)&&/season|сезон/i.test(label))back=()=>el.click();
            else if(/^\d{1,3}\s*(season|сезон)$/i.test(label)){
                const n=match(label,true);
                if(n){grid[n]=[];buckets.set(n,()=>el.click())}
            }
        }
    }
    if(Object.keys(grid).length)state.grid22=grid;
    if(season&&episode){state.season=season;state.episode=episode}
    if(back)state.nested22=true;
    const v=all(doc,'video').find(o=>o.offsetWidth>100&&o.duration>120)||doc.querySelector('video');
    if(v){
        // Only explicitly labelled chapters or dedicated skip buttons.
        for(const track of Array.from(v.textTracks||[])){
            if(track.kind!=='chapters'||!track.activeCues)continue;
            for(const cue of Array.from(track.activeCues)){
                const to=cue.endTime;
                if(/^(intro|opening|recap|previously|заставка|в предыдущих сериях)$/i.test((cue.text||'').trim())&&
                   to>v.currentTime&&to-v.currentTime<480&&to<v.duration-10){
                    state.skip22=cue.text; if(prefs.skip22===cue.text)v.currentTime=to;
                }
            }
        }
        for(const btn of all(doc,'button')){
            if(safe(btn)&&btn.offsetWidth&&btn.offsetHeight&&/^(skip (intro|opening|recap)|пропустить (заставку|вступление|предыдущие события))$/i.test(text(btn))){
                state.skip22=text(btn);if(prefs.skip22===text(btn))btn.click();break;
            }
        }
    }
    const t=prefs.jump22;
    if(!t||!t.season||!t.episode)return;
    const s=t.season,e=t.episode;
    let pending=doc._vesper22;
    if(!pending||pending.id!==t.id){
        pending=doc._vesper22={id:t.id,step:'',media:v,reloaded:false,from:v&&v.currentTime};
    }
    state.wait22=true;
    if(!Object.keys(grid).length)return;
    function use(step,fn){
        if(pending.step===step)return;
        pending.step=step;
        if(v){
            pending.media=v;pending.reloaded=false;pending.from=v.currentTime;
            v.addEventListener('loadedmetadata',()=>{if(pending.step===step)pending.reloaded=true},{once:true});
        }
        fn();
    }
    if(season===s&&episode===e){
        const replaced=!pending.step||pending.reloaded||v!==pending.media||
            (v&&pending.from>8&&v.currentTime<4);
        if(replaced&&v&&isFinite(v.duration)&&v.duration>120){
            state.wait22=false;
            state.matched22=true;
        }
        return;
    }
    if(pending.step==='episode')return;
    const tile=tiles.get(s+'/'+e);
    if(tile&&!tile.btn.offsetWidth){
        const open=all(doc,'button').find(b=>safe(b)&&/^(playlist|список серий|плейлист)$/i.test(text(b)));
        if(open&&!tile.head.offsetWidth&&pending.step===''){use('open',()=>open.click());return}
        if(tile.head.offsetWidth&&safe(tile.head)&&pending.step!=='expand'){use('expand',()=>tile.head.click());return}
        if(pending.step==='open'||pending.step==='expand')return;
    }
    if(choices.has(s+'/'+e))use('episode',choices.get(s+'/'+e));
    else if(buckets.has(s)&&season!==s)use('season',buckets.get(s));
    else if(back&&!grid[s]&&pending.step!=='season')use('back',back);
    else state.missing22=true;
})
