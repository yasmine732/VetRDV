import {Component, computed, signal} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {authorize,callback,endSession} from './auth';
import {fields,labels,options,refs,sections,states} from './catalog';

type Row=Record<string,any>;
type Toast={id:number;title:string;text:string;urgent:boolean;page:string};

const HIDDEN=new Set(['id','motDePasse','statut','status','version','slotId','reservedSlotId','reservedTimeKey','specialite','demandeVet','medicalRecord']);
const NOTIF_LABELS:Record<string,string>={CONFIRMATION:'Rendez-vous confirmé',ANNULATION:'Rendez-vous annulé',RAPPEL:'Rappel',FIN_CONSULTATION:'Consultation terminée',
  URGENCE_DECLAREE:'Urgence déclarée',URGENCE_ASSIGNEE:'Urgence prise en charge',URGENCE_RESOLUE:'Urgence résolue',URGENCE_ANNULEE:'Urgence annulée',
  COMPTE:'Compte',ANIMAL:'Animal',VETERINAIRE:'Fiche vétérinaire',DOSSIER_MEDICAL:'Dossier médical',INFORMATION:'Information',
  DEMANDE_VET:'Demande de compte vétérinaire',DEMANDE_ACCEPTEE:'Demande acceptée',DEMANDE_REFUSEE:'Demande refusée'};
const FAILED:Record<string,string>={annuaire:'noms des comptes',waiting:'urgences en attente',mine:'mes urgences'};
const ACTIVE_EMERGENCY=['PENDING','ASSIGNED','IN_PROGRESS'];

