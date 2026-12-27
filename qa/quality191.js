const assert=require("node:assert/strict"),vm=require("node:vm"),fs=require("node:fs");
const code=fs.readFileSync("app/src/main/assets/eclipse.js","utf8");
function run(type){
 let chosen=-1,restored=null;
 const list=['480p','720p','1080p'].map((textContent,i)=>({
    tagName:"LI",textContent,className:"item_151 "+(i===1?"active_2WE":"")+" bgFill_2kK",
    getAttribute:()=>null,querySelector:()=>null,click(){chosen=i}
 }));
 if(type==='unsafe')list[0].querySelector=()=>({tagName:'A'});
 if(type==='unrelated')list.forEach(e=>e.className='nav');
 const group={children:list,closest:()=>null,getAttribute:()=>null};
 const video={offsetWidth:800,videoWidth:1280,videoHeight:720,duration:1851,currentTime:342,
    readyState:4,textTracks:[],playbackRate:1,volume:1,style:{},closest:()=>null,
    buffered:{length:1,start:()=>30,end:()=>349.3},getVideoPlaybackQuality:()=>({droppedVideoFrames:5,totalVideoFrames:320}),
    addEventListener:(n,cb)=>{restored=cb}};
 const doc={querySelectorAll:s=>s==='video'?[video]:s.startsWith("ul,")?[group]:[]};
 const w={setTimeout:()=>{}};
 if(type==='shadow'){
    w.player={hls:{media:video,levels:[{height:480},{height:1080}],currentLevel:0,autoLevelCapping:0}};
 }
 if(type==='shaka'){
    group.children=[];
    const variants=[{language:'ru',audioId:1,active:true,height:480},{language:'en',audioId:2,height:720},{language:'ru',audioId:1,height:1080}];
    w.player={getMediaElement:()=>video,getVariantTracks:()=>variants,getConfiguration:()=>({abr:{enabled:true}}),configure(k,v){assert.equal(k,'abr.enabled');assert.equal(v,false)},selectVariantTrack:v=>{chosen=v.height}};
 }
 if(type==='dash4'||type==='dash5'){
    group.children=[];
    const opts=[{height:480,id:'a',qualityIndex:0},{height:1080,id:'z',qualityIndex:2}];
    w.dashPlayer={getVideoElement:()=>video,getSettings:()=>({streaming:{abr:{autoSwitchBitrate:{video:true}}}}),
      updateSettings:x=>assert.equal(x.streaming.abr.autoSwitchBitrate.video,false)};
    Object.assign(w.dashPlayer,type==='dash4'?{getBitrateInfoListFor:()=>opts,getQualityFor:()=>0,
        setQualityFor:(t,i)=>{chosen=opts.find(v=>v.qualityIndex===i).height}}:{getRepresentationsByType:()=>opts,
        getCurrentRepresentationForType:()=>opts[0],setRepresentationForTypeById:(t,id)=>{chosen=opts.find(v=>v.id===id).height}});
 }
 if(type==='plyr'){
    group.children=[];
    video.plyr={media:video,options:{quality:[720,1080]},quality:720};
 }
 const frame={contentDocument:doc,contentWindow:w,offsetWidth:800,offsetHeight:450,setAttribute(){},getBoundingClientRect:()=>({x:0,y:0,width:800,height:450})};
 const ctx={document:{querySelector:()=>({querySelectorAll:()=>[frame]}),getElementById:()=>true},innerWidth:800,innerHeight:450};
 const call=vm.runInNewContext(code,ctx),r=call({action:"read"});
 assert.equal(r.dropped,5);assert.equal(r.buffer,7);assert.equal(r.width,1280);
 if(type==='unsafe'||type==='unrelated'){assert.equal(r.tracks.length,0);return}
 const q=r.tracks[0];assert.equal(q.key,'Качество');
 assert.equal(q.items.length,type==='plyr'?2:3);
 const ix=q.items.indexOf("1080p");assert.ok(ix>=0);
 call({action:"track",group:0,value:ix,label:'Звук'});assert.equal(chosen,-1);
 call({action:"track",group:0,value:ix,expected:"720p"});assert.equal(chosen,-1);
 call({action:"track",group:0,value:ix,label:'Качество',expected:'1080p'});
 if(type==='plyr')assert.equal(video.plyr.quality,1080);
 else if(type==='shadow'){assert.equal(chosen,-1);assert.equal(w.player.hls.currentLevel,1);assert.equal(w.player.hls.autoLevelCapping,-1)}
 else if(['shaka','dash4','dash5'].includes(type))assert.equal(chosen,1080);
 else {
   assert.equal(q.index,1);assert.equal(chosen,2);
   video.currentTime=0;restored();assert.equal(video.currentTime,342);
   video.currentTime=0;video.duration=3600;restored();assert.equal(video.currentTime,0);
 }
 frame.contentDocument=null;assert.equal(call({action:"read"}),null);
}
for(const type of ['list','shadow','unsafe','unrelated','plyr','shaka','dash4','dash5'])run(type);
console.log("Quality 0.19.1: lists, stale selections, resume, safety, Plyr, Shaka, dash.js 4/5 and telemetry passed")
