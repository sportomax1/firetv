"use strict";
const {spawn, spawnSync, execFile} = require("node:child_process");
const readline = require("node:readline");
const PKG = "com.k2.firetvremoteconsole";
const COMPONENT = PKG + "/.AdbConsoleService";
const IDLE = 120000;

// Accept only labelled physical remote lines, never text or other device inputs.
function parse(line, path) {
  const m = /^\[\s*(\d+(?:\.\d+)?)\]\s+(?:(\/dev\/input\/event\d+):\s+)?EV_KEY\s+(KEY_[A-Z0-9_]{1,40})\s+(DOWN|UP|REPEAT)\s*$/.exec(line);
  if (!m || (m[2] && m[2] !== path)) return null;
  return {time:Math.round(Number(m[1])*1000),key:m[3],state:m[4]};
}
function remotePath(text) {
  let path = null;
  for (const line of text.split(/\r?\n/)) {
    const m = /add device \d+: (\/dev\/input\/event\d+)/.exec(line);
    if (m) path = m[1];
    if (path && /name:\s*"Amazon Fire TV Remote"/i.test(line)) return path;
  }
  return null;
}
class Trigger {
  constructor(){this.reset();}
  reset(){this.count=0;this.start=-1;this.last=-1;this.down=-1;this.repeated=false;}
  accept(e){
    if(e.key!=="KEY_KPENTER"){this.reset();return false;}
    if(e.state==="REPEAT"){this.repeated=true;return false;}
    if(e.state==="DOWN"){
      if(this.down>=0 || (this.last>=0&&(e.time<this.last||e.time-this.last>1000)))this.reset();
      this.down=e.time;this.repeated=false;return false;
    }
    if(this.down<0||this.repeated||e.time<this.down||e.time-this.down>650){this.reset();return false;}
    this.down=-1;
    if(this.last>=0&&(e.time<=this.last||e.time-this.last>1000||e.time-this.start>3000))this.reset();
    if(this.count===0)this.start=e.time;
    this.last=e.time;
    if(++this.count===4){this.reset();return true;}
    return false;
  }
}
function main(){
  const adb = process.argv[2] || process.env.ADB || "adb";
  const tv = process.argv[3] || process.env.TV || "192.168.0.3:5555";
  const run = (args, quiet=false) => {
    const res=spawnSync(adb,args,{encoding:"utf8",timeout:10000,windowsHide:true});
    if(res.error||res.status!==0)throw new Error(res.error?.message || res.stderr || res.stdout || "ADB command failed");
    if(!quiet&&res.stdout.trim())console.log(res.stdout.trim());
    return res.stdout;
  };
  const shell=(args,quiet=false)=>run(["-s",tv,"shell",...args],quiet);
  run(["connect",tv]);
  if(!shell(["pm","path",PKG],true).includes("package:"))throw new Error("Install K2 Remote Console v1.1 first.");
  // Owner explicitly starts this diagnostic; grant only its overlay op.
  shell(["appops","set",PKG,"SYSTEM_ALERT_WINDOW","allow"]);
  shell(["am","stopservice","-n",COMPONENT],true);
  const path=remotePath(shell(["getevent","-p"],true));
  if(!path)throw new Error("Amazon Fire TV Remote not found. Wake/pair the remote and retry.");
  console.log("Monitoring "+path+" (Amazon Fire TV Remote).");
  console.log("Center x4 = show/hide. Ctrl+C = hide and exit. Overlay hides after 2 minutes of no input.");
  const proc=spawn(adb,["-s",tv,"shell","getevent","-lt",path],{windowsHide:true,stdio:["ignore","pipe","pipe"]});
  const lines=readline.createInterface({input:proc.stdout,crlfDelay:Infinity});
  const trigger=new Trigger(), held=new Map();
  let visible=false,lastVisible=-1,closing=false,active=false,queue=[];
  function send(action,e){
    if(closing)return;
    const args=["-s",tv,"shell","am","startservice","-n",COMPONENT,"-a",PKG+"."+action];
    if(e)args.push("--es","key",e.key,"--es","state",e.state,"--el","time",String(e.time),"--ei","hold",String(e.hold||0),"--ei","repeat",String(e.repeat||0));
    if(queue.length>=128) { console.error("ADB is falling behind, stopping safely."); shutdown(1); return; }
    queue.push(args);pump();
  }
  function pump(){
    if(active||closing||!queue.length)return;
    active=true;
    execFile(adb,queue.shift(),{windowsHide:true,timeout:8000},(err,out,stderr)=>{
      active=false;
      if(closing)return;
      if(err||/Error:|Exception|Permission Denial|not found/i.test(out+" "+stderr)){
        console.error("ADB overlay command failed:",err?.message||out||stderr);shutdown(1);return;
      }
      pump();
    });
  }
  function shutdown(code=0){
    if(closing)return;closing=true;queue=[];
    lines.close();proc.kill();
    // Let the in-flight command finish before stopping the service.
    const deadline=Date.now()+9000;
    const finish=()=>{if(active&&Date.now()<deadline){setTimeout(finish,50);return;}
      try{shell(["am","stopservice","-n",COMPONENT],true);}catch(e){console.warn("TV disconnected; overlay has a 2-minute safety timeout.");}
      process.exitCode=code;
    };finish();
  }
  lines.on("line",line=>{
    const e=parse(line,path);if(!e||closing)return;
    if(visible&&lastVisible>=0&&e.time-lastVisible>=IDLE){visible=false;lastVisible=-1;}
    if(e.state==="DOWN"){held.set(e.key,{time:e.time,repeat:0});}
    else if(e.state==="REPEAT"){const h=held.get(e.key);if(h)e.repeat=++h.repeat;}
    else {const h=held.get(e.key);if(h)e.hold=Math.max(0,e.time-h.time);held.delete(e.key);}
    if(trigger.accept(e)){
      visible=!visible;
      console.log(visible?"Console SHOW":"Console HIDE");
      send(visible?"SHOW":"HIDE",visible?e:null);
    }else if(visible)send("EVENT",e);
    if(visible)lastVisible=e.time;
  });
  proc.stderr.on("data",b=>process.stderr.write(b));
  proc.on("error",e=>{console.error(e.message);shutdown(1);});
  proc.on("close",()=>{if(!closing){console.error("Remote event stream disconnected; restart the monitor.");shutdown(1);}});
  process.on("SIGINT",()=>shutdown());
  process.on("SIGTERM",()=>shutdown());
}
module.exports={parse,remotePath,Trigger};
if(require.main===module){try{main();}catch(e){console.error(e.message);process.exitCode=1;}}
