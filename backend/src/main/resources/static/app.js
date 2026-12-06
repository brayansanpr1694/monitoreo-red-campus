'use strict';
let dashboard = null;
let currentView = 'resumen';
let changingScenario = false;
let scenariosOpen = false;
let requestVersion = 0;
let toastTimer;
const $ = selector => document.querySelector(selector);
const escapeHtml = value => String(value ?? '').replace(/[&<>"']/g, char => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[char]));
const labels = {HEALTHY:'Responde',DOWN:'Con fallos',SLOW:'Con demora',OBSERVING:'En observación',UNKNOWN:'Sin lecturas'};
const symbols = {campus:'▣',portal:'▤',biblioteca:'▥',correo:'✉'};
const formatTime = date => new Date(date).toLocaleTimeString('es-CO',{hour:'2-digit',minute:'2-digit',second:'2-digit',timeZone:'America/Bogota'});
function badge(status) { return `<span class="status ${escapeHtml(status)}">${escapeHtml(labels[status] || status)}</span>`; }
function notify(message) { clearTimeout(toastTimer); $('#toast').textContent=message; $('#toast').hidden=false; toastTimer=setTimeout(()=>$('#toast').hidden=true,6000); }
async function api(path,options) {
  const response=await fetch(path,{cache:'no-store',...options});
  if(!response.ok) { let error; try { error=await response.json(); } catch {} throw new Error(error?.message || 'No se completó la solicitud.'); }
  return response.json();
}
async function load() {
  if(changingScenario)return;
  const version=++requestVersion;
  try {
    const result=await api('/api/dashboard');
    if(version!==requestVersion)return;
    dashboard=result; render(); $('#error-banner').hidden=true;
    $('#connection').textContent='Sonda conectada'; $('#connection').classList.remove('off');
  } catch(error) {
    if(version!==requestVersion)return;
    $('#error-banner').textContent='No pudimos actualizar la lectura. La información anterior puede estar desactualizada. '+error.message;
    $('#error-banner').hidden=false; $('#loading').hidden=true;
    $('#connection').textContent='Sin conexión con la sonda'; $('#connection').classList.add('off');
  }
}
function render() {
  const d=dashboard, active=d.incidents.filter(i=>!i.resolvedAt);
  $('#loading').hidden=true; $('#content').hidden=false;
  const demo=d.mode==='DEMO';
  $('#demo-banner').hidden=!demo; $('#scenario-bar').hidden=!demo||!scenariosOpen; $('#scenario-toggle').hidden=!demo; $('#scenario-toggle').setAttribute('aria-expanded',scenariosOpen);
  $('#workspace-mode').textContent=demo?'Entorno de demostración':'Sondas HTTP configuradas';
  $('#data-origin').textContent=demo?'Datos simulados · Historial en memoria':'Comprobaciones HTTP · Historial en memoria';
  $('#last-update').textContent='Lectura '+formatTime(d.lastUpdated);
  document.querySelectorAll('[data-scenario]').forEach(button=>{const selected=button.dataset.scenario===d.scenario;button.classList.toggle('active',selected);button.setAttribute('aria-pressed',selected);});
  const healthy=d.services.filter(s=>s.status==='HEALTHY').length;
  const affected=d.services.filter(s=>s.status==='DOWN'||s.status==='SLOW').length;
  const metrics=[
    ['Servicios sin alertas',`${healthy}<span class="unit">/ ${d.services.length}</span>`,'Con una lectura correcta','good','✓'],
    ['Incidencias abiertas',active.length,active.length?'Agrupadas para investigar':'Sin incidencias confirmadas',active.length?'alert':'','!'],
    ['Servicios afectados',affected,'No representa personas afectadas',affected?'alert':'','▤'],
    ['Confirmación del fallo','3<span class="unit">lecturas</span>',`Sondas cada ${d.intervalSeconds} s más su duración`,'','◷']
  ];
  $('#metrics').innerHTML=metrics.map(([label,value,note,kind,icon])=>`<article class="metric ${kind}"><div class="metric-top"><span>${label}</span><span class="metric-icon" aria-hidden="true">${icon}</span></div><div class="metric-value">${value}</div><div class="metric-note">${note}</div></article>`).join('');
  $('#incident-count').textContent=active.length;
  const allHealthy=d.services.length>0&&healthy===d.services.length;
  $('#incidents').innerHTML=active.length?active.map(incidentCard).join(''):`<div class="empty"><div class="empty-symbol" aria-hidden="true">${allHealthy?'✓':'◷'}</div><h3>${d.services.length?allHealthy?'Todo está respondiendo.':'Estamos comprobando las señales.':'Empieza por un servicio.'}</h3><p>${d.services.length?'No hay incidencias confirmadas. Las comprobaciones continúan; puedes explorar cada servicio para ver su historial.':'Configura una URL de salud en Spring Boot y reinicia la aplicación. El panel comenzará a aprender con las primeras lecturas.'}</p>${d.services.length?'':'<button class="button" data-settings style="margin-top:20px">Configurar una sonda</button>'}</div>`;
  $('#service-list').innerHTML=d.services.length?d.services.map(serviceRow).join(''):'<p class="padded muted">Aún no hay servicios configurados.</p>';
  $('#services-grid').innerHTML=d.services.map(serviceCard).join('') || '<div class="empty"><h3>No hay sondas configuradas.</h3><p>Abre la configuración para conectar tu primer servicio.</p></div>';
  $('#recent-events').innerHTML=d.timeline.slice(0,3).map(eventRow).join('') || '<p class="muted">Todavía no hay cambios de estado.</p>';
  $('#all-events').innerHTML=d.timeline.map(eventRow).join('') || '<p class="muted">La actividad aparecerá al detectar un cambio.</p>';
  $('#resolved-list').innerHTML=d.incidents.filter(i=>i.resolvedAt).map(i=>`<article class="resolved-item"><strong>${escapeHtml(i.title)}</strong><p>Cerrado a las ${formatTime(i.resolvedAt)}. Revisa la actividad para conocer el contexto del cambio.</p><button class="text-button" data-incident="${escapeHtml(i.id)}">Consultar registro</button></article>`).join('') || '<p class="muted">Los incidentes recuperados aparecerán aquí. El historial se borra al reiniciar.</p>';
}
function incidentCard(i) {
  return `<article class="incident"><div class="incident-tagbar"><span class="priority-tag">REQUIERE REVISIÓN</span><span>${i.serviceIds.length} ${i.serviceIds.length===1?'servicio':'servicios'}</span><span>${i.acknowledged?'En atención':'Pendiente de atención'}</span></div><div class="incident-body"><h3>${escapeHtml(i.title)}</h3><p>${escapeHtml(i.explanation)}</p><div class="service-chips">${i.serviceNames.map(n=>`<span class="service-chip">${escapeHtml(n)}</span>`).join('')}</div><div class="incident-suggestion"><span aria-hidden="true">✳</span><span>${escapeHtml(i.hypothesis)}</span></div><div class="incident-actions"><button class="button" data-incident="${escapeHtml(i.id)}">Entender y atender</button><small>Señal inicial · ${formatTime(i.firstObserved)}</small></div></div></article>`;
}
function serviceRow(s) { return `<button class="service-row" data-service="${escapeHtml(s.id)}" aria-label="Ver ${escapeHtml(s.name)}: ${escapeHtml(labels[s.status])}"><span class="service-icon" aria-hidden="true">${symbols[s.id]||'▣'}</span><span class="service-info"><strong>${escapeHtml(s.name)}</strong><small>${escapeHtml(s.audience || 'Servicio configurado')}</small></span>${badge(s.status)}</button>`; }
function serviceCard(s) { return `<button class="service-card" data-service="${escapeHtml(s.id)}"><span class="service-card-top"><span class="service-icon" aria-hidden="true">${symbols[s.id]||'▣'}</span>${badge(s.status)}</span><h3>${escapeHtml(s.name)}</h3><p>${escapeHtml(s.message)}</p><span class="reading">${s.latencyMs===null?'Sin lectura':escapeHtml(s.latencyMs)}<small>${s.latencyMs===null?'':' ms'}</small></span><span class="card-link">Ver comprobaciones</span></button>`; }
function eventRow(e) { return `<article class="event"><span class="event-marker ${escapeHtml(e.type)}" aria-hidden="true">${e.type==='INCIDENT'?'!':e.type==='RECOVERY'?'✓':'·'}</span><div class="event-text"><strong>${escapeHtml(e.title)}</strong><p>${escapeHtml(e.detail)}</p></div><time datetime="${escapeHtml(e.at)}">${formatTime(e.at)}</time></article>`; }
function openIncident(id) {
  const i=dashboard.incidents.find(i=>i.id===id); if(!i){notify('El escenario cambió; actualiza la lectura.');return;}
  $('#detail-content').innerHTML=`<h2 id="detail-title">${escapeHtml(i.title)}</h2><div class="dialog-badges"><span class="status ${i.resolvedAt?'HEALTHY':'SLOW'}">${i.resolvedAt?'Registro cerrado':i.acknowledged?'En atención':'Por atender'}</span><span class="status UNKNOWN">${dashboard.mode==='DEMO'?'Datos simulados':'Sonda HTTP'}</span></div><p>${escapeHtml(i.explanation)}</p><div class="service-chips">${i.serviceNames.map(n=>`<span class="service-chip">${escapeHtml(n)}</span>`).join('')}</div><div class="dialog-meta"><span>Primera señal: ${formatTime(i.firstObserved)}</span><span>Confirmación: ${formatTime(i.detectedAt)}</span></div><h3>Tu ruta de comprobación</h3>${i.steps.map((s,index)=>`<section class="step"><span class="step-number">${index+1}</span><div><h4>${escapeHtml(s.title)}</h4><p>${escapeHtml(s.action)}</p><small>${escapeHtml(s.reason)}</small></div></section>`).join('')}<details class="evidence"><summary>Ver la evidencia técnica</summary><ul>${i.evidence.map(e=>`<li>${escapeHtml(e)}</li>`).join('')}</ul><p class="muted">Evidencia conservada al cerrar el registro. En un incidente abierto puede actualizarse con las lecturas.</p></details><div class="notice"><strong>Lo que todavía no sabemos</strong><p>${escapeHtml(i.limitation)}</p></div><div class="dialog-actions">${i.resolvedAt?'':`<button class="button" data-ack="${escapeHtml(i.id)}" ${i.acknowledged?'disabled':''}>${i.acknowledged?'Marcado en atención':'Me encargo de revisarlo'}</button>`}<a class="button light" href="/api/incidents/${encodeURIComponent(i.id)}/report" download>Descargar informe</a></div>`;
  if(!$('#detail-dialog').open)$('#detail-dialog').showModal();
}
function openService(id) {
  const s=dashboard.services.find(s=>s.id===id);if(!s)return;
  const points=s.history.slice(-30), max=Math.max(...points.filter(p=>p.success).map(p=>p.latencyMs),s.thresholdMs,100);
  const x=index=>16+index*(548/Math.max(points.length-1,1));
  const y=latency=>125-(latency/max)*105;
  let path='',inSegment=false;
  for(let index=0;index<points.length;index++){const sample=points[index];if(sample.success){path+=`${inSegment?' L':' M'}${x(index).toFixed(1)},${y(sample.latencyMs).toFixed(1)}`;inSegment=true;}else inSegment=false;}
  $('#detail-content').innerHTML=`<h2 id="detail-title">${escapeHtml(s.name)}</h2>${badge(s.status)}<p>${escapeHtml(s.message)}</p><p class="reading-big">${s.latencyMs===null?'Comprobación con fallo':escapeHtml(s.latencyMs)+' ms'}</p><p class="muted">Mediana habitual: ${s.baselineMs===null?'aprendiendo':escapeHtml(s.baselineMs)+' ms'} · ${s.baselineCount} lecturas de referencia · Umbral: ${s.thresholdMs} ms</p><div class="dialog-actions"><a class="button light" href="/api/services/${encodeURIComponent(s.id)}/history.csv" download>Descargar historial CSV</a></div><h3>Últimas comprobaciones</h3><svg class="chart" viewBox="0 0 580 145" role="img" aria-label="Historial de tiempo de respuesta. Los puntos bajos marcan comprobaciones fallidas."><path d="${path}"/>${points.map((sample,index)=>!sample.success?`<circle cx="${x(index)}" cy="132" r="3"/>`:'').join('')}</svg><div class="chart-caption">Línea verde: tiempo de respuesta. Puntos terracota: comprobación fallida. Valores exactos en la tabla.</div><details class="evidence"><summary>Consultar valores y resultado de cada sonda</summary><table class="sample-table"><thead><tr><th scope="col">Hora</th><th scope="col">Tiempo</th><th scope="col">Resultado</th></tr></thead><tbody>${[...points].reverse().map(p=>`<tr><td>${formatTime(p.at)}</td><td>${p.success?escapeHtml(p.latencyMs)+' ms':'Sin respuesta'}</td><td>${escapeHtml(p.detail)}</td></tr>`).join('')}</tbody></table></details><p class="muted">${dashboard.mode==='DEMO'?'Este historial es sintético.':'La sonda comprueba HEAD en la URL configurada. No verifica funciones autenticadas ni todo el recorrido de un usuario.'}</p>`;
  if(!$('#detail-dialog').open)$('#detail-dialog').showModal();
}
function navigate(view) {
  if(!['resumen','servicios','historial'].includes(view))view='resumen';currentView=view;
  const title={resumen:['Resumen','Tu campus, de un vistazo.','Entiende qué ocurre y por dónde empezar.'],servicios:['Servicios','Cada servicio tiene su propio pulso.','Compara la última lectura con su comportamiento habitual.'],historial:['Actividad','Lo que cambió, con contexto.','Un registro de las señales y las acciones de atención.']}[view];
  document.querySelectorAll('.view').forEach(el=>el.hidden=el.id!=='view-'+view);
  document.querySelectorAll('[data-view]').forEach(button=>{button.classList.toggle('active',button.dataset.view===view);if(button.dataset.view===view)button.setAttribute('aria-current','page');else button.removeAttribute('aria-current');});
  $('#view-label').textContent=title[0];$('#page-title').textContent=title[1];$('#page-subtitle').textContent=title[2];
}
async function setScenario(scenario) {
  if(changingScenario)return;changingScenario=true;++requestVersion;
  document.querySelectorAll('[data-scenario]').forEach(b=>b.disabled=true);
  try { dashboard=await api('/api/demo/scenario',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({scenario})});$('#detail-dialog').close();render();notify('Escenario cargado. Se reinició el historial simulado.'); }
  catch(error){notify(error.message);}finally{changingScenario=false;document.querySelectorAll('[data-scenario]').forEach(b=>b.disabled=false);}
}
document.addEventListener('click',async event=>{
  const button=event.target.closest('button');if(!button)return;
  if(button.matches('[data-view]'))navigate(button.dataset.view);
  else if(button.id==='scenario-toggle'){scenariosOpen=!scenariosOpen;render();}
  else if(button.matches('[data-scenario]'))await setScenario(button.dataset.scenario);
  else if(button.matches('[data-incident]'))openIncident(button.dataset.incident);
  else if(button.matches('[data-service]'))openService(button.dataset.service);
  else if(button.matches('[data-ack]')){button.disabled=true;try{await api(`/api/incidents/${encodeURIComponent(button.dataset.ack)}/acknowledge`,{method:'POST'});await load();openIncident(button.dataset.ack);notify('Marcado en atención. Las sondas continúan comprobando el servicio.');}catch(error){button.disabled=false;notify(error.message);}}
  else if(button.matches('.close-dialog'))button.closest('dialog').close();
  else if(['help-button','demo-help','rules-button'].includes(button.id))$('#help-dialog').showModal();
  else if(['settings-button','add-service'].includes(button.id)||button.hasAttribute('data-settings'))$('#settings-dialog').showModal();
  else if(button.id==='refresh-button'){button.disabled=true;await load();button.disabled=false;}
  else if(button.id==='all-services')navigate('servicios');
  else if(button.id==='all-activity')navigate('historial');
});
document.querySelectorAll('dialog').forEach(dialog=>dialog.addEventListener('click',event=>{if(event.target===dialog){const r=dialog.getBoundingClientRect();if(event.clientX<r.left||event.clientX>r.right||event.clientY<r.top||event.clientY>r.bottom)dialog.close();}}));
navigate(currentView);load();setInterval(()=>{if(!document.hidden)load();},5000);
