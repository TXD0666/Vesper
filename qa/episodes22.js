const assert=require("assert"),vm=require("vm"),fs=require("fs")
const read=name=>fs.readFileSync("app/src/main/assets/"+name+".js","utf8")
const run=vm.runInNewContext(read("episode22"))
const jump=(s,e,id=1)=>({jump22:{season:s,episode:e,id}})
const safe={getAttribute:()=>null,closest:()=>null}
function make(options){
 const changes=[]
 const v={offsetWidth:800,offsetHeight:450,currentTime:220,readyState:4,duration:2600,
    textTracks:[],addEventListener:(name,fn)=>{if(name==='loadedmetadata')v.reload=fn}}
 const doc={defaultView:{Event:class{constructor(t){this.type=t}}},
   querySelector:k=>k==="video"?v:null,
   querySelectorAll:k=>k==="video"?[v]:(options[k]||[])}
 const step=(prefs={})=>{const state={};run(doc,prefs,state);return state}
 return {step,v,changes,doc}
}
function select(items,idx=0){
 return {...safe,options:items.map(text=>({text})),selectedIndex:idx,changed:0,dispatchEvent(e){if(e.type==='change')this.changed++}}
}
{
 const a=select(['1 season','2 season']), b=select(['1 episode','2 episode','3 episode'])
 const {step,v}=make({select:[a,b,select(['480p','720p','1080p'])]})
 assert.equal(step().episode,1)
 assert.equal(step(jump(2,3)).wait22,true)
 assert.equal(a.selectedIndex,1)
 assert.equal(b.selectedIndex,0)
 assert.equal(step(jump(2,3)).wait22,true)
 assert.equal(b.selectedIndex,2)
 assert.equal(step(jump(2,3)).wait22,true)
 assert.equal(b.changed,1)
 v.reload()
 assert(step(jump(2,3)).matched22)
 assert(step(jump(2,8,2)).missing22)
 assert.equal(b.changed,1)
}
{
 const a=select(['Сезон 1','Сезон 2']),b=select(['Серия 1','Серия 2'])
 b.options[1].disabled=true
 const {step,v}=make({select:[a,b]})
 assert(step(jump(1,2)).missing22)
 assert.equal(b.selectedIndex,0)
 v.textTracks=[{kind:'chapters',activeCues:[{text:'Intro',endTime:255}]}]
 assert.equal(step().skip22,'Intro')
 step({skip22:'Intro'})
 assert.equal(v.currentTime,255)
 v.textTracks[0].activeCues[0]={text:'Chapter 2',endTime:500}
 step({skip22:'Chapter 2'})
 assert.equal(v.currentTime,255)
}
{
 const head={...safe,textContent:'Season 1',offsetWidth:180}
 const btn={...safe,textContent:'1',offsetWidth:120,click(){this.tapped=true}}
 const btn2={...btn,textContent:'2',form:{}}
 const row={...safe,querySelector:()=>head,querySelectorAll:()=>[btn,btn2].map((e,i)=>({...safe,className:i?'':'active_5',querySelector:()=>e}))}
 const {step}=make({'li[class*="season_"],li[class*="season-"]':[row]})
 assert.equal(step().episode,1)
 assert(step(jump(1,2)).missing22)
 assert(!btn2.tapped)
}
{
 const tiles=['1 episode1 season','2 episode1 season','480p'].map((textContent,i)=>({
    ...safe,textContent,className:i?'item_k':'item_k active_w',parentElement:{className:'list_1'},
    click(){this.clicked=true}
 }))
 const {step,v}=make({'div[class*="item_"]':tiles})
 assert.deepEqual([...step().grid22['1']],[1,2])
 assert(step(jump(1,2)).wait22)
 assert(tiles[1].clicked)
 tiles[1].className+=' active_w'
 v.reload()
 assert(step(jump(1,2)).matched22)
}
{
 const el=select(['1 season','2 season']),ep=select(['1 episode','2 episode'])
 const v={offsetWidth:800,currentTime:2,duration:2480,paused:false,readyState:4,ended:false}
 const d={querySelector:s=>s==='video'?v:null,querySelectorAll:s=>s==='select'?[el,ep]:s==='video'?[v]:[]}
 const f={offsetWidth:800,offsetHeight:400,contentDocument:d}
 const box={querySelector:()=>f,querySelectorAll:()=>[f]}
 const probe=vm.runInNewContext(read('theater').replace('/*episode22*/',read('episode22')+'(doc,prefs,state);'),{document:{querySelector:()=>box}})
 const prefs={serial:true,resume:55000,duration:2480000,savedSeason:2,savedEpisode:1}
 assert(!probe(prefs).restored)
 assert.equal(v.currentTime,2)
 el.selectedIndex=1
 assert(probe(prefs).restored)
 assert.equal(v.currentTime,55)
}
console.log("EPISODE: selects, playlist, carousel, disabled items, marker and independent resume checks passed")
{
 const btn={...safe,offsetWidth:136,offsetHeight:36,textContent:"Пропустить интро ▶",clicked:0,
    click(){this.clicked++;v.currentTime=103.2}}
 const {step,v}=make({button:[btn]})
 v.currentTime=15
 const shown=step()
 assert.equal(shown.skipKind221,'intro')
 assert.equal(btn.clicked,0)
 const ack=step({skip22:shown.skip22,skipKind221:'intro'})
 assert(ack.skipSent221)
 assert.equal(ack.skipFrom221,15000)
 assert.equal(v.currentTime,103.2)
 assert.equal(btn.clicked,1)
 assert(!step({skip22:shown.skip22,skipKind221:'recap'}).skipSent221)
 for(const label of ["Skip intro","Пропустить  ВСТУПЛЕНИЕ","Пропустить опенинг","Пропустить заставку","пропустить интро"]){
   btn.textContent=label
   assert.equal(step().skipKind221,"intro")
 }
 btn.textContent="Пропустить предыдущие события"
 assert.equal(step().skipKind221,'recap')
 for(const label of ["Пропустить рекламу","Перейти на сайт","Skip","Пропустить интро и войти"]){
   btn.textContent=label
   assert(!step({skip22:label}).skipSent221)
 }
 btn.textContent=""
 btn.getAttribute=k=>k==='aria-label'?'Пропустить интро':null
 assert.equal(step().skipKind221,'intro')
 for(const prop of [{disabled:true},{form:{}},{offsetWidth:0},{closest:()=>({})}]){
   const {step}=make({button:[{...btn,...prop}]})
   assert(!step({skip22:"Пропустить интро"}).skipSent221)
 }
 assert.equal(btn.clicked,1)
}
{
 const a=select(['1 season']),b=select(['1 episode','2 episode'])
 const {step,v,doc}=make({select:[a,b]})
 v.currentTime=v.duration-.4
 step(jump(1,2))
 assert(!step(jump(1,2)).matched22)
 b.selectedIndex=0
 doc._vesper22.at-=3000
 step(jump(1,2))
 assert.equal(b.changed,2)
 b.selectedIndex=0
 doc._vesper22.at-=3000
 step(jump(1,2))
 assert.equal(b.changed,2)
 b.selectedIndex=1
 v.currentTime=.1;v.duration=3000
 assert(step(jump(1,2)).matched22)
}
console.log("EPISODE 0.22.1: intro, recap, rejected controls, stale frame and single retry passed")

