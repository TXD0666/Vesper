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
