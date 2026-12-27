// Standalone Chromium integration test with real media in a same-origin player frame.
// Uses the ChromeDriver bundled with the GitHub Ubuntu runner, with no external sites.
const fs=require('node:fs'), assert=require('node:assert/strict')
const {spawn}=require('node:child_process')
const delay=ms=>new Promise(resolve=>setTimeout(resolve,ms))
const asset=n=>fs.readFileSync('app/src/main/assets/'+n+'.js','utf8')
const probe=asset('theater').replace('/*episode22*/',asset('episode22')+'(doc,prefs,state);')
const driver=spawn('chromedriver',['--port=9515'],{stdio:'inherit'})
let session=''
async function call(method,path,body){
 const res=await fetch('http://127.0.0.1:9515'+path,{method,headers:{'Content-Type':'application/json'},body:body&&JSON.stringify(body)})
 const {value}=await res.json()
 if(!res.ok)throw Error(value.message)
 return value
}
async function wait(f){
 for(let attempt=0;attempt<120;attempt++){
   if(await f())return
   await delay(100)
 }
 throw Error('Timed out waiting for '+String(f).slice(0,100))
}
const execute=(script,...args)=>call('POST',session+'/execute/sync',{script,args})
const read=opts=>execute('return ('+probe+')(arguments[0]);',opts)
async function run(){
 await wait(()=>call('GET','/status').then(x=>x.ready).catch(()=>false))
 const res=await call('POST','/session',{capabilities:{alwaysMatch:{
  browserName:'chrome','goog:chromeOptions':{args:['--headless=new','--window-size=1280,720','--mute-audio']}
 }}})
 session='/session/'+res.sessionId
 await execute(`
    document.body.innerHTML='<div id="player"><iframe width="980" height="510"></iframe></div>'
    const doc=document.querySelector('iframe').contentDocument
    doc.body.innerHTML='<video width="940" height="440" muted preload="auto"></video><button>Пропустить титры ▶|</button>'
    const v=window.clip=doc.querySelector('video'), btn=window.skip=doc.querySelector('button')
    // Silent PCM, 1000 seconds. A real time base without any external audio or video.
    const n=8000*1000,bytes=new Uint8Array(44+n),view=new DataView(bytes.buffer)
    const word=(offset,value)=>view.setUint32(offset,value,true)
    bytes.set(new TextEncoder().encode('RIFF'),0)
    bytes.set(new TextEncoder().encode('WAVEfmt '),8)
    bytes.set(new TextEncoder().encode('data'),36)
    word(4,n+36);word(16,16);word(20,65537);word(24,8000);word(28,8000);word(32,524289);word(40,n)
    bytes.fill(128,44)
    v.src=URL.createObjectURL(new Blob([bytes],{type:'audio/wav'}))
    window.taps=0
    btn.onclick=()=>{window.taps++;v.currentTime=997}
 `)
 await wait(()=>execute('return clip.duration===1000 && clip.readyState>=2'))
 const seek=async pos=>{
   await execute('clip.currentTime=arguments[0]',pos)
   await wait(()=>execute('return !clip.seeking && Math.abs(clip.currentTime-arguments[0])<0.1',pos))
 }
 for(const serial of [false,true]){
   await seek(920)
   await execute('skip.textContent="Пропустить титры ▶|";skip.hidden=false;window.taps=0')
   const prefs={selector:'#player',serial,credits222:true}
   const shown=await read(prefs)
   assert.equal(shown.skipKind221,'credits')
   assert.equal(shown.skip22,'Пропустить титры')
   assert.equal(await execute('return window.taps'),0)
   const req={...prefs,skip22:shown.skip22,skipKind221:'credits'}
   await execute('skip.hidden=true')
   assert.ok(!(await read(req)).skipSent221)
   await execute('skip.hidden=false;skip.textContent="Пропустить рекламу"')
   assert.ok(!(await read(req)).skipSent221)
   await execute('skip.textContent="Пропустить титры ▶|"')
   assert.equal((await read(req)).skipSent221,true)
   await wait(()=>execute('return !clip.seeking && clip.currentTime===997'))
   assert.equal(await execute('return window.taps'),1)
   console.log(serial?'Episode':'Movie','credits button moved from 920 to 997 seconds')
 }
 await execute(`
   skip.hidden=true
   const track=clip.addTextTrack('chapters','Метки','ru')
   track.mode='hidden'
   track.addCue(new VTTCue(910,1000,'Титры'))
   track.addCue(new VTTCue(975,1000,'Сцена после титров'))
 `)
 await seek(925)
 await wait(()=>execute('return clip.textTracks[0].activeCues.length===1'))
 const movie={selector:'#player',serial:false,credits222:true}
 assert.equal((await read(movie)).skipKind221,'credits')
 assert.ok((await read({...movie,skipKind221:'credits',skip22:'Титры'})).skipSent221)
 await wait(()=>execute('return !clip.seeking && clip.currentTime===975'))
 assert.ok(!(await read(movie)).skipKind221)
 console.log('Chapter seek stopped at 975 seconds before the end at 1000')
}
run().catch(e=>{console.error(e.message);process.exitCode=1}).finally(async()=>{
 if(session)await call('DELETE',session).catch(()=>{})
 driver.kill()
})