{
 const btn={...safe,offsetWidth:168,offsetHeight:32,textContent:'Пропустить титры ▶|',clicked:0,
   click(){this.clicked++;v.currentTime=2510}}
 const {step,v,doc}=make({button:[btn]})
 const action={skip22:'Пропустить титры',skipKind221:'credits'}
 v.currentTime=2290
 const found=step()
 assert.equal(found.skipKind221,'credits')
 assert.equal(found.skip22,action.skip22)
 assert.equal(btn.clicked,0)
 assert(!step({...action,skipKind221:'intro'}).skipSent221)
 assert(!step({...action,jump22:{season:1,episode:2,id:4}}).skipSent221)
 assert(step(action).skipSent221)
 assert.equal(v.currentTime,2510)
 assert.equal(btn.clicked,1)
 for(const label of ['Пропустить титры ⏭️','Пропустить  ТИТРЫ','Пропустить финальные титры','Skip credits','Skip end credits','Skip outro']){
   btn.textContent=label
   assert.equal(step().skipKind221,'credits')
 }
 for(const label of ['Титры','Пропустить рекламу','Пропустить титры и перейти на сайт','Skip opening credits','Next episode']){
   btn.textContent=label
   assert(!step({skip22:label}).skipSent221)
 }
 btn.textContent=''
 btn.getAttribute=k=>k==='aria-label'?'Пропустить титры':null
 assert.equal(step().skipKind221,'credits')
 for(const prop of [{disabled:true},{form:{}},{offsetWidth:0},{closest:()=>({})}]){
   const b=make({button:[{...btn,...prop}]})
   assert(!b.step(action).skipSent221)
 }
 v.seeking=true
 assert(!step(action).skipSent221)
 v.seeking=false
 const box={querySelector:()=>frame,querySelectorAll:()=>[frame]}
 const frame={offsetWidth:800,offsetHeight:400,contentDocument:doc}
 const probe=vm.runInNewContext(read('theater').replace('/*episode22*/',read('episode22')+'(doc,prefs,state);'),{document:{querySelector:()=>box}})
 const movie={serial:false,credits222:true}
 v.currentTime=2320
 assert.equal(probe(movie).skipKind221,'credits')
 assert(!probe({serial:false}).skipKind221)
 assert(probe({...movie,...action}).skipSent221)
 assert.equal(btn.clicked,2)
 btn.textContent='Пропустить интро'
 btn.getAttribute=()=>null
 assert(!probe(movie).skipKind221)
}
{
 const cue={text:'Финальные титры',startTime:2400,endTime:2600}
 const scene={text:'Сцена после титров',startTime:2530,endTime:2600}
 const {step,v}=make({})
 v.currentTime=2440
 v.textTracks=[{kind:'chapters',activeCues:[cue],cues:[cue,scene]}]
 const request={skip22:cue.text,skipKind221:'credits'}
 assert.equal(step().skipKind221,'credits')
 assert.equal(v.currentTime,2440)
 assert(step(request).skipSent221)
 assert.equal(v.currentTime,2530)
 assert(!step(request).skipSent221)
 v.currentTime=2440
 v.textTracks[0].cues=[cue]
 assert(step(request).skipSent221)
 assert.equal(v.currentTime,2600)
 v.currentTime=2440
 cue.endTime=2700
 assert(!step(request).skipSent221)
 cue.endTime=2596
 assert(step(request).skipSent221)
 assert.equal(v.currentTime,2596)
 v.textTracks=[]
 assert(!step(request).skipSent221)
}
console.log("EPISODE 0.22.2: credits in films and episodes, post-credit scenes, stale and unsafe controls passed")
