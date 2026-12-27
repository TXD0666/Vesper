const fs=require('fs'),vm=require('vm'),assert=require('assert')
const base='app/src/main/'
const html=fs.readFileSync(base+'assets/remote.html','utf8')
const script=html.split('<script>')[1].split('</script>')[0]
const shield=fs.readFileSync(base+'java/io/vesper/cinema/Shield.kt','utf8').split('"""')[1]
const buttons=['Пропустить 12','Пропустить','Skip Ad','Skip Ad','Skip Ad','Открыть'].map((innerText,i)=>({innerText,offsetWidth:50,offsetHeight:20,disabled:i===2,closest:()=>i===3, dataset:{}, click(){this.clicked=true}}))
const embedded={querySelectorAll:s=>s==='iframe'?[]:buttons.slice(4),getElementById:()=>true}
const doc={querySelectorAll:s=>s==='iframe'?[{contentDocument:embedded}]:buttons.slice(0,4),getElementById:()=>true}
vm.runInNewContext(shield,{document:doc})
assert.deepEqual(buttons.map(b=>!!b.clicked),[false,true,false,false,true,false])
console.log('Skip controls: visible, enabled, countdown and frame tests passed')
const ids={},requests=[]
function element(){return {replaceChildren(){this.children=[]},appendChild(o){this.children.push(o)}}}
const c={location:{hash:'#test123',host:'192.168.10.2:30000'},document:{forms:[{}],createElement:()=>element(),getElementById:id=>ids[id]??=element(),querySelectorAll:()=>[]},setInterval:()=>{},fetch:async(url,a)=>{requests.push([url,a]);return{ok:true,json:async()=>({tv:true,owner:requests.length>1,round:'r',pair:['Тест','Пример'],counts:[1,3]})}}}
vm.runInNewContext(script,c)
setTimeout(async()=>{
 assert(ids.remote.hidden&&ids.update.hidden)
 assert.equal(ids.pair.children[0].textContent,'Тест  ·  1')
 await ids.pair.children[1].onclick()
 assert.equal(JSON.parse(requests[1][1].body).side,1)
 assert.equal(requests[0][1].headers['X-Vesper'],'test123')
 assert(!ids.remote.hidden&&!ids.update.hidden)
 assert.equal(ids.connect.href,'vesper://link/192.168.10.2:30000:test123')
 console.log('Remote HTML: key, guest, voting, owner and pairing passed')
},5)
const eclipse=fs.readFileSync('app/src/main/assets/eclipse.js','utf8')
function testQuality(buttons){
 const video={offsetWidth:400,duration:1500,currentTime:100,videoHeight:720,volume:1,textTracks:[],playbackRate:1}
 const quality={name:'quality',offsetWidth:150,offsetHeight:55,getAttribute(){return ''},options:[{text:'Авто'},{text:'1080p'}],selectedIndex:0,dispatchEvent(){this.changed=true}}
 const btn={textContent:'1080p',getAttribute(){return null},click(){this.changed=true}}
 const doc={querySelectorAll:s=>s==='video'?[video]:s==='select'?(buttons?[]:[quality]):buttons?[btn]:[]}
 const f={offsetWidth:800,offsetHeight:400,contentDocument:doc,contentWindow:{Event:class{}},setAttribute(){},getBoundingClientRect:()=>({x:0,y:0,width:800,height:400})}
 const c={innerWidth:800,innerHeight:400,document:{getElementById:()=>true,querySelector:()=>({querySelectorAll:()=>[f]})}}
 const player=vm.runInNewContext(eclipse,c)
 const row=player({action:'read'})
 assert.equal(row.tracks[0].key,'Качество')
 player({action:'track',group:0,value:buttons?0:1})
 assert((buttons?btn:quality).changed)
 const target=buttons?btn:quality
 target.changed=false
 video.currentTime=0
 quality.selectedIndex=0
 player({action:'track',group:7,value:0,label:'Качество',expected:'2160p',beforePlay:true})
 assert(!target.changed)
 player({action:'track',group:7,value:0,label:'Качество',expected:'1080p',beforePlay:true})
 assert(target.changed)
 target.changed=false
 video.currentTime=20
 player({action:'track',group:7,value:0,label:'Качество',expected:'1080p',beforePlay:true})
 assert(!target.changed)
}
testQuality(true);testQuality(false)
console.log('Quality: select, buttons and pre-start level lookup passed')
for(const kind of ['hls','videojs','jw','none']){
 const video={offsetWidth:400,duration:2800,currentTime:300,videoHeight:480,volume:1,textTracks:[],playbackRate:1,closest:()=>({id:'player'}),style:{}}
 const sizes=[{height:480,enabled:true},{height:1080,enabled:true}]
 const doc={querySelectorAll:s=>s==='video'?[video]:[]}
 const w={}
 let choice=-1
 if(kind==='hls')w.hls={media:video,levels:sizes,currentLevel:-1,autoLevelEnabled:true}
 if(kind==='videojs')w.videojs={getPlayer:()=>({qualityLevels:()=>sizes})}
 if(kind==='jw')w.jwplayer=()=>({getQualityLevels:()=>sizes,getCurrentQuality:()=>0,setCurrentQuality:n=>choice=n})
 const f={offsetWidth:800,offsetHeight:400,contentDocument:doc,contentWindow:w,setAttribute(){},getBoundingClientRect:()=>({x:0,y:0,width:800,height:400})}
 const c={innerWidth:800,innerHeight:400,document:{getElementById:()=>true,querySelector:()=>({querySelectorAll:()=>[f]})}}
 const player=vm.runInNewContext(eclipse,c)
 const row=player({action:'read'})
 assert.equal(row.height,480)
 player({action:'fit'});assert.equal(video.style.objectFit,'cover')
 player({action:'fit'});assert.equal(video.style.objectFit,'contain')
 if(kind==='none'){assert.equal(row.tracks.length,0);continue}
 const idx=row.tracks[0].items.indexOf('1080p')
 assert(idx>=0)
 player({action:'track',group:0,value:idx})
 player({action:'track',group:0,value:42})
 if(kind==='jw')assert.equal(choice,1)
 if(kind==='hls')assert.equal(w.hls.currentLevel,1)
 if(kind==='videojs')assert.deepEqual(sizes.map(v=>v.enabled),[false,true])
}
console.log('Quality: HLS.js, Video.js, JW, missing levels, fit and invalid index passed')
require('./quality191.js')
require('./episodes22.js')
