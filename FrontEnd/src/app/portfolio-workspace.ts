import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, Row } from './api.service';
import { AuthService } from './auth.service';
import { Icon } from './icon';

type Acquis = {resultatsValides:string[];defisTermines:number;ateliersTermines:number};
type Project = {realisation:Row;preuves:Row[]};
type Dossier = {portfolio:Row;realisations:Project[];certificats:Row[];acquis:Acquis};
type Workspace = {dossiers:Dossier[];acquis:Acquis};
type Dialog = 'portfolio'|'project'|'proof'|'eligibility'|'verify'|'revoke'|'rule';
type PortfolioTab = 'mine'|'certs'|'review'|'criteria';
class PortfolioInputError extends Error {}
const empty:Acquis={resultatsValides:[],defisTermines:0,ateliersTermines:0};
@Component({
 selector:'sf-portfolio-workspace',standalone:true,imports:[CommonModule,FormsModule,Icon],
 templateUrl:'./portfolio-workspace.html',styleUrl:'./portfolio-workspace.css'
})
export class PortfolioWorkspace implements OnInit {
 private api=inject(ApiService); readonly auth=inject(AuthService);
 readonly workspace=signal<Workspace>({dossiers:[],acquis:empty});
 readonly review=signal<Dossier[]>([]); readonly rules=signal<Row[]>([]); readonly busy=signal(false);
 readonly loading=signal(true); readonly error=signal(''); readonly notice=signal('');
 readonly tab=signal<PortfolioTab>('mine');
 readonly revealedCodes=signal<Set<string>>(new Set());
 readonly dialog=signal<Dialog|null>(null); readonly dialogError=signal('');
 readonly selected=signal<Dossier|null>(null); readonly selectedProject=signal<Project|null>(null);
 readonly selectedCert=signal<Row|null>(null); readonly decision=signal<Row|null>(null);
 readonly verification=signal<Row|null>(null); readonly reviewMode=signal(false);
 readonly options=signal<Row[]>([]); readonly names=signal<Record<string,string>>({});
 readonly attemptNames=signal<Record<string,string>>({});
 readonly hashBusy=signal(false); readonly fileName=signal('');
 readonly certifier=computed(()=>this.auth.can(['CERTIFIER']));
 readonly certs=computed(()=>this.workspace().dossiers.flatMap(d=>d.certificats));
 readonly projectCount=computed(()=>this.workspace().dossiers.reduce((n,d)=>n+d.realisations.length,0));
 readonly proofCount=computed(()=>this.workspace().dossiers.reduce((n,d)=>n+d.realisations.reduce((a,p)=>a+p.preuves.length,0),0));
 readonly activeCerts=computed(()=>this.certs().filter(c=>c['statut']==='ACTIF').length);
 readonly types=[{id:'PROJET',label:'Projet personnel'},{id:'FORMATION',label:'Formation'},{id:'EVALUATION',label:'Évaluation'},{id:'COMPETITION',label:'Compétition'},{id:'ATELIER',label:'Atelier'},{id:'AUTRE',label:'Autre réalisation'}];
 readonly sources:Record<string,string>={FORMATION:'formations',EVALUATION:'evaluations',COMPETITION:'competitions',ATELIER:'ateliers'};
 form:Record<string,any>={}; resultIds:string[]=[];
 private editing=false;
 ngOnInit(){if(this.certifier())this.tab.set('review');void this.load();}
 clean(value:unknown){return String(value??'').replace(/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}|\b[0-9a-f]{64}\b/gi,'référence masquée');}
 message(e:unknown){
  if(e instanceof PortfolioInputError)return e.message;
  const raw=e instanceof Error?e.message:'';
  const status=Number(/^HTTP (\d{3})\b/.exec(raw)?.[1]);
  if(status===401)return 'Votre session a expiré. Reconnectez-vous.';
  if(status===403)return 'Vous n’avez pas accès à cette action.';
  if(status===404)return 'Cet élément est introuvable ou n’est plus disponible.';
  if(status===409){
   if(/certificat.*déjà.*émis/i.test(raw))return 'Un certificat de ce type existe déjà pour ce portfolio.';
   return 'Cette action ne peut pas être effectuée dans l’état actuel.';
  }
  if(status===400)return 'Vérifiez les informations saisies et réessayez.';
  return 'Une erreur temporaire est survenue. Veuillez réessayer.';
 }
 eligibilityFeedback(result:Row):string[]{
  const messages:string[]=[];let confirmed=0;let rejected=0;
  for(const item of Array.isArray(result['motifs'])?result['motifs']:[]){
   const reason=String(item);const count=/\b(\d+)\s*\/\s*(\d+)\b/.exec(reason);
   if(count&&/preuves/i.test(reason))messages.push('Preuves de réalisations publiées : '+count[1]+' sur '+count[2]+' requises.');
   else if(count&&/résultats/i.test(reason))messages.push('Évaluations sélectionnées : '+count[1]+' sur '+count[2]+' requises.');
   else if(/Résultat confirmé/i.test(reason))confirmed++;
   else if(/résultat sélectionné/i.test(reason))rejected++;
  }
  if(confirmed)messages.push(confirmed+' évaluation'+(confirmed>1?'s confirmées.':' confirmée.'));
  if(rejected)messages.push(rejected+' évaluation'+(rejected>1?'s non admissibles.':' non admissible.'));
  return messages.length?messages:[result['eligible']?'Les conditions sont remplies.':'Les conditions ne sont pas encore remplies.'];
 }
 ruleDescription(rule:Row){const text=String(rule['description']??'').trim();return /règle initiale locale|à valider avec l'équipe/i.test(text)?'Critères à respecter pour obtenir cette certification.':this.clean(text);}
 codeVisible(c:Row){return this.revealedCodes().has(String(c['id']));}
 toggleCode(c:Row){const ids=new Set(this.revealedCodes());const id=String(c['id']);ids.has(id)?ids.delete(id):ids.add(id);this.revealedCodes.set(ids);}
 date(value:unknown){if(!value)return '—';const d=new Date(String(value));return Number.isNaN(d.valueOf())?'—':d.toLocaleDateString('fr-FR',{day:'numeric',month:'short',year:'numeric'});}
 typeLabel(type:string){return this.types.find(x=>x.id===type)?.label||'Réalisation';}
 title(p:Project){const r=p.realisation;const source=String(r['sourceRef']??'');return this.names()[r['type']+':'+source]||(/^[0-9]+$/.test(source)||this.clean(source)!==source?this.typeLabel(r['type'])+' associée':this.clean(source)||'Réalisation');}
 dossierTitle(d:Dossier,index=0){const project=d.realisations.find(p=>p.realisation['type']==='PROJET')||d.realisations[0];return project?this.title(project):'Portfolio '+(index+1);}
 countProofs(d:Dossier){return d.realisations.reduce((a,p)=>a+p.preuves.length,0);}
 proofLabel(p:Row,index:number){try{const u=new URL(String(p['lien']));return this.clean(decodeURIComponent(u.pathname.split('/').filter(Boolean).pop()||u.hostname))||'Preuve '+(index+1);}catch{return 'Preuve '+(index+1);}}
 link(value:unknown){try{const u=new URL(String(value));return ['https:','http:'].includes(u.protocol)&&!u.username&&!u.password?u.href:null;}catch{return null;}}
 async load(){
  this.loading.set(true);this.error.set('');
  try{
   const w=await this.api.request<Workspace>('portfolios/espace');this.workspace.set(w);
   if(this.certifier())this.review.set(await this.api.request<Dossier[]>('portfolios/revision'));
   this.rules.set(await this.api.request<Row[]>('certificats/regles'));
   const names:Record<string,string>={};
   await Promise.all(Object.entries(this.sources).map(async ([type,path])=>{try{const p=await this.api.list(path+'?size=100');p.rows.forEach(r=>names[type+':'+r['id']]=this.clean(r['titre']||r['nom']||this.typeLabel(type)));}catch{}}));this.names.set(names);
   try{const p=await this.api.list('tentatives?userId='+encodeURIComponent(this.auth.subject())+'&size=100');this.attemptNames.set(Object.fromEntries(p.rows.filter(r=>r['statut']==='VALIDEE').map(r=>[String(r['id']), (names['EVALUATION:'+r['evaluationId']]||'Évaluation validée')+' · '+(r['score']??0)+' %'])));}catch{}
  }catch(e){this.error.set(this.message(e));}finally{this.loading.set(false);}
 }
 changeTab(tab:PortfolioTab){if((tab==='review'||tab==='criteria')&&!this.certifier())return;this.tab.set(tab);this.notice.set('');this.revealedCodes.set(new Set());}
 open(kind:Dialog,d?:Dossier,p?:Project,c?:Row,review=false){
  this.dialogError.set('');this.decision.set(null);this.verification.set(null);this.form={};this.resultIds=[];this.options.set([]);this.fileName.set('');this.selected.set(d||null);this.selectedProject.set(p||null);this.selectedCert.set(c||null);this.reviewMode.set(review);this.editing=false;
  if(kind==='portfolio'){this.form['visibilite']=d?.portfolio['visibilite']||'PRIVEE';this.editing=!!d;}
  if(kind==='project'){this.form['type']=p?.realisation['type']||'PROJET';this.form['sourceRef']=p?.realisation['sourceRef']||'';this.editing=!!p;void this.fetchSources();}
  if(kind==='rule'){this.form={typeCertification:'',preuvesRequises:1,evaluationsRequises:1,description:''};}
  if(kind==='eligibility'){this.form['typeCertification']=d?.certificats[0]?.['typeCertification']||'';this.resultIds=[...(d?.acquis.resultatsValides||[])];}
  this.dialog.set(kind);
 }
 close(){if(!this.busy()&&!this.hashBusy())this.dialog.set(null);}
 async fetchSources(){const path=this.sources[this.form['type']];if(!path){this.options.set([]);return;}try{const p=await this.api.list(path+'?size=100');this.options.set(p.rows);}catch{this.options.set([]);}}
 sourceChanged(type:string){this.form['type']=type;this.form['sourceRef']='';void this.fetchSources();}
 resultLabel(id:string,index:number){return (!this.reviewMode()?this.attemptNames()[id]:undefined)||'Évaluation validée '+(index+1);}
 toggle(id:string,checked:boolean){this.resultIds=checked?[...new Set([...this.resultIds,id])]:this.resultIds.filter(x=>x!==id);this.decision.set(null);}
 async hashFile(event:Event){const file=(event.target as HTMLInputElement).files?.[0];if(!file)return;this.hashBusy.set(true);this.dialogError.set('');this.form['empreinte']='';try{const hash=await crypto.subtle.digest('SHA-256',await file.arrayBuffer());this.form['empreinte']=Array.from(new Uint8Array(hash),x=>x.toString(16).padStart(2,'0')).join('');this.fileName.set(file.name);}catch(e){this.dialogError.set('Ce fichier ne peut pas être lu. Choisissez un autre fichier.');}finally{this.hashBusy.set(false);}}
 async checkLocalFile(event:Event,proof:Row){const file=(event.target as HTMLInputElement).files?.[0];if(!file)return;try{const digest=await crypto.subtle.digest('SHA-256',await file.arrayBuffer());const actual=Array.from(new Uint8Array(digest),x=>x.toString(16).padStart(2,'0')).join('');this.notice.set(actual.toLowerCase()===String(proof['empreinte']).toLowerCase()?'Le fichier correspond à la preuve enregistrée.':'Attention : ce fichier ne correspond pas à la preuve enregistrée.');}catch(e){this.notice.set(this.message(e));}}
 private path(kind:string,id:any){return kind+'/'+encodeURIComponent(String(id));}
 private async mutate(path:string,method:string,body:unknown,message:string){await this.api.request(path,method,body);this.dialog.set(null);this.notice.set(message);await this.load();}
 async perform(path:string,method:string,body:unknown,message:string){if(this.busy())return;this.busy.set(true);this.notice.set('');try{await this.mutate(path,method,body,message);}catch(e){this.notice.set(this.message(e));}finally{this.busy.set(false);}}
 publish(d:Dossier){void this.perform(this.path('portfolios',d.portfolio['id'])+'/publication','POST',{},'Portfolio publié.');}
 publishProject(p:Project){void this.perform(this.path('realisations',p.realisation['id'])+'/publication','POST',{},'Réalisation publiée.');}
 remove(kind:string,id:any){if(window.confirm('Confirmer cette suppression ?'))void this.perform(this.path(kind,id),'DELETE',undefined,'Élément supprimé.');}
 async submit(issue=false){
  if(this.busy())return;this.busy.set(true);this.dialogError.set('');
  const d=this.selected(),p=this.selectedProject(),c=this.selectedCert();
  try{
   switch(this.dialog()){
    case 'portfolio': await this.mutate(this.editing?this.path('portfolios',d?.portfolio['id']):'portfolios',this.editing?'PATCH':'POST',{visibilite:this.form['visibilite']},'Portfolio enregistré.');break;
    case 'project': {const ref=String(this.form['sourceRef']||'').trim();if(!ref)throw new PortfolioInputError('Choisissez ou nommez une réalisation.');await this.mutate(this.editing?this.path('realisations',p?.realisation['id']):'realisations',this.editing?'PATCH':'POST',{...(!this.editing?{portfolioId:d?.portfolio['id']} :{}),type:this.form['type'],sourceRef:ref},'Réalisation enregistrée.');break;}
    case 'proof': {if(!this.link(this.form['lien']))throw new PortfolioInputError('Indiquez un lien de partage valide, sans identifiants ni mot de passe.');const hash=String(this.form['empreinte']||'');if(!/^[a-f0-9]{64}$/i.test(hash))throw new PortfolioInputError('Sélectionnez le fichier original pour ajouter une preuve.');await this.mutate('preuves','POST',{realisationId:p?.realisation['id'],lien:this.form['lien'],empreinte:hash},'Preuve enregistrée.');break;}
    case 'eligibility': {const type=String(this.form['typeCertification']||'').trim();if(!type)throw new PortfolioInputError('Indiquez la certification.');const body={portfolioId:d?.portfolio['id'],typeCertification:type,resultatIds:this.resultIds};if(issue){if(!this.decision()?.['eligible']||!this.reviewMode())throw new PortfolioInputError('Vérifiez d’abord l’éligibilité.');await this.mutate('certificats/emission','POST',body,'Certificat émis et enregistré.');}else{this.decision.set(await this.api.request(this.reviewMode()?'portfolios/revision/eligibilite':'certificats/eligibilite','POST',body));}break;}
    case 'verify': {const code=String(this.form['code']||'').trim();if(!code)throw new PortfolioInputError('Indiquez le code du certificat.');this.verification.set(await this.api.request('certificats/verifier/'+encodeURIComponent(code)));break;}
    case 'rule': {const type=String(this.form['typeCertification']||'').trim(),description=String(this.form['description']||'').trim(),preuvesRequises=Number(this.form['preuvesRequises']),evaluationsRequises=Number(this.form['evaluationsRequises']);if(!type||!description||!Number.isInteger(preuvesRequises)||!Number.isInteger(evaluationsRequises)||preuvesRequises<0||evaluationsRequises<0)throw new PortfolioInputError('Renseignez le type, la description et les deux quantités positives ou nulles.');await this.mutate('certificats/regles','POST',{typeCertification:type,description,preuvesRequises,evaluationsRequises},'Critères de certification enregistrés.');break;}
    case 'revoke': {const motif=String(this.form['motif']||'').trim();if(!motif)throw new PortfolioInputError('Indiquez le motif de révocation.');await this.mutate(this.path('certificats',c?.['id'])+'/revocation','PATCH',{motif},'Certificat révoqué.');break;}
   }
  }catch(e){this.dialogError.set(this.message(e));}finally{this.busy.set(false);}
 }
 verify(c?:Row){this.open('verify');if(c){this.form['code']=c['code'];void this.submit();}}
 async copyCode(c:Row){try{await navigator.clipboard.writeText(c['code']);this.notice.set('Code du certificat copié.');}catch{this.notice.set('Sélectionnez le code pour le copier.');}}
}
