// Mirrors CenterSequence.java. Also exported for dependency-free Node tests.
class CenterSequence {
  constructor(){this.reset();}
  reset(){this.count=0;this.activeCode=-1;this.firstUp=this.lastUp=this.activeDown=-1;this.repeated=false;}
  accept(code,action,repeat,down,time,canceled=false){
    if(code!==23&&code!==66&&code!==160){this.reset();return false;}
    if(action===0){
      if(repeat!==0){this.repeated=true;return false;}
      if(this.activeCode!==-1||(this.lastUp>=0&&(time<this.lastUp||time-this.lastUp>1000)))this.reset();
      this.activeCode=code;this.activeDown=down;this.repeated=false;return false;
    }
    if(action!==1||this.activeCode!==code||this.activeDown!==down||this.repeated||repeat!==0||canceled||time<down||time-down>650){this.reset();return false;}
    this.activeCode=-1;this.activeDown=-1;
    if(this.lastUp>=0&&(time<=this.lastUp||time-this.lastUp>1000||time-this.firstUp>3000))this.reset();
    if(this.count===0)this.firstUp=time;this.lastUp=time;
    if(++this.count===4){this.reset();return true;}return false;
  }
}
if(typeof module!=="undefined")module.exports=CenterSequence;
if(typeof document!=="undefined"){
  const names={3:"HOME",4:"BACK",19:"DPAD_UP",20:"DPAD_DOWN",21:"DPAD_LEFT",22:"DPAD_RIGHT",23:"DPAD_CENTER",24:"VOLUME_UP",25:"VOLUME_DOWN",26:"POWER",66:"ENTER",82:"MENU",85:"MEDIA_PLAY_PAUSE",89:"MEDIA_REWIND",90:"MEDIA_FAST_FORWARD",164:"VOLUME_MUTE",219:"ASSIST"};
  const keyMap={ArrowUp:19,ArrowDown:20,ArrowLeft:21,ArrowRight:22,Enter:23,Escape:4,h:3,m:82," ":85};
  const trigger=new CenterSequence(), overlay=document.getElementById("overlay"), history=document.getElementById("history"), status=document.getElementById("status");
  const held=new Map(), pointer=new Map();let visible=false,rows=[],previous=-1;
  function render(){overlay.hidden=!visible;history.textContent=rows.join("\n")||"Waiting for remote events...";status.textContent=visible?"Live — Center ×4 to hide":"Hidden — press Center four times";}
  function emit(code,action,repeat,down,time,canceled=false){
    if(trigger.accept(code,action,repeat,down,time,canceled)){visible=!visible;rows=[];previous=-1;}
    if(visible){
      const stamp=new Date().toTimeString().slice(0,8)+"."+String(new Date().getMilliseconds()).padStart(3,"0");
      const gap=previous<0?"-":String(Math.round(time-previous));
      const detail=action===1?"hold="+Math.round(time-down)+"ms":"rpt="+repeat;
      const line=stamp+" "+(names[code]||"UNKNOWN").padEnd(19)+" "+String(code).padStart(3)+" "+(action===0?"DOWN":"UP  ")+" "+detail+"  Δ"+gap+(canceled?" CANCEL":"");
      rows.unshift(line);rows=rows.slice(0,12);previous=time;
    }
    render();
  }
  const now=()=>Math.floor(performance.now());
  function cancelHeld(){for(const [code,state] of held)emit(code,1,0,state.down,now(),true);held.clear();for(const [id,state] of pointer){emit(state.code,1,0,state.down,now(),true);state.button.classList.remove("pressed");}pointer.clear();trigger.reset();}
  document.querySelectorAll("[data-code]").forEach(button=>{
    const code=+button.dataset.code;
    button.addEventListener("pointerdown",e=>{if(e.button!==0)return;e.preventDefault();button.setPointerCapture(e.pointerId);let down=now();pointer.set(e.pointerId,{code,down,button});button.classList.add("pressed");emit(code,0,0,down,down);});
    function end(e,canceled){const state=pointer.get(e.pointerId);if(!state)return;pointer.delete(e.pointerId);button.classList.remove("pressed");emit(code,1,0,state.down,now(),canceled);}
    button.addEventListener("pointerup",e=>end(e,false));
    button.addEventListener("pointercancel",e=>end(e,true));
    button.addEventListener("lostpointercapture",e=>end(e,true));
    // Keyboard-activated buttons (Space/Enter while focused).
    button.addEventListener("click",e=>{if(e.detail===0){const t=now();emit(code,0,0,t,t);emit(code,1,0,t,t+30);}});
  });
  document.addEventListener("keydown",e=>{
    const focused=e.target instanceof HTMLButtonElement&&(e.key==="Enter"||e.key===" ") ? e.target : null;
    if(focused&&!focused.dataset.code)return;
    const code=focused?+focused.dataset.code:(keyMap[e.key]??keyMap[e.key.toLowerCase()]);if(code==null)return;e.preventDefault();const t=now();
    let state=held.get(code);if(state){state.repeat++;emit(code,0,state.repeat,state.down,t);}else{state={down:t,repeat:0};held.set(code,state);emit(code,0,0,t,t);}
  });
  document.addEventListener("keyup",e=>{const focused=e.target instanceof HTMLButtonElement&&(e.key==="Enter"||e.key===" ") ? e.target : null; const code=focused&&focused.dataset.code?+focused.dataset.code:(keyMap[e.key]??keyMap[e.key.toLowerCase()]);const state=held.get(code);if(!state)return;e.preventDefault();held.delete(code);emit(code,1,0,state.down,now());});
  window.addEventListener("blur",cancelHeld);
  document.getElementById("reset").onclick=()=>{cancelHeld();visible=false;rows=[];previous=-1;render();document.activeElement.blur();};
  render();
}

