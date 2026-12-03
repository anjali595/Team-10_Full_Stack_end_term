const API = `${location.protocol}//${location.hostname}:8080/api`;
let session=null, stomp=null, queue=[], members=[], currentTrack=null, lastSequence=-1, serverOffsetMs=0, heartbeatHandle=null, driftHandle=null;
let youtubePlayer=null, youtubeApiReady=false, youtubePlayerReady=false, pendingVideoId=null, applyingRemoteState=false, latestPlaybackState=null;
const $=id=>document.getElementById(id), audio=$('audio');

function msg(t){$('entryMessage').textContent=t||''}
async function request(path,opts={}){const r=await fetch(API+path,{headers:{'Content-Type':'application/json',...(opts.headers||{})},...opts});const data=await r.json().catch(()=>({}));if(!r.ok)throw new Error(data.error||data.message||`Request failed (${r.status})`);return data}
function showRoom(data){session=data;$('welcome').classList.add('hidden');$('roomView').classList.remove('hidden');$('roomTitle').textContent=data.roomName;$('roomCode').textContent=data.inviteCode;connectSocket();refreshAll();startPresence();}
$('createRoom').onclick=async()=>{try{msg('');showRoom(await request('/rooms',{method:'POST',body:JSON.stringify({roomName:$('roomName').value||'Listening room',hostName:$('displayName').value||'Host'})}))}catch(e){msg(e.message)}};
$('joinRoom').onclick=async()=>{try{msg('');showRoom(await request('/rooms/'+encodeURIComponent($('inviteCode').value.trim())+'/join',{method:'POST',body:JSON.stringify({displayName:$('displayName').value||'Listener'})}))}catch(e){msg(e.message)}};