function ymd(d:Date){return d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0')}
function monday(d:Date){const m=new Date(d.getFullYear(),d.getMonth(),d.getDate());const day=(m.getDay()+6)%7;m.setDate(m.getDate()-day);return m}

@Component({selector:'app-root',imports:[FormsModule],templateUrl:'./app.html'})
export class App {
  sections=sections;labels=labels;options=options;refs=refs;states=states;
  account=signal<Row|null>(null);
  busy=signal(false);error=signal('');success=signal('');
  data=signal<Record<string,Row[]>>({});
  toasts=signal<Toast[]>([]);
  /** Fiche du dossier médical ouverte : record=null quand l'animal n'a pas encore de dossier. */
  recordView=signal<{animal:Row,record:Row|null}|null>(null);
  slots=signal<Row[]>([]);slotsState=signal<'idle'|'loading'|'ready'|'closed'|'error'>('idle');
  week=signal(monday(new Date()));
  page='home';mode='';search='';form:Row={};editing:Row={};signup=false;
  token='';idToken='';email='';password='';nom='';prenom='';demandeVet=false;
  booking:Row={};planningVetId:number|null=null;
  readonly hours=Array.from({length:16},(_,i)=>String(9+Math.floor(i/2)).padStart(2,'0')+':'+(i%2?'30':'00'));
  private seen=new Set<string>();private emergenciesSeen=new Set<number>();private timer:any=null;private toastId=0;

  get role(){return this.account()?.['role']}
  get owner(){return this.role==='OWNER'}
  get vet(){return this.role==='VET'}
  get admin(){return this.role==='ADMIN'}
  get me(){return this.account()?.['id']}
  /** Fiche vétérinaire du compte connecté (si c'est un vétérinaire). */
  get myVet():Row|undefined{return (this.data()['vets']||[]).find(v=>v['userId']===this.me)}
  /** Pages utiles seulement, selon le rôle. */
  get menu(){
    if(this.owner)return ['home','animals','appointments','emergencies','medical-records','notifications'];
    if(this.vet)return ['home','planning','appointments','emergencies','medical-records','notifications',...(this.myVet?[]:['vets'])];
    return ['home','users','vets','clinics','appointments','emergencies'];
  }
  /** Données chargées (indépendantes du menu : un vétérinaire a besoin des animaux pour afficher leurs noms). */
  get loads(){
    if(this.owner)return ['animals','appointments','emergencies','notifications'];
    if(this.vet)return ['animals','appointments','emergencies','medical-records','consultations','vaccinations','prescriptions','notifications','clinics'];
    return ['users','clinics','animals','appointments','emergencies'];
  }
  readonly icons:Record<string,string>={tech:'🔬',home:'🏠',animals:'🐾',appointments:'📅',planning:'🗓️',emergencies:'🚨','medical-records':'📋',notifications:'🔔',clinics:'🏥',vets:'🩺',users:'👥'};
  /** Cartes de la vue d'ensemble, adaptées au rôle. */
  get homeStats(){
    const d=this.data(),n=(k:string)=>d[k]?.length??0;
    const unread=(d['notifications']||[]).filter(x=>x['statut']!=='READ').length;
    const upcoming=(d['appointments']||[]).filter(a=>['PENDING','CONFIRMED'].includes(a['statut'])).length;
    if(this.owner)return [{k:'animals',t:'Mes animaux',v:n('animals')},{k:'appointments',t:'Rendez-vous à venir',v:upcoming},{k:'emergencies',t:'Urgences',v:n('emergencies')},{k:'notifications',t:'Non lues',v:unread}];
    if(this.vet)return [{k:'planning',t:'Aujourd’hui',v:this.todayAppointments().length},{k:'appointments',t:'Rendez-vous à venir',v:upcoming},{k:'emergencies',t:'Urgences en attente',v:this.pendingEmergencies().length},{k:'notifications',t:'Non lues',v:unread}];
    return [{k:'users',t:'Comptes',v:n('users')},{k:'users',t:'Demandes vétérinaires',v:this.vetRequests().length},{k:'vets',t:'Vétérinaires',v:(d['vets']||[]).length},{k:'emergencies',t:'Urgences en attente',v:this.pendingEmergencies().length}];
  }
  initials(){const a=this.account();return ((a?.['prenom']?.[0]||'')+(a?.['nom']?.[0]||'')).toUpperCase()||(a?.['email']?.[0]||'?').toUpperCase()}
  roleName(){return this.admin?'Administrateur':this.owner?'Propriétaire':'Vétérinaire'}
  // ---------- Fin de consultation : compte rendu enregistré automatiquement ----------
  finishing:Row|null=null;report:Row={};
  finish(a:Row){this.finishing=a;this.mode='finish';this.error.set('');this.report={consultationDate:this.today,reason:a['motif']||'',diagnosis:'',treatment:'',notes:''}}
  saveFinish(){const a=this.finishing;if(!a)return;this.run(async()=>{
    let rec=(this.data()['medical-records']||[]).find(r=>r['animalId']===a['animalId']);
    if(!rec){try{rec=await this.api('medical-records/animal/'+a['animalId'])}catch{rec=undefined}}
    if(!rec)rec=await this.api('medical-records','POST',{animalId:a['animalId'],allergies:'',medicalHistory:'',notes:''});
    await this.api('consultations','POST',{...this.report,medicalRecordId:rec!['id'],veterinarianId:a['vetId'],appointmentId:a['id']});
    await this.api('appointments/'+a['id']+'/status','PUT',{statut:'DONE'});
    this.mode='';this.finishing=null;
    this.success.set('Consultation de '+this.animalName(a['animalId'])+' enregistrée dans son dossier médical. Le propriétaire reçoit un message d’au revoir.');
    await this.refresh();
  })}
  sectionName(k:string){return this.vet&&k==='vets'?'Ma fiche vétérinaire':sections[k]}
  get canCreate(){
    if(['home','planning'].includes(this.page))return false;
    if(this.page==='medical-records'&&this.recordView())return false;
    if(this.owner)return ['animals','appointments','emergencies'].includes(this.page);
    if(this.vet)return this.page==='vets'&&!this.myVet;
    return ['users','vets','clinics','animals'].includes(this.page);
  }
  get visibleFields(){return (fields[this.mode]||'').split(' ').filter(k=>!(this.owner&&k==='ownerId'||this.vet&&this.mode==='vets'&&k==='userId'
    ||['consultations','vaccinations','prescriptions'].includes(this.mode)&&this.editing['medicalRecordId']&&['medicalRecordId','veterinarianId'].includes(k)))}
  get rows(){
    const q=this.search.trim().toLowerCase();
    let list=(this.data()[this.page]||[]).filter(r=>!q||this.label(this.page,r).toLowerCase().includes(q));
    if(this.page==='users')list=[...list].sort((a,b)=>Number(!!b['demandeVet']&&b['role']==='OWNER')-Number(!!a['demandeVet']&&a['role']==='OWNER'));
    if(this.page==='notifications')list=[...list].sort((a,b)=>String(b['createdAt']||'').localeCompare(String(a['createdAt']||'')));
    if(this.page==='appointments')list=[...list].sort((a,b)=>String(b['dateHeure']||'').localeCompare(String(a['dateHeure']||'')));
    if(this.page==='emergencies')list=[...list].sort((a,b)=>Number(ACTIVE_EMERGENCY.includes(b['status']))-Number(ACTIVE_EMERGENCY.includes(a['status'])));
    return list;
  }
  pendingEmergencies=computed(()=>(this.data()['emergencies']||[]).filter(e=>e['status']==='PENDING'));

  constructor(){if(location.search)this.run(async()=>{
    const auth=await callback();if(!auth)return;
    this.token=auth.token;this.idToken=auth.idToken;
    this.account.set(await this.api('users/'+auth.id));await this.refresh();this.startPolling();
  })}
  async run(fn:()=>Promise<void>){
    if(this.busy())return;
    this.error.set('');this.success.set('');this.busy.set(true);
    try{await fn()}catch(e){this.error.set(e instanceof Error?e.message:'Erreur de connexion')}finally{this.busy.set(false)}
  }
  async api(path:string,method='GET',body?:Row){
    const headers:Record<string,string>={};
    if(this.token)headers['Authorization']='Bearer '+this.token;
    if(body)headers['Content-Type']='application/json';
    const t0=performance.now();
    const res=await fetch('/api/'+path,{method,headers,body:body?JSON.stringify(body):undefined,signal:AbortSignal.timeout(15000)});
    const text=await res.text();
    if(method!=='GET'&&!path.startsWith('users/login'))this.logCall(method,path,body,res.status,Math.round(performance.now()-t0));
    let value;try{value=JSON.parse(text)}catch{value=null}
    if(res.status===401&&this.token){this.clear();throw Error('Session expirée. Reconnectez-vous.')}
    if(!res.ok){const e:any=Error(value?.message||value?.detail||({403:'Accès refusé ou identifiants incorrects.',409:'Cette entrée existe déjà ou l’heure est déjà réservée.',503:'Service indisponible. Réessayez dans un instant.'} as Row)[res.status]||'Requête refusée ('+res.status+')');e.status=res.status;throw e}
    if(text && value===null && method!=='DELETE')throw Error('Réponse inattendue de la passerelle.');
    return value;
  }
  /** Appel discret (pas de barre de chargement) pour les popups et les heures disponibles. */
  private async quiet(path:string){
    const res=await fetch('/api/'+path,{headers:{Authorization:'Bearer '+this.token},signal:AbortSignal.timeout(10000)});
    if(!res.ok)throw Error(String(res.status));
    return res.json();
  }

  // ---------- Connexion ----------
  login(){this.run(async()=>{
    const body={email:this.email.trim(),motDePasse:this.password};
    if(this.signup){
      await this.api('users','POST',{...body,nom:this.nom.trim(),prenom:this.prenom.trim(),demandeVet:this.demandeVet});
      this.signup=false;
    }
    const {token,...user}=await this.api('users/login','POST',body);
    this.password='';this.token=token;this.account.set(user);await this.refresh();this.startPolling();
    if(this.owner&&this.demandeVet)this.pushToast('Demande envoyée','Un administrateur va vérifier votre profil de vétérinaire et activer votre compte VET.',false,'home');
    this.demandeVet=false;
  })}
  sso(){this.run(authorize)}
  clear(){this.stopPolling();this.account.set(null);this.token='';this.idToken='';this.data.set({});this.toasts.set([]);this.seen.clear();this.emergenciesSeen.clear();this.nav('home')}
  logout(){const id=this.idToken;this.clear();if(id)endSession(id)}
  nav(k:string){this.page=k;this.search='';this.mode='';this.success.set('');this.error.set('');this.recordView.set(null)}

  // ---------- Chargement des données ----------
  async refresh(silent=false){
    const partial:Record<string,Row[]>={};const failed:string[]=[];
    const load=async(k:string,path=k)=>{
      try{const rows=await this.api(path);partial[k]=Array.isArray(rows)?rows:rows?[rows]:[]}
      catch(e){if(!this.token)throw e;failed.push(sections[k]||FAILED[k]||k)}
    };
    await Promise.all([load('vets'),load('annuaire','users/annuaire')]);
    const vet=partial['vets']?.find(v=>v['userId']===this.me);
    await Promise.all(this.loads.map(async k=>{
      if(k==='notifications')return load(k,'notifications?userId='+this.me);
      if(this.vet&&k==='appointments'){if(!vet){failed.push('Fiche vétérinaire à créer');return}return load(k,'appointments?vetId='+vet['id'])}
      if(this.vet&&k==='emergencies'){
        await Promise.all([vet?load('mine','emergencies?vetId='+vet['id']):Promise.resolve(),load('waiting','emergencies?statut=PENDING')]);
        const merged=new Map<number,Row>();for(const e of [...(partial['waiting']||[]),...(partial['mine']||[])])merged.set(e['id'],e);
        partial['emergencies']=[...merged.values()];delete partial['mine'];delete partial['waiting'];return;
      }
      return load(k);
    }));
    if(this.token)this.data.set(partial);
    if(failed.length&&!silent)this.error.set('Accès incomplet · '+[...new Set(failed)].join(', '));
  }
  reload(){this.run(()=>this.refresh())}

  // ---------- Popups (notifications et urgences) ----------
  /** Toutes les 10 s : popups + mise à jour automatique des données (plus besoin d'« Actualiser »). */
  private startPolling(){this.stopPolling();this.poll(true);this.timer=setInterval(async()=>{await this.poll(false);if(!this.mode&&!this.busy()&&this.token){try{await this.refresh(true)}catch{}}},10000)}
  private stopPolling(){if(this.timer)clearInterval(this.timer);this.timer=null;if(this.techTimer)clearInterval(this.techTimer);this.techTimer=null}
  private async poll(initial:boolean){
    if(!this.token)return;
    try{
      const list:Row[]=await this.quiet('notifications?userId='+this.me);
      const fresh=list.filter(n=>!this.seen.has(n['id']));fresh.forEach(n=>this.seen.add(n['id']));
      const toShow=initial?fresh.filter(n=>n['statut']!=='READ').slice(-3):fresh;
      for(const n of toShow)this.pushToast(NOTIF_LABELS[n['typeNotif']]||'Notification',n['contenu']||'',String(n['typeNotif']).startsWith('URGENCE'),n['typeNotif']==='DEMANDE_VET'?'users':'notifications');
      if(this.admin&&toShow.some(n=>n['typeNotif']==='DEMANDE_VET'))this.refreshQuietUsers();
      if(fresh.length&&!initial)this.data.update(d=>({...d,notifications:list}));
    }catch{}
    if(this.vet){
      try{
        const waiting:Row[]=await this.quiet('emergencies?statut=PENDING');
        const fresh=waiting.filter(e=>!this.emergenciesSeen.has(e['id']));fresh.forEach(e=>this.emergenciesSeen.add(e['id']));
        if(initial&&waiting.length)this.pushToast('URGENCE',waiting.length+' urgence(s) en attente d’un vétérinaire.',true,'emergencies');
        else for(const e of fresh)this.pushToast('URGENCE · '+this.animalName(e['animalId']),e['description']||'Nouvelle urgence déclarée',true,'emergencies');
        if(fresh.length&&!initial)this.data.update(d=>{const merged=new Map<number,Row>();for(const e of [...(d['emergencies']||[]),...waiting])merged.set(e['id'],e);return {...d,emergencies:[...merged.values()]}});
      }catch{}
    }
  }
  /** Recharge la liste des comptes (admin) pour faire apparaître une nouvelle demande vétérinaire. */
  private async refreshQuietUsers(){try{const users=await this.quiet('users');this.data.update(d=>({...d,users}))}catch{}}
  vetRequests=computed(()=>(this.data()['users']||[]).filter(u=>u['demandeVet']&&u['role']==='OWNER'));
  pushToast(title:string,text:string,urgent:boolean,page:string){
    const toast={id:++this.toastId,title,text,urgent,page};
    this.toasts.update(t=>[...t.slice(-4),toast]);
    if(!urgent)setTimeout(()=>this.closeToast(toast.id),8000);
  }
  closeToast(id:number){this.toasts.update(t=>t.filter(x=>x.id!==id))}
  openToast(t:Toast){this.closeToast(t.id);this.nav(t.page)}

  // ---------- Noms à la place des ids ----------
  fullName(r:Row|undefined|null){if(!r)return '';const n=[r['prenom'],r['nom']].filter(Boolean).join(' ').trim();return n||r['email']||'Utilisateur'}
  person(id:any){if(id==null)return '';if(id===this.me)return this.fullName(this.account())+' (vous)';const p=[...(this.data()['annuaire']||[]),...(this.data()['users']||[])].find(u=>u['id']===id);return p?this.fullName(p):'Utilisateur inconnu'}
  animal(id:any){return (this.data()['animals']||[]).find(a=>a['id']===id)}
  animalName(id:any){return this.animal(id)?.['nom']||'Animal'}
  /** Nom d'un vétérinaire = prénom et nom de son compte (repli : nom de la fiche). */
  vetLabel(v:Row|undefined){if(!v)return 'Vétérinaire';const u=(this.data()['annuaire']||[]).find(x=>x['id']===v['userId'])||(v['userId']===this.me?this.account():null);const n=u?[u['prenom'],u['nom']].filter(Boolean).join(' ').trim():'';return n?'Dr '+n:(v['nom']||'Vétérinaire')}
  vetName(id:any){return this.vetLabel((this.data()['vets']||[]).find(v=>v['id']===id))}
  when(v:any){if(!v)return '';const d=new Date(String(v).length<=10?v+'T00:00':v);if(isNaN(+d))return String(v);
    return String(v).length<=10?d.toLocaleDateString('fr-FR',{day:'numeric',month:'long',year:'numeric'}):d.toLocaleDateString('fr-FR',{weekday:'short',day:'numeric',month:'short'})+' à '+d.toLocaleTimeString('fr-FR',{hour:'2-digit',minute:'2-digit'})}
  age(v:any){if(!v)return '';const b=new Date(v+'T00:00'),n=new Date();let y=n.getFullYear()-b.getFullYear();if(n<new Date(n.getFullYear(),b.getMonth(),b.getDate()))y--;return y<1?'moins d’un an':y+' an'+(y>1?'s':'')}
  label(kind:string,r:Row):string{
    switch(kind){
      case 'users':case 'annuaire':return this.fullName(r);
      case 'vets':return this.vetLabel(r)+(r['clinic']?.['nom']?' · '+r['clinic']['nom']:'');
      case 'appointments':return this.animalName(r['animalId'])+(r['dateHeure']?' · '+this.when(r['dateHeure']):'');
      case 'medical-records':return 'Dossier de '+this.animalName(r['animalId']);
      case 'emergencies':return 'Urgence · '+this.animalName(r['animalId']);
      case 'notifications':return NOTIF_LABELS[r['typeNotif']]||'Notification';
    }
    return r['nom']||r['reason']||r['vaccineName']||r['medicationName']||r['sujet']||r['description']||'Fiche';
  }
  details(r:Row){
    const t=this.label(this.page,r);
    return Object.keys(r).filter(k=>labels[k]&&!HIDDEN.has(k)&&r[k]!=null&&r[k]!==''&&r[k]!==t
      &&!(this.page==='users'&&['nom','prenom'].includes(k))&&!(k==='clinicId'&&r['clinic'])&&!(this.page==='appointments'&&k==='dateHeure')
      &&!(this.owner&&k==='ownerId')&&!(this.page==='notifications'&&k==='userId')
      &&!(this.page==='emergencies'&&['priority','animalId'].includes(k))&&!(this.page==='appointments'&&k==='animalId')&&!(this.page==='vets'&&k==='nom'));
  }
  show(k:string,v:any){
    if(['ownerId','userId'].includes(k))return this.person(v);
    if(['vetId','veterinarianId'].includes(k))return this.vetName(v);
    if(k==='animalId')return this.animalName(v);
    if(k==='clinic')return v?.['nom']?v['nom']+(v['ville']?', '+v['ville']:''):'';
    if(k==='clinicId')return (this.data()['clinics']||[]).find(c=>c['id']===v)?.['nom']||'Clinique';
    if(k==='medicalRecordId'){const rec=(this.data()['medical-records']||[]).find(m=>m['id']===v);return rec?'Dossier de '+this.animalName(rec['animalId']):'Dossier médical'}
    if(k==='appointmentId'){const a=(this.data()['appointments']||[]).find(x=>x['id']===v);return a?this.label('appointments',a):'Rendez-vous'}
    if(k==='consultationId'){const c=(this.data()['consultations']||[]).find(x=>x['id']===v);return c?(c['reason']||'Consultation')+(c['consultationDate']?' · '+this.when(c['consultationDate']):''):'Consultation'}
    if(k==='typeNotif')return NOTIF_LABELS[v]||v;
    if(typeof v==='string'&&/^\d{4}-\d{2}-\d{2}/.test(v))return this.when(v);
    return states[v]||String(v);
  }

  // ---------- Formulaires génériques ----------
  open(mode:string,row:Row={}){
    if(mode==='appointments'&&!row['id'])return this.openBooking();
    this.mode=mode;this.editing=row;this.error.set('');this.form={};
    for(const key of this.visibleFields)this.form[key]=row[key]??row[key.replace('Id','')]?.id??options[key]?.[0]??null;
  }
  choices(key:string){
    const kind=refs[key];
    return (this.data()[kind]||[]).filter(r=>{
      if(key==='ownerId')return r['role']==='OWNER';
      if(key==='animalId'&&this.form['ownerId'])return r['ownerId']===this.form['ownerId'];
      if(key==='appointmentId'&&this.recordView())return r['animalId']===this.recordView()!.animal['id'];
      if(key==='consultationId'&&this.editing['medicalRecordId'])return (r['medicalRecordId']??r['medicalRecord']?.['id'])===this.editing['medicalRecordId'];
      if(key==='userId'&&this.mode==='vets')return r['role']==='VET'&&!(this.data()['vets']||[]).some(v=>v['userId']===r['id']&&v['id']!==this.editing['id']);
      return true;
    });
  }
  save(){this.run(async()=>{
    const body={...this.form},id=this.editing['id'];
    if(this.owner&&fields[this.mode].includes('ownerId'))body['ownerId']=this.me;
    if(this.mode==='vets'&&!this.admin)body['userId']=this.me;
    if(['consultations','vaccinations','prescriptions'].includes(this.mode)&&this.editing['medicalRecordId']){body['medicalRecordId']=this.editing['medicalRecordId'];body['veterinarianId']=this.editing['veterinarianId']}
    if(this.mode==='users'){if(!body['motDePasse'])delete body['motDePasse'];if(id)body['demandeVet']=this.editing['demandeVet'];}
    if(this.mode==='notifications')body['statut']='PENDING';
    const path=this.mode==='users'&&!id?'users/admin':['assign','priority'].includes(this.mode)?'emergencies/'+id+'/'+this.mode:this.mode+(id?'/'+id:'');
    const animalId=body['animalId'],wasRecord=this.mode==='medical-records';
    await this.api(path,id?'PUT':'POST',body);this.mode='';this.form={};this.success.set('Enregistrement effectué.');await this.refresh();
    if(wasRecord&&!id&&animalId)await this.loadRecord(animalId);
  })}
  action(r:Row,op:string,body?:Row){
    if(['delete','cancel'].includes(op)&&!confirm('Confirmer cette opération sur « '+this.label(this.page,r)+' » ?'))return;
    this.run(async()=>{
      await this.api(this.page+'/'+r['id']+(op==='delete'?'':'/'+op),op==='delete'?'DELETE':'PUT',body);
      this.success.set(op==='status'&&body?.['statut']==='DONE'?'Consultation terminée : le propriétaire reçoit un message d’au revoir.':'Modification enregistrée.');await this.refresh();
    })
  }
  /** L'admin valide la demande « Je suis vétérinaire » : le compte passe au rôle VET. */
  validateVet(u:Row){this.run(async()=>{
    await this.api('users/'+u['id'],'PUT',{email:u['email'],role:'VET',statut:u['statut']||'ACTIVE',nom:u['nom'],prenom:u['prenom'],demandeVet:false});
    this.success.set(this.fullName(u)+' est maintenant vétérinaire et en a été notifié(e). Il/elle peut créer sa fiche, ou vous pouvez la créer dans « Vétérinaires ».');await this.refresh();
  })}
  /** L'admin refuse : le compte reste propriétaire et la personne est notifiée. */
  refuseVet(u:Row){if(!confirm('Refuser la demande de '+this.fullName(u)+' ?'))return;this.run(async()=>{
    await this.api('users/'+u['id'],'PUT',{email:u['email'],role:'OWNER',statut:u['statut']||'ACTIVE',nom:u['nom'],prenom:u['prenom'],demandeVet:false});
    this.success.set('Demande de '+this.fullName(u)+' refusée.');await this.refresh();
  })}
  takeEmergency(e:Row){const v=this.myVet;if(!v){this.error.set('Créez d’abord votre fiche vétérinaire.');return}
    this.run(async()=>{const res=await this.api('emergencies/'+e['id']+'/assign','PUT',{vetId:v['id']});await this.refresh();
      const rdv=(this.data()['appointments']||[]).find(a=>a['id']===res?.['appointmentId']);
      this.success.set('Urgence prise en charge.'+(rdv?' Premier rendez-vous libre réservé : '+this.when(rdv['dateHeure'])+'.':''))})}
  isMine(e:Row){return !!this.myVet&&e['vetId']===this.myVet['id']}
  isActive(e:Row){return ACTIVE_EMERGENCY.includes(e['status'])}

  // ---------- Prise de rendez-vous (horaires fixes) ----------
  get today(){return ymd(new Date())}
  openBooking(){this.mode='booking';this.error.set('');this.booking={animalId:null,vetId:null,date:this.today,dateHeure:null,motif:''};this.slots.set([]);this.slotsState.set('idle')}
  async loadSlots(){
    this.booking['dateHeure']=null;
    const {vetId,date}=this.booking;
    if(!vetId||!date){this.slots.set([]);this.slotsState.set('idle');return}
    this.slotsState.set('loading');
    try{const list:Row[]=await this.quiet('appointments/availability?vetId='+vetId+'&date='+date);this.slots.set(list);this.slotsState.set(list.length?'ready':'closed')}
    catch{this.slots.set([]);this.slotsState.set('error')}
  }
  pick(s:Row){if(s['disponible'])this.booking['dateHeure']=s['dateHeure']}
  book(){this.run(async()=>{
    const b=this.booking;
    await this.api('appointments','POST',{ownerId:this.me,animalId:b['animalId'],vetId:b['vetId'],dateHeure:b['dateHeure'],motif:b['motif']});
    this.mode='';this.success.set('Rendez-vous demandé pour le '+this.when(b['dateHeure'])+'. Le vétérinaire va le confirmer.');await this.refresh();
  })}

  // ---------- Planning du vétérinaire ----------
  get planningVet(){return this.vet?this.myVet?.['id']:this.planningVetId}
  get weekDays(){const m=this.week();return Array.from({length:5},(_,i)=>{const d=new Date(m);d.setDate(m.getDate()+i);return d})}
  dayLabel(d:Date){return d.toLocaleDateString('fr-FR',{weekday:'long',day:'numeric',month:'short'})}
  isToday(d:Date){return ymd(d)===this.today}
  shiftWeek(n:number){const d=new Date(this.week());d.setDate(d.getDate()+7*n);this.week.set(d)}
  thisWeek(){this.week.set(monday(new Date()))}
  cell(d:Date,h:string){const key=ymd(d)+'T'+h;return (this.data()['appointments']||[]).find(a=>a['vetId']===this.planningVet&&a['statut']!=='CANCELLED'&&String(a['dateHeure']||'').startsWith(key))}
  todayAppointments(){return (this.data()['appointments']||[]).filter(a=>a['statut']!=='CANCELLED'&&String(a['dateHeure']||'').startsWith(this.today)).sort((a,b)=>String(a['dateHeure']).localeCompare(String(b['dateHeure'])))}

  // ---------- Dossier médical en fiche ----------
  record(animalId:number){this.run(async()=>{await this.loadRecord(animalId)})}
  private async loadRecord(animalId:number){
    const animal=this.animal(animalId)||{id:animalId,nom:'Animal'};
    let record:Row|null=null;
    try{record=await this.api('medical-records/animal/'+animalId)}catch(e:any){if(![403,404].includes(e?.status))throw e}
    this.page='medical-records';this.mode='';this.search='';this.recordView.set({animal,record});
  }
  openRecord(r:Row){this.recordView.set({animal:this.animal(r['animalId'])||{id:r['animalId'],nom:'Animal'},record:r})}
  createRecord(animal:Row){this.open('medical-records',{animalId:animal['id']})}
  /** Ajout d'une consultation, d'un vaccin ou d'une ordonnance depuis la fiche (dossier et vétérinaire remplis automatiquement). */
  addEntry(kind:string,record:Row){this.open(kind,{medicalRecordId:record['id'],veterinarianId:this.myVet?.['id']})}
  hasRecord(animalId:any){return (this.data()['medical-records']||[]).some(r=>r['animalId']===animalId)}
  related(kind:string,record:Row){return (this.data()[kind]||[]).filter(x=>(x['medicalRecordId']??x['medicalRecord']?.['id'])===record['id'])}
  print(){window.print()}

  // ---------- Coulisses techniques : tout montrer depuis le front ----------
  journal=signal<Row[]>([]);queues=signal<Row[]|null>(null);eureka=signal<Row[]|null>(null);secTests=signal<Row[]>([]);
  private techTimer:any=null;private logId=0;
  /** Contenu du token de la session (Keycloak RS256 ou VetRDV HS256), décodé sans vérification. */
  get jwt():{header:Row,payload:Row}|null{
    if(!this.token)return null;
    const dec=(s:string)=>{const b=s.replace(/-/g,'+').replace(/_/g,'/');return JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(b+'='.repeat((4-b.length%4)%4)),c=>c.charCodeAt(0))))};
    try{const [h,p]=this.token.split('.');return {header:dec(h),payload:dec(p)}}catch{return null}
  }
  get jwtRoles(){const p=this.jwt?.payload;if(!p)return [];return [...new Set([...(p['realm_access']?.['roles']||[]).filter((r:string)=>['OWNER','VET','ADMIN'].includes(r)),...(p['role']?[p['role']]:[])])]}
  expiresIn(){const e=this.jwt?.payload['exp'];if(!e)return '';const s=Math.round(e-Date.now()/1000);return s<=0?'expiré':Math.floor(s/60)+' min '+(s%60)+' s'}
  get provider(){return this.jwt?.header['alg']==='RS256'?'Keycloak (OpenID Connect)':'VetRDV User Service (JWT maison)'}
  /** Ce que déclenche chaque appel : appels OpenFeign (synchrone) et événement RabbitMQ (asynchrone). */
  private describe(method:string,path:string,body?:Row):Row{
    const p=path.split('?')[0],seg=p.split('/'),res=seg[0],last=seg[seg.length-1];
    const st=String(body?.['statut']||body?.['status']||'').toLowerCase();
    const m:Record<string,Row>={
      'POST users':{label:'Créer un compte',sync:[],event:'user.created'+(body?.['demandeVet']?' + user.vet_request (admins)':''),queue:'notification.domain'},
      'POST users/admin':{label:'Créer un compte (admin)',sync:[],event:'user.created',queue:'notification.domain'},
      'PUT users':{label:body?.['role']==='VET'&&!body?.['demandeVet']?'Valider / modifier un compte':'Modifier un compte',sync:[],event:'user.updated / user.vet_accepted / user.vet_refused',queue:'notification.domain'},
      'POST animals':{label:'Ajouter un animal',sync:['Animal → User (propriétaire actif ?)'],event:'animal.created',queue:'notification.domain'},
      'PUT animals':{label:'Modifier un animal',sync:['Animal → User'],event:'animal.updated',queue:'notification.domain'},
      'DELETE animals':{label:'Supprimer un animal',sync:[],event:'animal.deleted',queue:'notification.domain'},
      'POST vets':{label:'Créer une fiche vétérinaire',sync:['Vet → User (rôle VET + prénom/nom)'],event:'vet.created',queue:'notification.domain'},
      'PUT vets':{label:'Modifier une fiche vétérinaire',sync:['Vet → User'],event:'vet.updated',queue:'notification.domain'},
      'POST appointments':{label:'Réserver un rendez-vous',sync:['Appointment → User','Appointment → Animal (2 instances)','Appointment → Vet'],event:'',queue:''},
      'PUT appointments status':{label:st==='done'?'Terminer la consultation':st==='confirmed'?'Confirmer le rendez-vous':'Changer le statut',sync:['Appointment → Vet','Appointment → User'],event:st==='done'?'appointment.completed':st==='confirmed'?'appointment.confirmed':'',queue:st==='done'||st==='confirmed'?'notification.appointment':''},
      'PUT appointments cancel':{label:'Annuler le rendez-vous',sync:['Appointment → Vet'],event:'appointment.cancelled',queue:'notification.appointment'},
      'POST medical-records':{label:'Créer un dossier médical',sync:['MedicalRecord → Animal'],event:'medical.created',queue:'notification.domain'},
      'PUT medical-records':{label:'Modifier un dossier médical',sync:['MedicalRecord → Animal'],event:'medical.updated',queue:'notification.domain'},
      'POST consultations':{label:'Enregistrer une consultation',sync:['MedicalRecord (dossier)'],event:'',queue:''},
      'POST emergencies':{label:'Déclarer une urgence',sync:['Emergency → User','Emergency → Animal'],event:'emergency.declared',queue:'notification.emergency'},
      'PUT emergencies assign':{label:'Prendre en charge une urgence',sync:['Emergency → Vet','Emergency → User','Emergency → Appointment (1re heure libre + réservation + confirmation)'],event:'emergency.assigned',queue:'notification.emergency'},
      'PUT emergencies status':{label:'Changer le statut de l’urgence',sync:['Emergency → Vet'],event:st&&st!=='in_progress'?'emergency.'+st:'',queue:st&&st!=='in_progress'?'notification.emergency':''},
      'PUT emergencies cancel':{label:'Annuler l’urgence',sync:[],event:'emergency.cancelled',queue:'notification.emergency'},
      'PUT notifications read':{label:'Marquer une notification lue',sync:[],event:'',queue:''},
    };
    const key=method+' '+res+(['status','cancel','assign','read'].includes(last)&&seg.length>2?' '+last:res==='users'&&last==='admin'?'/admin':'');
    return m[key]||{label:method+' /api/'+p,sync:[],event:'',queue:''};
  }
  private deliveries(queue:string){const q=(this.queues()||[]).find(x=>x['name']===queue);return q?.['message_stats']?.['deliver_get']??q?.['message_stats']?.['ack']??0}
  private logCall(method:string,path:string,body:Row|undefined,status:number,ms:number){
    const d=this.describe(method,path,body),ok=status<400;
    const entry={id:++this.logId,at:new Date().toLocaleTimeString('fr-FR'),...d,method,url:'/api/'+path.split('?')[0],status,ms,ok,
      base:d['queue']&&ok?this.deliveries(d['queue']):null,consumed:false};
    this.journal.update(j=>[entry,...j].slice(0,25));
  }
  private async pollTech(){
    try{
      const r=await fetch('/rabbitmq/api/queues',{signal:AbortSignal.timeout(4000)});
      if(r.ok){const list:Row[]=(await r.json()).filter((q:Row)=>String(q['name']).startsWith('notification.'));this.queues.set(list);
        this.journal.update(j=>j.map(e=>e['queue']&&e['ok']&&!e['consumed']&&e['base']!=null&&this.deliveries(e['queue'])>e['base']?{...e,consumed:true}:e));}
    }catch{}
    if(this.page==='tech'){
      try{
        const r=await fetch('/eureka/apps',{headers:{Accept:'application/json'},signal:AbortSignal.timeout(4000)});
        if(r.ok){const apps=(await r.json())?.['applications']?.['application']||[];
          this.eureka.set((Array.isArray(apps)?apps:[apps]).map((a:Row)=>{const inst=Array.isArray(a['instance'])?a['instance']:[a['instance']];
            return {name:a['name'],instances:inst.map((i:Row)=>({id:i['instanceId'],status:i['status'],port:i['port']?.['$']}))}}).sort((a:Row,b:Row)=>a['name'].localeCompare(b['name'])));}
      }catch{}
    }
  }
  openTech(){this.nav('tech');this.pollTech()}
  /** Tests de sécurité lancés depuis le navigateur, résultat attendu vs obtenu. */
  async runSecurityTests(){
    const t=this.token,tests=[
      {label:'Appel normal avec le token de la session',path:'vets',auth:t,expect:200},
      {label:'Appel sans token',path:'animals',auth:'',expect:401},
      {label:'Token modifié (signature cassée)',path:'animals',auth:t.slice(0,-4)+(t.endsWith('AAAA')?'BBBB':'AAAA'),expect:401},
      {label:'Liste des comptes (réservée à l’admin)',path:'users',auth:t,expect:this.admin?200:403},
    ];
    const out:Row[]=[];
    for(const x of tests){let got=0;try{const r=await fetch('/api/'+x.path,{headers:x.auth?{Authorization:'Bearer '+x.auth}:{}});got=r.status}catch{got=0}
      out.push({...x,got,pass:got===x.expect});}
    this.secTests.set(out);
  }
  readonly commMap=[
    {m:'User',sync:'appelé par tous les modules',async:'publie user.* → notification.domain'},
    {m:'Animal (2 instances)',sync:'→ User',async:'publie animal.* → notification.domain'},
    {m:'Vet',sync:'→ User',async:'publie vet.* → notification.domain'},
    {m:'Appointment',sync:'→ User, Animal, Vet',async:'publie appointment.* → notification.appointment'},
    {m:'MedicalRecord',sync:'→ Animal, Appointment, User, Vet',async:'publie medical.* → notification.domain'},
    {m:'Emergency',sync:'→ Animal, Appointment, MedicalRecord, User, Vet',async:'publie emergency.* → notification.emergency'},
    {m:'Notification',sync:'→ User',async:'consomme les 3 files'},
  ];
}