function getYouTubeVideoId(value){
  try{
    const u=new URL(value);
    const host=u.hostname.toLowerCase();
    if(host==='youtu.be') return u.pathname.split('/').filter(Boolean)[0]||null;
    if(['youtube.com','www.youtube.com','m.youtube.com','music.youtube.com'].includes(host)){
      if(u.pathname==='/watch') return u.searchParams.get('v');
      const parts=u.pathname.split('/').filter(Boolean);
      if(['embed','shorts','live'].includes(parts[0])) return parts[1]||null;
    }
  }catch(e){}
  return null;
}
function isYouTubeTrack(track){return !!getYouTubeVideoId(track?.audioUrl||'')}
function setPlayerMode(youtube){
  $('youtubePlayer').classList.toggle('hidden',!youtube);
  audio.classList.toggle('hidden',youtube);
}
function onYouTubeIframeAPIReady(){
  youtubeApiReady=true;
  if(pendingVideoId) createOrLoadYouTube(pendingVideoId);
}
window.onYouTubeIframeAPIReady=onYouTubeIframeAPIReady;
function createOrLoadYouTube(videoId){
  if(!youtubeApiReady){pendingVideoId=videoId;return}
  pendingVideoId=videoId;
  if(youtubePlayer && youtubePlayerReady && typeof youtubePlayer.loadVideoById==='function'){
    youtubePlayer.loadVideoById(videoId);
    return;
  }
  youtubePlayer=new YT.Player('youtubePlayer',{
    width:'100%',height:'220',videoId,
    playerVars:{playsinline:1,rel:0,origin:location.origin},
    events:{
      onReady:()=>{youtubePlayerReady=true;$('syncStatus').textContent='YouTube player ready';if(latestPlaybackState)applyPlayback(latestPlaybackState);},
      onStateChange:onYouTubeStateChange,
      onAutoplayBlocked:()=>{$('enableAudio').classList.remove('hidden');$('syncStatus').textContent='Autoplay blocked · click Enable playback on this device';},
      onError:e=>{$('syncStatus').textContent=`YouTube cannot play this video (error ${e.data})`;console.warn('YouTube player error',e.data);}
    }
  });
}
function onYouTubeStateChange(event){
  if(applyingRemoteState)return;
  if(event.data===YT.PlayerState.ENDED){
    if(session && (session.role==='HOST'||session.role==='DJ')) command('NEXT');
  }
}
async function syncClock(){const samples=[];for(let i=0;i<5;i++){const t0=Date.now(),r=await request('/time'),t1=Date.now();samples.push({offset:r.serverTime-(t0+t1)/2,rtt:t1-t0})}samples.sort((a,b)=>a.rtt-b.rtt);serverOffsetMs=samples.slice(0,3).reduce((a,x)=>a+x.offset,0)/3;return Math.round(serverOffsetMs)}
function connectSocket(){syncClock().then(offset=>{$('syncStatus').textContent=`Clock offset ${offset} ms · calibrated`}).catch(()=>{});if(!window.Stomp||!window.SockJS){$('syncStatus').textContent='WebSocket unavailable · REST fallback';return}const sock=new SockJS(API.replace('/api','')+'/ws');stomp=Stomp.over(sock);stomp.debug=null;stomp.connect({},()=>{stomp.subscribe('/topic/rooms/'+session.roomId,frame=>{const state=JSON.parse(frame.body);if(state.sequenceNumber<=lastSequence)return;lastSequence=state.sequenceNumber;applyPlayback(state)});stomp.subscribe('/topic/rooms/'+session.roomId+'/queue',frame=>{queue=JSON.parse(frame.body);renderQueue()});stomp.subscribe('/topic/rooms/'+session.roomId+'/members',frame=>{members=JSON.parse(frame.body);renderMembers()})},()=>{$('syncStatus').textContent='Live updates disconnected · REST fallback active'})}
async function refreshAll(){try{[queue,members]=await Promise.all([request(`/rooms/${session.roomId}/queue`),request(`/rooms/${session.roomId}/members`)]);renderQueue();renderMembers();const s=await request(`/rooms/${session.roomId}/playback`);applyPlayback(s)}catch(e){console.error(e)}}
function renderQueue(){$('queueCount').textContent=queue.length+' tracks';$('queueList').innerHTML=queue.length?queue.map((t,i)=>`<div class="queue-item"><div class="track-icon">♫</div><div class="track-meta"><strong>${escapeHtml(t.title)}</strong><small>${escapeHtml(t.artist||'Unknown artist')} · ${isYouTubeTrack(t)?'YouTube':'Audio'}</small></div><small>${t.played?'Played':i+1}</small><div class="queue-actions"><button data-move="up" data-id="${t.queueItemId}" title="Move up">↑</button><button data-move="down" data-id="${t.queueItemId}" title="Move down">↓</button><button data-remove="${t.queueItemId}" title="Remove">×</button></div></div>`).join(''):'<p class="muted">The queue is empty. Add a track above.</p>'}
function renderMembers(){const self=members.find(m=>m.memberId===session?.memberId);if(self)session.role=self.role;$('peopleCount').textContent=members.filter(m=>m.online).length+' online';$('membersList').innerHTML=members.map(m=>{const controls=session&&(session.role==='HOST'||session.role==='ADMIN')&&m.memberId!==session.memberId?`<div class="member-actions">${session.role==='HOST'?`<button data-handover="${m.memberId}">Make host</button>`:''}<button data-role="${m.memberId}" data-value="DJ">Make DJ</button><button data-role="${m.memberId}" data-value="LISTENER">Listener</button><button data-role="${m.memberId}" data-value="ADMIN">Admin</button><button data-kick="${m.memberId}">Remove</button></div>`:'';return `<div class="member"><div class="avatar">${escapeHtml((m.displayName||'?')[0].toUpperCase())}</div><strong>${escapeHtml(m.displayName)}</strong><span class="role">${m.role}</span><span class="presence ${m.online?'online':''}">${m.online?'online':'offline'}</span>${controls}</div>`}).join('')}
function escapeHtml(s){return String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
$('membersList').addEventListener('click',async e=>{const b=e.target.closest('button');if(!b)return;try{if(b.dataset.handover){await request(`/rooms/${session.roomId}/handover?hostId=${session.memberId}&newHostId=${b.dataset.handover}`,{method:'POST'});session.role='LISTENER'}else if(b.dataset.role){await request(`/rooms/${session.roomId}/members/${b.dataset.role}/role?actorId=${session.memberId}&role=${b.dataset.value}`,{method:'PUT'})}else if(b.dataset.kick){await request(`/rooms/${session.roomId}/members/${b.dataset.kick}?actorId=${session.memberId}`,{method:'DELETE'})}await refreshAll()}catch(err){alert(err.message)}});
$('queueList').addEventListener('click',async e=>{const b=e.target.closest('button');if(!b)return;try{if(b.dataset.remove)await request(`/rooms/${session.roomId}/queue/${b.dataset.remove}?memberId=${session.memberId}`,{method:'DELETE'});if(b.dataset.move){const i=queue.findIndex(x=>String(x.queueItemId)===b.dataset.id),to=b.dataset.move==='up'?i-1:i+1;if(to>=0&&to<queue.length)await request(`/rooms/${session.roomId}/queue/${b.dataset.id}/position?memberId=${session.memberId}&position=${to}`,{method:'PUT'})}await refreshAll()}catch(err){alert(err.message)}});
$('addTrackForm').onsubmit=async e=>{e.preventDefault();try{const url=$('trackUrl').value.trim();if(!/^https?:\/\//i.test(url))throw new Error('Enter a valid http(s) audio or YouTube URL');if(url.includes('youtube')||url.includes('youtu.be')){if(!getYouTubeVideoId(url))throw new Error('That YouTube URL does not contain a valid video ID');}await request(`/rooms/${session.roomId}/queue`,{method:'POST',body:JSON.stringify({title:$('trackName').value,artist:$('trackArtistInput').value,audioUrl:url,memberId:session.memberId})});e.target.reset();await refreshAll()}catch(err){alert(err.message)}};
async function command(action,extra={}){try{const s=await request(`/rooms/${session.roomId}/playback`,{method:'POST',body:JSON.stringify({action,memberId:session.memberId,...extra})});applyPlayback(s)}catch(e){alert(e.message)}}
$('playPause').onclick=()=>{if(!currentTrack)return;const playing=isCurrentPlayerPlaying();command(playing?'PAUSE':'PLAY',{trackId:currentTrack.trackId,positionSeconds:getCurrentPosition()})};
$('next').onclick=()=>command('NEXT');$('prev').onclick=()=>command('SEEK',{positionSeconds:0});
$('progressFill').parentElement.addEventListener('click',e=>{if(!currentTrack)return;const r=e.currentTarget.getBoundingClientRect();const fraction=Math.max(0,Math.min(1,(e.clientX-r.left)/r.width));const duration=getCurrentDuration();if(duration>0)command('SEEK',{positionSeconds:fraction*duration})});
audio.ontimeupdate=()=>{const d=audio.duration||0;updateProgress(audio.currentTime,d)};audio.onended=()=>{if(session&&(session.role==='HOST'||session.role==='DJ'))command('NEXT')};
function isCurrentPlayerPlaying(){if(currentTrack&&isYouTubeTrack(currentTrack))return youtubePlayer&&youtubePlayer.getPlayerState&&youtubePlayer.getPlayerState()===YT.PlayerState.PLAYING;return !audio.paused}
function getCurrentPosition(){return currentTrack&&isYouTubeTrack(currentTrack)?(youtubePlayer?.getCurrentTime?.()||0):(audio.currentTime||0)}
function getCurrentDuration(){return currentTrack&&isYouTubeTrack(currentTrack)?(youtubePlayer?.getDuration?.()||0):(audio.duration||0)}
function updateProgress(position,duration){$('progressFill').style.width=duration?`${position/duration*100}%`:'0%';$('currentTime').textContent=fmt(position);$('duration').textContent=fmt(duration)}
$('enableAudio').onclick=async()=>{if(!currentTrack)return;try{if(isYouTubeTrack(currentTrack)){if(youtubePlayer?.playVideo)youtubePlayer.playVideo()}else await audio.play();$('enableAudio').classList.add('hidden');$('syncStatus').textContent='Playback enabled on this device';}catch(e){$('syncStatus').textContent='Playback could not start. Try pressing Play again.'}};
$('voteSkip').onclick=async()=>{try{const v=await request(`/rooms/${session.roomId}/queue/vote-skip?memberId=${session.memberId}`,{method:'POST'});alert(v.advanced?`Vote threshold reached (${v.votes}/${v.required}). Track skipped.`:`Skip votes: ${v.votes}/${v.required} required.`)}catch(e){alert(e.message)}};
function applyPlayback(s){
 latestPlaybackState=s;
 if(s.sequenceNumber!==undefined&&s.sequenceNumber<lastSequence)return;
 if(s.sequenceNumber!==undefined)lastSequence=Math.max(lastSequence,s.sequenceNumber);
 if(s.trackId&&(!currentTrack||String(currentTrack.trackId)!==String(s.trackId))){
   const found=queue.find(t=>String(t.trackId)===String(s.trackId));
   if(found){
     currentTrack=found;$('trackTitle').textContent=found.title;$('trackArtist').textContent=found.artist||'Unknown artist';
     $('enableAudio').classList.add('hidden');
     if(isYouTubeTrack(found)){audio.pause();setPlayerMode(true);createOrLoadYouTube(getYouTubeVideoId(found.audioUrl));}
     else{setPlayerMode(false);if(youtubePlayer?.stopVideo)youtubePlayer.stopVideo();audio.src=found.audioUrl;audio.load();}
   }
 }
 if(!s.trackId){currentTrack=null;audio.pause();youtubePlayer?.stopVideo?.();setPlayerMode(false);$('trackTitle').textContent='Nothing playing yet';$('trackArtist').textContent='Add a track to get started';$('syncStatus').textContent='Paused · queue empty';$('playPause').textContent='▶';return}
 if(!currentTrack)return;
 const transit=s.serverTimestamp?Math.max(0,(Date.now()+serverOffsetMs-s.serverTimestamp)/1000):0;
 const target=Math.max(0,(s.positionSeconds||0)+(s.status==='PLAYING'?transit:0));
 const youtube=isYouTubeTrack(currentTrack);
 const position=youtube?(youtubePlayer?.getCurrentTime?.()||0):(audio.currentTime||0);
 const drift=target-position;
 $('syncStatus').textContent=`${s.status} · drift ${drift>=0?'+':''}${drift.toFixed(2)}s · seq ${s.sequenceNumber??0}`;
 if(youtube){
   if(!youtubeApiReady||!youtubePlayerReady||!youtubePlayer||!youtubePlayer.seekTo){pendingVideoId=getYouTubeVideoId(currentTrack.audioUrl);return}
   applyingRemoteState=true;
   if(Math.abs(drift)>1.5)youtubePlayer.seekTo(target,true);
   if(s.status==='PLAYING'){
     try{youtubePlayer.playVideo();$('playPause').textContent='Ⅱ';$('enableAudio').classList.add('hidden');}
     catch(e){$('enableAudio').classList.remove('hidden');$('syncStatus').textContent='Autoplay blocked · click Enable playback on this device';}
   }else{youtubePlayer.pauseVideo();$('playPause').textContent='▶';}
   setTimeout(()=>{applyingRemoteState=false},350);
 }else{
   if(Math.abs(drift)>1.25){try{audio.currentTime=target}catch(e){}}
   if(s.status==='PLAYING'){audio.play().then(()=>$('playPause').textContent='Ⅱ').catch(()=>$('syncStatus').textContent='Autoplay blocked · press Play to grant audio permission');}
   else{audio.pause();$('playPause').textContent='▶'}
 }
 updateProgress(target,getCurrentDuration()||0);
}
function fmt(v){if(!Number.isFinite(v))return'0:00';return Math.floor(v/60)+':'+String(Math.floor(v%60)).padStart(2,'0')}
function startPresence(){if(heartbeatHandle)clearInterval(heartbeatHandle);const beat=()=>request(`/rooms/${session.roomId}/members/${session.memberId}/presence?online=true`,{method:'POST'}).catch(()=>{});beat();heartbeatHandle=setInterval(beat,10000)}
if(driftHandle)clearInterval(driftHandle);driftHandle=setInterval(async()=>{if(!session||!currentTrack)return;try{const state=await request(`/rooms/${session.roomId}/playback`);applyPlayback(state)}catch(e){}},3000);
$('copyCode').onclick=()=>navigator.clipboard?.writeText(session.inviteCode);
async function leave(){if(!session)return;try{await request(`/rooms/${session.roomId}/members/${session.memberId}/presence?online=false`,{method:'POST'})}catch(e){}if(heartbeatHandle)clearInterval(heartbeatHandle);if(stomp)stomp.disconnect();audio.pause();youtubePlayer?.stopVideo?.();session=null;$('roomView').classList.add('hidden');$('welcome').classList.remove('hidden')}
$('leaveRoom').onclick=leave;window.addEventListener('beforeunload',()=>{if(session&&navigator.sendBeacon){navigator.sendBeacon(`${API}/rooms/${session.roomId}/members/${session.memberId}/presence?online=false`)}});
